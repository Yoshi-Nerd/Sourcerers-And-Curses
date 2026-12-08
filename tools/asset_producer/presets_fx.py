"""Presets dos 24 modelos GeckoLib de efeito das técnicas (AssetCatalog.MODELS, renderizados por GeoFxEntity).

Cada preset devolve o mesmo dict dos presets de item (model, anims, title), com model.kind = "fx":
  geo/<id>.geo.json · animations/<id>.animation.json · textures/fx/<id>.png + textures/fx/<id>_glowmask.png

Desenho: pixel art em degraus (cubos sem rotação, curvas por amostragem), paleta do anime em rampas com
hue-shifting, contorno escuro de 1 texel e camada emissiva só onde há energia amaldiçoada. O modelo fica em volta
da origem da entidade (y de 0 a ~12), e a animação idle é só de osso, sempre com easing.
"""
import math

import numpy as np

import pixel_art_core as px
from geckolib_builder import Bone, Cube, Model

E = "easeInOutSine"


# ---------------------------------------------------------------- pintores genéricos

def solid(dark, mid, light, seed=1, scale=1.6, cool=False, amount=0.55, bias=0.5, spread=0.25):
    """Material opaco: rampa com ruído, luz por face e contorno escuro (pedra, madeira, metal, palha)."""
    def mat(ctx):
        t = bias + ctx.noise(scale, 2, seed) * spread
        return px.outline(ctx, px.face_light(ctx, px.ramp(dark, mid, light, t, cool), cool), amount)
    return mat


def energy(dark, mid, light, center, radius, seed=3, cool=True):
    """Energia amaldiçoada: brilho cresce para o centro (núcleo quase branco), turbulência e borda escura suave."""
    cx, cy, cz = center

    def mat(ctx):
        d = np.sqrt((ctx.x - cx) ** 2 + (ctx.y - cy) ** 2 + (ctx.z - cz) ** 2) / max(radius, 0.1)
        t = np.clip(1.05 - d * 0.6 + ctx.noise(1.4, 2, seed) * 0.22, 0, 1)
        return px.outline(ctx, px.ramp(dark, mid, light, t, cool), 0.7)
    return mat


def stripe(base_mat, color, axis, period, width, offset=0.0):
    """Faixas (cordão, anéis do cartucho, nervuras): pinta por cima de outro material."""
    c = px.rgb(color)

    def mat(ctx):
        col = base_mat(ctx)
        v = {"x": ctx.x, "y": ctx.y, "z": ctx.z}[axis] + offset
        m = np.mod(v, period) < width
        col[m] = px.shade(c, 0.9 + 0.2 * ctx.shade)
        return col
    return mat


def glow_all(ctx):
    return np.full((ctx.h, ctx.w), 255.0)


def glow_inner(ctx):
    """Só o miolo da face (o contorno fica fora da luz)."""
    return px.glow_where(ctx, ctx.edge >= 1) if min(ctx.w, ctx.h) > 2 else glow_all(ctx)


def glow_noise(seed, cut):
    """Rachaduras/veios: só os texels onde o ruído passa do corte brilham (lava, sangue, seiva)."""
    def g(ctx):
        n = ctx.noise(2.2, 2, seed)
        m = n > cut
        if not m.any():
            m = ctx.edge >= max(0, min(ctx.w, ctx.h) // 2 - 1)
        return px.glow_where(ctx, m)
    return g


def lava_cracks(dark, mid, light, lava, seed, cut):
    """Rocha com rachaduras de lava pintadas na própria base (o glowmask usa o mesmo corte)."""
    rock = solid(dark, mid, light, seed, 1.2)
    hot = px.rgb(lava)

    def mat(ctx):
        col = rock(ctx)
        m = ctx.noise(2.2, 2, seed + 50) > cut
        col[m] = px.lerp_color(hot, px.rgb("#fff1a8"), np.clip(ctx.noise(3, 1, seed)[m] + 0.3, 0, 1))
        return col
    return mat


# ---------------------------------------------------------------- formas

def sphere(prefix, c, r, mat, glow=None):
    """Esfera em degraus: 3 lajes cruzadas com meias-medidas todas diferentes (nenhuma face coplanar = sem
    z-fighting) e um cubo de miolo para arredondar."""
    x, y, z = c
    out = []
    for n, (a, b, d) in (("x", (1.0, 0.6, 0.7)), ("y", (0.7, 1.0, 0.6)), ("z", (0.6, 0.7, 1.0)), ("m", (0.84, 0.82, 0.83))):
        out.append(Cube(f"{prefix}_{n}", x - a * r, y - b * r, z - d * r, x + a * r, y + b * r, z + d * r, mat, glow))
    return out


def ring(prefix, center, r, n, size, depth, mat, glow=None, plane="xy", a0=0.0, a1=360.0, taper=0.0):
    """Anel (ou arco de a0 a a1 graus) de n cubos; profundidades alternadas para vizinhos não ficarem coplanares.
    taper > 0 afina as pontas do arco (corte em crescente)."""
    cx, cy, cz = center
    out = []
    full = abs(a1 - a0) >= 359.9
    for i in range(n):
        f = (i / n) if full else (i / max(1, n - 1))
        ang = math.radians(a0 + (a1 - a0) * f)
        s = size * (1.0 - taper * abs(f * 2 - 1)) if taper else size
        dz = depth * (0.5 + (0.06 if i % 2 else 0.0))
        u, v = math.cos(ang) * r, math.sin(ang) * r
        if plane == "xy":
            lo, hi = (cx + u - s / 2, cy + v - s / 2, cz - dz), (cx + u + s / 2, cy + v + s / 2, cz + dz)
        else:  # xz (deitado no chão)
            lo, hi = (cx + u - s / 2, cy - dz, cz + v - s / 2), (cx + u + s / 2, cy + dz, cz + v + s / 2)
        out.append(Cube(f"{prefix}{i}", *lo, *hi, mat, glow))
    return out


def fx_model(ident, bones):
    return Model(ident, "fx", bones)


def spin(bone, length=2.0, axis=1, turns=1, pulse=0.0):
    """Giro em laço (o easing acelera e freia a cada meia volta, lido como pulsação) + respiração de escala."""
    def rot(deg):
        v = [0, 0, 0]
        v[axis] = deg
        return v
    ch = {"rotation": [(0.0, rot(0), E), (length / 2, rot(180 * turns), E), (length, rot(360 * turns), E)]}
    if pulse:
        s = 1 + pulse
        ch["scale"] = [(0.0, [1, 1, 1], E), (length / 2, [s, s, s], E), (length, [1, 1, 1], E)]
    return {bone: ch}


def breathe(bone, length=1.6, amount=0.08, axes=(1, 1, 1)):
    s = [1 + amount * a for a in axes]
    return {bone: {"scale": [(0.0, [1, 1, 1], E), (length / 2, s, "easeOutBack"), (length, [1, 1, 1], E)]}}


def sway(bone, length=2.0, a=(0, 0, -6), b=(0, 0, 6)):
    return {bone: {"rotation": [(0.0, list(a), E), (length / 2, list(b), E), (length, list(a), E)]}}


def bob(bone, length=1.6, dy=0.6):
    return {bone: {"position": [(0.0, [0, 0, 0], E), (length / 2, [0, dy, 0], E), (length, [0, 0, 0], E)]}}


def idle(length, *parts):
    bones = {}
    for p in parts:
        for k, v in p.items():
            bones.setdefault(k, {}).update(v)
    return {"idle": {"length": length, "loop": True, "bones": bones}}


def preset(model, anims, title):
    return {"model": model, "anims": anims, "item_model": None, "icon": None, "preview_extra": None, "title": title}


# ======================================================================= Fala Amaldiçoada (Inumaki)

def cursed_speech_wave():
    """Onda sonora: anel externo segmentado (eco) e anel interno girando ao contrário; violeta-claro com núcleo
    branco, como as ondas da Fala Amaldiçoada saindo da boca do Inumaki."""
    mat = energy("#3b2a6e", "#9b7fe0", "#f6efff", (0, 6, 0), 7)
    outer = Bone("outer", (0, 6, 0), cubes=ring("o", (0, 6, 0), 6, 16, 1.6, 0.6, mat, glow_inner))
    inner = Bone("inner", (0, 6, 0), cubes=ring("i", (0, 6, -1.2), 3.4, 10, 1.1, 0.5, mat, glow_all))
    m = fx_model("cursed_speech_wave", [outer, inner])
    anims = idle(1.2, breathe("outer", 1.2, 0.18, (1, 1, 0.2)), spin("inner", 1.2, axis=2, turns=-1))
    return preset(m, anims, "Onda da Fala Amaldiçoada (cursed_speech_wave)")


# ======================================================================= Projeção (Zenin)

def film(ctx):
    """Moldura de película: azul-acinzentado vítreo com furos de tracionamento pintados nas faces largas."""
    col = px.face_light(ctx, px.ramp("#1d2a45", "#5d7fa8", "#d8f3ff", 0.55 + ctx.noise(2, 1, 7) * 0.2, cool=True), cool=True)
    if ctx.face in ("north", "south"):
        d = ctx.model.density
        holes = (np.mod(np.floor((ctx.x + ctx.y) * d), 3) == 0) & (ctx.edge >= 1)
        col[holes] = px.rgb("#0f1424")
    return px.outline(ctx, col, 0.55)


def projection_frame():
    """Quadro de 24 qps da Projeção: moldura de película 12×16 (o alvo fica dentro, congelado) com cantos de mira
    emissivos em ciano frio."""
    w, h, t, y0 = 6, 16, 1.2, 0
    c = [Cube("top", -w, y0 + h - t, -0.4, w, y0 + h, 0.4, film),
         Cube("bottom", -w, y0, -0.4, w, y0 + t, 0.4, film),
         Cube("left", -w, y0 + t, -0.35, -w + t, y0 + h - t, 0.35, film),
         Cube("right", w - t, y0 + t, -0.35, w, y0 + h - t, 0.35, film)]
    glow_mat = energy("#2a6f9a", "#7fe7ff", "#f2feff", (0, 8, 0), 10)
    for sx in (-1, 1):
        for sy in (-1, 1):
            cx = sx * (w - t)
            cy = y0 + t if sy < 0 else y0 + h - t
            hx0, hx1 = sorted((cx, cx - sx * 2.5))
            c.append(Cube(f"tick_{sx}_{sy}_h", hx0, cy - 0.3, -0.6, hx1, cy + 0.3, -0.45, glow_mat, glow_all))
            vy0, vy1 = sorted((cy - sy * 0.3, cy - sy * 2.5))
            c.append(Cube(f"tick_{sx}_{sy}_v", cx - 0.3, vy0, -0.62, cx + 0.3, vy1, -0.47, glow_mat, glow_all))
    root = Bone("root", (0, 8, 0), cubes=c)
    anims = idle(2.4, breathe("root", 2.4, 0.04))
    return preset(fx_model("projection_frame", [root]), anims, "Quadro da Projeção (projection_frame)")


# ======================================================================= Ilimitado (Gojo)

def orb(ident, r, palette, shards, spikes, title, cy=6):
    dark, mid, light = palette
    core = energy(dark, mid, light, (0, cy, 0), r)
    shard_mat = energy(dark, mid, light, (0, cy, 0), r * 2.2, seed=9)
    orb_bone = Bone("orb", (0, cy, 0), cubes=sphere("core", (0, cy, 0), r, core, glow_all))
    bones = [orb_bone]
    if spikes:
        sp = []
        for i, (dx, dy, dz) in enumerate(((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))):
            a, b = r * 0.95, r * 1.55
            lo = [dx * a if dx else -0.6, cy + (dy * a if dy else -0.6), dz * a if dz else -0.6]
            hi = [dx * b if dx else 0.6, cy + (dy * b if dy else 0.6), dz * b if dz else 0.6]
            sp.append(Cube(f"spike{i}", *lo, *hi, shard_mat, glow_inner))
        orb_bone.cubes += sp
    if shards:
        bones.append(Bone("shards", (0, cy, 0), cubes=ring("s", (0, cy, 0), r * 1.9, shards, 1.0, 0.5, shard_mat,
                                                                glow_all, plane="xz")))
    parts = [spin("orb", 2.0, axis=1, pulse=0.06)]
    if shards:
        parts.append(spin("shards", 2.0, axis=1, turns=-2))
    return preset(fx_model(ident, bones), idle(2.0, *parts), title)


def limitless_blue():
    """Azul: núcleo de atração azul-cobalto com miolo branco-ciano e fragmentos orbitando para dentro."""
    return orb("limitless_blue", 4, ("#071457", "#2f6bff", "#cdf3ff"), 8, False, "Azul (limitless_blue)")


def limitless_red():
    """Vermelho: núcleo de repulsão carmim com espinhos para fora (a força empurra)."""
    return orb("limitless_red", 3.5, ("#4a0616", "#ff2a3a", "#ffe0cc"), 0, True, "Vermelho (limitless_red)")


def limitless_purple():
    """Vazio Roxo: esfera maior violeta (Azul + Vermelho fundidos) com anel de fragmentos girando rápido."""
    return orb("limitless_purple", 5, ("#1e063d", "#8a2bff", "#f6e2ff"), 10, False, "Vazio Roxo (limitless_purple)", cy=7)


# ======================================================================= Manipulação de Sangue (Kamo)

BLOOD = ("#2c040c", "#a3102a", "#ff8a7a")


def blood_gloss(seed=5):
    base = energy(*BLOOD, (0, 6, 0), 5, seed=seed, cool=False)

    def mat(ctx):
        col = base(ctx)
        hl = (ctx.noise(2.5, 1, seed + 7) > 0.45) & (ctx.edge >= 1)
        col[hl] = px.rgb("#ffd2c8")
        return col
    return mat


def blood_hl_glow(seed=5):
    def g(ctx):
        return px.glow_where(ctx, ((ctx.noise(2.5, 1, seed + 7) > 0.45) & (ctx.edge >= 1)) | (ctx.edge >= 3))
    return g


def blood_orb():
    """Convergência: esfera de sangue comprimido com brilho úmido e três gotas sendo puxadas para o centro."""
    mat = blood_gloss()
    core = Bone("orb", (0, 6, 0), cubes=sphere("core", (0, 6, 0), 3, mat, blood_hl_glow()))
    drops = Bone("drops", (0, 6, 0), cubes=ring("d", (0, 6, 0), 5.2, 3, 1.1, 0.55, mat, glow_inner, plane="xz"))
    anims = idle(1.4, spin("drops", 1.4, axis=1, turns=1), breathe("orb", 0.7, 0.1))
    return preset(fx_model("blood_orb", [core, drops]), anims, "Convergência (blood_orb)")


def blood_piercing_beam():
    """Sangue Perfurante: jato fino ao longo de z, bainha escura e miolo quase branco de tão comprimido."""
    sheath = energy(*BLOOD, (0, 4, 0), 3, seed=11, cool=False)
    core = energy("#a3102a", "#ff6a5a", "#fff0ea", (0, 4, 0), 2, seed=12, cool=False)
    c = [Cube("sheath", -0.9, 3.1, -7, 0.9, 4.9, 7, sheath, glow_noise(4, 0.35)),
         Cube("core", -0.5, 3.5, -10, 0.5, 4.5, 10, core, glow_all),
         Cube("tip", -0.3, 3.7, 10, 0.3, 4.3, 12, core, glow_all),
         Cube("tail", -1.3, 2.7, -9, 1.3, 5.3, -7, sheath, glow_noise(5, 0.4))]
    root = Bone("root", (0, 4, 0), cubes=c)
    anims = idle(0.6, breathe("root", 0.6, 0.12, (1, 1, 0)))
    return preset(fx_model("blood_piercing_beam", [root]), anims, "Sangue Perfurante (blood_piercing_beam)")


def blood_blade():
    """Lâmina de sangue coagulado: gume curvo em degraus, carmim escuro com veios vivos e fio emissivo."""
    edge_y = 2.0
    mat = blood_gloss(seed=21)
    c = [Cube("grip", -0.8, 0, -0.8, 0.8, 4, 0.8, solid("#1e0308", "#5a0a16", "#a8323c", 22)),
         Cube("guard", -2.2, 4, -1, 2.2, 5, 1, mat, blood_hl_glow(21))]
    steps = [(-1.4, 1.6, 5, 9), (-1.2, 1.9, 9, 12), (-0.8, 2.2, 12, 14.5), (-0.2, 2.3, 14.5, 16.5), (0.6, 2.2, 16.5, 18)]
    for i, (x0, x1, y0, y1) in enumerate(steps):
        c.append(Cube(f"blade{i}", x0, y0, -0.35 - 0.02 * i, x1, y1, 0.35 + 0.02 * i, mat, blood_hl_glow(21)))
    root = Bone("root", (0, edge_y, 0), cubes=c)
    anims = idle(2.0, sway("root", 2.0, (0, -8, -3), (0, 8, 3)))
    return preset(fx_model("blood_blade", [root]), anims, "Lâmina de Sangue (blood_blade)")


# ======================================================================= Boneco de Palha (Nobara)

STEEL = ("#262a3a", "#7c8598", "#e6edf7")
NAIL_GLOW = ("#3a1a5e", "#8f6dff", "#efe6ff")


def wood_wrap():
    return stripe(solid("#3a2414", "#7a4a26", "#c88a52", 31), "#2a1d1a", "y", 1.5, 0.5)


def straw_doll_hammer():
    """Martelo da Nobara: cabeça de aço com orelha de unha bifurcada, cabo de madeira com fita e a face de
    golpe acesa de energia amaldiçoada."""
    steel = solid(*STEEL, seed=33, cool=True, bias=0.55)
    hot = energy(*NAIL_GLOW, (3.8, 12, 0), 2.5)
    c = [Cube("handle", -0.6, 0, -0.6, 0.6, 11, 0.6, wood_wrap()),
         Cube("cap", -0.75, -0.5, -0.75, 0.75, 0, 0.75, steel),
         Cube("head", -2.5, 10.5, -1.2, 2.8, 13.5, 1.2, steel),
         Cube("face", 2.8, 10.8, -1.0, 3.6, 13.2, 1.0, hot, glow_all),
         Cube("claw_a", -4.5, 12.2, -1.0, -2.5, 13.3, -0.2, steel),
         Cube("claw_b", -4.5, 12.2, 0.2, -2.5, 13.3, 1.0, steel),
         Cube("claw_tip_a", -5.3, 11.4, -0.9, -4.5, 12.2, -0.3, steel),
         Cube("claw_tip_b", -5.3, 11.4, 0.3, -4.5, 12.2, 0.9, steel)]
    root = Bone("root", (0, 0, 0), cubes=c)
    anims = idle(1.6, sway("root", 1.6, (0, 0, -10), (0, 0, 6)))
    return preset(fx_model("straw_doll_hammer", [root]), anims, "Martelo da Nobara (straw_doll_hammer)")


def straw_doll_nail():
    """Prego projétil: haste de aço ao longo de z, cabeça larga e ponta acesa de energia (o rastro da Nobara)."""
    steel = solid(*STEEL, seed=35, cool=True, bias=0.6)
    hot = energy(*NAIL_GLOW, (0, 4, 6), 3)
    c = [Cube("head", -1.2, 2.8, -5.6, 1.2, 5.2, -5.0, steel),
         Cube("shaft", -0.4, 3.6, -5.0, 0.4, 4.4, 3.5, steel),
         Cube("point_a", -0.3, 3.7, 3.5, 0.3, 4.3, 5.0, hot, glow_all),
         Cube("point_b", -0.15, 3.85, 5.0, 0.15, 4.15, 6.0, hot, glow_all),
         Cube("trail", -0.7, 3.3, -8.0, 0.7, 4.7, -5.6, energy(*NAIL_GLOW, (0, 4, -6), 2, seed=8), glow_inner)]
    root = Bone("root", (0, 4, 0), cubes=c)
    anims = idle(0.5, spin("root", 0.5, axis=2, turns=1))
    return preset(fx_model("straw_doll_nail", [root]), anims, "Prego (straw_doll_nail)")


def straw(seed):
    base = solid("#5a4214", "#b89040", "#f2d98a", seed, 2.5)
    return stripe(base, "#6e5220", "y", 1.0, 0.25)


def straw_doll_puppet():
    """Boneco de palha da Ressonância: corpo e braços de palha amarrados com corda, prego atravessando o peito
    com energia violeta (o elo com o alvo)."""
    s = straw(41)
    rope = solid("#4a2a1c", "#8c5a3a", "#d6a27a", 42)
    hot = energy(*NAIL_GLOW, (0, 7, -2), 2.5)
    c = [Cube("head", -1.5, 9, -1.2, 1.5, 12, 1.2, s),
         Cube("tuft", -0.6, 12, -0.6, 0.6, 13, 0.6, s),
         Cube("body", -1.8, 3, -1.0, 1.8, 9, 1.0, s),
         Cube("arms", -4.5, 7, -0.7, 4.5, 8.4, 0.7, s),
         Cube("leg_l", -1.6, 0, -0.7, -0.4, 3, 0.7, s),
         Cube("leg_r", 0.4, 0, -0.65, 1.6, 3, 0.65, s),
         Cube("rope_neck", -1.9, 8.6, -1.1, 1.9, 9.2, 1.1, rope),
         Cube("rope_waist", -1.95, 4.4, -1.05, 1.95, 5.0, 1.05, rope),
         Cube("nail_head", -0.9, 6.1, -2.4, 0.9, 7.9, -1.9, solid(*STEEL, seed=43, cool=True)),
         Cube("nail_glow", -0.4, 6.6, -1.9, 0.4, 7.4, 1.6, hot, glow_all)]
    root = Bone("root", (0, 0, 0), cubes=c)
    anims = idle(1.0, breathe("root", 1.0, 0.05), sway("root", 1.0, (0, 0, -3), (0, 0, 3)))
    return preset(fx_model("straw_doll_puppet", [root]), anims, "Boneco de Palha (straw_doll_puppet)")


# ======================================================================= Santuário (Sukuna)

def shrine_slash_arc():
    """Corte do Desmantelar: crescente fino, fio branco-quente sobre carmim, afinando nas pontas."""
    mat = energy("#3d0710", "#e0303c", "#fff4ee", (0, 6, 0), 3, seed=51, cool=False)
    arc = ring("a", (0, 2, 0), 7, 13, 1.7, 0.35, mat, glow_all, a0=20, a1=160, taper=0.65)
    root = Bone("root", (0, 6, 0), cubes=arc)
    anims = idle(0.8, breathe("root", 0.8, 0.12, (1, 0.4, 0)))
    return preset(fx_model("shrine_slash_arc", [root]), anims, "Corte do Santuário (shrine_slash_arc)")


FIRE = ("#5a1404", "#ff7a1a", "#fff6c2")


def fuga_flame_arrow():
    """Fuga (Abrir): flecha de fogo ao longo de z, haste incandescente, ponta branca e penas de chama."""
    core = energy(*FIRE, (0, 4, 4), 6, seed=61, cool=False)
    tip = energy("#ff7a1a", "#ffd27a", "#fffbe8", (0, 4, 9), 2, seed=62, cool=False)
    c = [Cube("shaft", -0.5, 3.5, -8, 0.5, 4.5, 6, core, glow_all),
         Cube("head_a", -1.6, 2.4, 6, 1.6, 5.6, 8, tip, glow_all),
         Cube("head_b", -0.9, 3.1, 8, 0.9, 4.9, 9.5, tip, glow_all),
         Cube("head_c", -0.35, 3.65, 9.5, 0.35, 4.35, 10.8, tip, glow_all)]
    for i, (dx, dy) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):
        lo = (-0.2 if dx == 0 else (0.5 if dx > 0 else -2.2), 4 - 0.2 if dy == 0 else (4.5 if dy > 0 else 1.8), -8)
        hi = (0.2 if dx == 0 else (2.2 if dx > 0 else -0.5), 4 + 0.2 if dy == 0 else (6.2 if dy > 0 else 3.5), -4.5)
        c.append(Cube(f"fletch{i}", *lo, *hi, core, glow_inner))
    root = Bone("root", (0, 4, 0), cubes=c)
    anims = idle(0.6, spin("root", 0.6, axis=2, turns=1, pulse=0.05))
    return preset(fx_model("fuga_flame_arrow", [root]), anims, "Flecha do Fuga (fuga_flame_arrow)")


# ======================================================================= Proporção (Nanami)

def ratio_cleaver():
    """Lâmina do Nanami: espada larga de ponta cega envolta em faixa clara com bolinhas escuras, cabo curto e a
    linha 7:3 acesa em dourado sobre a lâmina."""
    wrap = lambda ctx: px.bandage(ctx, base="#e3dccb", shadow="#8a83a0", dot="#2b2433", pitch=1.6)  # noqa: E731
    grip = solid("#1c1a24", "#3c3848", "#7a7488", 71)
    seven = 1 + 12 * 0.7
    line = energy("#7a5a10", "#ffcf3a", "#fff8d6", (0, seven, 0), 2, seed=72, cool=False)
    c = [Cube("grip", -0.7, -3, -0.6, 0.7, 1, 0.6, grip),
         Cube("guard", -1.6, 1, -0.8, 1.6, 1.8, 0.8, grip),
         Cube("blade", -1.8, 1.8, -0.45, 1.8, 13, 0.45, wrap),
         Cube("tip", -1.5, 13, -0.4, 1.5, 14, 0.4, wrap),
         Cube("mark", -2.0, seven - 0.3, -0.55, 2.0, seven + 0.3, 0.55, line, glow_all)]
    root = Bone("root", (0, 0, 0), cubes=c)
    anims = idle(2.0, sway("root", 2.0, (0, 0, -5), (0, 0, 5)))
    return preset(fx_model("ratio_cleaver", [root]), anims, "Lâmina do Nanami (ratio_cleaver)")


def ratio_line_marker():
    """Marcador 7:3: régua horizontal no alvo com o ponto fraco (70%) destacado e colchetes nas pontas."""
    gold = energy("#6a4a0c", "#ffc531", "#fff7d0", (0, 6, 0), 7, seed=75, cool=False)
    hot = energy("#ff7a1a", "#ffe066", "#ffffff", (2.4, 6, 0), 1.5, seed=76, cool=False)
    c = [Cube("bar", -6, 5.6, -0.3, 6, 6.4, 0.3, gold, glow_all),
         Cube("br_l", -6.8, 4.2, -0.35, -6, 7.8, 0.35, gold, glow_all),
         Cube("br_r", 6, 4.2, -0.35, 6.8, 7.8, 0.35, gold, glow_all),
         Cube("point", 1.6, 3.4, -0.5, 3.2, 8.6, 0.5, hot, glow_all)]
    root = Bone("root", (0, 6, 0), cubes=c)
    anims = idle(1.0, breathe("root", 1.0, 0.1, (1, 0.2, 0)))
    return preset(fx_model("ratio_line_marker", [root]), anims, "Marcador 7:3 (ratio_line_marker)")


# ======================================================================= Construção (Mai)

GUNMETAL = ("#1a1d28", "#4e5468", "#b8c0d2")
CONSTRUCT = ("#123a3a", "#3fe0c8", "#eafffb")


def construction_revolver():
    """Revólver da Mai: cano longo ao longo de z, tambor com sulcos, cabo de madeira e o brilho de energia de
    Construção na boca do cano."""
    metal = solid(*GUNMETAL, seed=81, cool=True, bias=0.5)
    drum = stripe(metal, "#14161f", "z", 1.2, 0.3)
    wood = solid("#3a1e10", "#7a3e1e", "#c9824a", 82)
    hot = energy(*CONSTRUCT, (0, 7, 8), 2)
    c = [Cube("barrel", -0.6, 6.4, -1, 0.6, 7.6, 7, metal),
         Cube("rib", -0.25, 7.6, -1, 0.25, 8.0, 7, metal),
         Cube("drum", -1.3, 5.2, -2.5, 1.3, 7.8, 0.5, drum),
         Cube("frame", -0.7, 4.5, -4.5, 0.7, 7.6, -2.5, metal),
         Cube("hammer", -0.3, 7.6, -4.6, 0.3, 8.6, -3.8, metal),
         Cube("grip", -0.8, 0.5, -5.5, 0.8, 4.5, -3.0, wood),
         Cube("guard", -0.25, 3.4, -2.6, 0.25, 4.5, -0.8, metal),
         Cube("muzzle", -0.4, 6.6, 7, 0.4, 7.4, 7.6, hot, glow_all)]
    root = Bone("root", (0, 5, 0), cubes=c)
    anims = idle(1.8, sway("root", 1.8, (-4, 0, 0), (2, 0, 0)))
    return preset(fx_model("construction_revolver", [root]), anims, "Revólver da Mai (construction_revolver)")


def construction_bullet():
    """Projétil construído: estojo de latão com anéis e ponta de energia verde-água (feito de energia amaldiçoada)."""
    brass = stripe(solid("#5a3a0a", "#c8922a", "#ffe9a0", 85, bias=0.55), "#6a4410", "z", 1.0, 0.25)
    hot = energy(*CONSTRUCT, (0, 4, 3), 2)
    c = [Cube("case", -0.8, 3.2, -3, 0.8, 4.8, 1.5, brass),
         Cube("rim", -0.95, 3.05, -3.4, 0.95, 4.95, -3, brass),
         Cube("tip_a", -0.6, 3.4, 1.5, 0.6, 4.6, 2.8, hot, glow_all),
         Cube("tip_b", -0.3, 3.7, 2.8, 0.3, 4.3, 3.6, hot, glow_all)]
    root = Bone("root", (0, 4, 0), cubes=c)
    anims = idle(0.4, spin("root", 0.4, axis=2, turns=1))
    return preset(fx_model("construction_bullet", [root]), anims, "Projétil construído (construction_bullet)")


def construction_blade():
    """Lâmina construída: faca larga materializada, aço frio com o fio ainda brilhando de Construção."""
    def blade_mat(ctx):
        col = px.metal_blade(ctx, dark="#2a3346", mid="#8a9ab2", light="#effaff")
        m = (ctx.face in ("east", "west"))
        if m:
            col[:] = px.ramp(*CONSTRUCT, 0.8 + ctx.noise(3, 1, 3) * 0.1, cool=True)
        return col

    def blade_glow(ctx):
        return glow_all(ctx) if ctx.face in ("east", "west") else np.zeros((ctx.h, ctx.w))
    grip = stripe(solid("#16181f", "#2e3242", "#646b80", 91), "#3fe0c8", "y", 2.0, 0.3)
    c = [Cube("grip", -0.6, 0, -0.6, 0.6, 4, 0.6, grip),
         Cube("guard", -1.8, 4, -0.7, 1.8, 4.8, 0.7, solid(*GUNMETAL, seed=92, cool=True)),
         Cube("blade1", -1.2, 4.8, -0.3, 1.2, 10, 0.3, blade_mat, blade_glow),
         Cube("blade2", -0.8, 10, -0.25, 0.8, 12.5, 0.25, blade_mat, blade_glow),
         Cube("blade3", -0.3, 12.5, -0.2, 0.3, 13.6, 0.2, blade_mat, blade_glow)]
    root = Bone("root", (0, 0, 0), cubes=c)
    anims = idle(1.2, breathe("root", 1.2, 0.06))
    return preset(fx_model("construction_blade", [root]), anims, "Lâmina construída (construction_blade)")


# ======================================================================= Chamas da Calamidade (Jogo)

ROCK = ("#1a1416", "#4a3a36", "#8a766a")


def jogo_ember_insect():
    """Inseto de brasa: corpo em três segmentos de rocha quente, asas finas incandescentes batendo e olho aceso."""
    body = lava_cracks(*ROCK, "#ff6a10", 101, 0.25)
    wing = energy(*FIRE, (0, 6, 0), 4, seed=102, cool=False)
    eye = energy("#ff7a1a", "#ffd27a", "#ffffff", (0, 6.5, 2.4), 1, seed=103, cool=False)
    c = [Cube("head", -1.0, 5.2, 1.4, 1.0, 7.2, 3.0, body, glow_noise(151, 0.25)),
         Cube("eye", -0.5, 6.0, 3.0, 0.5, 6.8, 3.3, eye, glow_all),
         Cube("thorax", -1.3, 4.8, -0.6, 1.3, 7.4, 1.4, body, glow_noise(151, 0.25)),
         Cube("abdomen", -1.0, 5.0, -3.6, 1.0, 7.0, -0.6, body, glow_noise(151, 0.25))]
    wl = Bone("wing_l", (-1.3, 7.2, 0.4), parent="root",
              cubes=[Cube("wl", -6.0, 7.0, -1.8, -1.3, 7.3, 1.6, wing, glow_all)])
    wr = Bone("wing_r", (1.3, 7.2, 0.4), parent="root",
              cubes=[Cube("wr", 1.3, 7.05, -1.7, 6.0, 7.35, 1.5, wing, glow_all)])
    root = Bone("root", (0, 6, 0), cubes=c)
    anims = idle(0.3, sway("wing_l", 0.3, (0, 0, -25), (0, 0, 25)), sway("wing_r", 0.3, (0, 0, 25), (0, 0, -25)),
                 bob("root", 0.3, 0.3))
    return preset(fx_model("jogo_ember_insect", [root, wl, wr]), anims, "Inseto de Brasa (jogo_ember_insect)")


def jogo_volcano_vent():
    """Mini vulcão: cone de rocha em degraus que brota do chão, cratera de lava borbulhando no topo."""
    rock = lava_cracks(*ROCK, "#ff5a08", 111, 0.38)
    lava = energy("#7a1804", "#ff7a1a", "#fff1a8", (0, 7, 0), 3, seed=112, cool=False)
    c = []
    for i, (r, y0, y1) in enumerate(((6.0, 0, 2), (4.8, 2, 4), (3.8, 4, 6), (3.0, 6, 7.5))):
        rr = r - 0.03 * i
        c.append(Cube(f"tier{i}", -rr, y0, -rr + 0.05 * i, rr, y1, rr - 0.05 * i, rock, glow_noise(161 + i, 0.38)))
    c.append(Cube("crater", -2.0, 7.5, -2.0, 2.0, 8.0, 2.0, lava, glow_all))
    root = Bone("root", (0, 0, 0), cubes=c)
    lava_bone = Bone("lava", (0, 8, 0), parent="root",
                     cubes=[Cube("blob", -1.0, 8.0, -1.0, 1.0, 9.4, 1.0, lava, glow_all)])
    anims = idle(1.0, breathe("root", 1.0, 0.04, (1, 0.6, 1)), bob("lava", 1.0, 1.2))
    return preset(fx_model("jogo_volcano_vent", [root, lava_bone]), anims, "Mini Vulcão (jogo_volcano_vent)")


def jogo_meteor():
    """Meteoro Máximo: rocha gigante em degraus com rachaduras de lava e uma crosta incandescente na frente."""
    rock = lava_cracks(*ROCK, "#ff6a10", 121, 0.3)
    crust = energy(*FIRE, (0, 6, 0), 7, seed=122, cool=False)
    c = sphere("rock", (0, 6, 0), 6, rock, glow_noise(171, 0.3))
    c += [Cube("lump_a", 3.5, 8.0, -3.0, 7.0, 11.0, 1.0, rock, glow_noise(171, 0.3)),
          Cube("lump_b", -6.6, 2.0, -1.5, -3.2, 5.6, 3.1, rock, glow_noise(171, 0.3)),
          Cube("crust", -3.0, 0.2, -3.0, 3.0, 1.2, 3.0, crust, glow_all)]
    root = Bone("root", (0, 6, 0), cubes=c)
    anims = idle(3.0, spin("root", 3.0, axis=0, turns=1))
    return preset(fx_model("jogo_meteor", [root]), anims, "Meteoro (jogo_meteor)")


# ======================================================================= Plantas da Calamidade (Hanami)

BARK = ("#22160e", "#5a3a22", "#9a7046")
SAP = ("#1e4a1a", "#7ad04a", "#f0ffd0")


def bark(seed):
    base = solid(*BARK, seed=seed, scale=2.2)
    moss = px.rgb("#3e6a2a")

    def mat(ctx):
        col = base(ctx)
        m = (ctx.noise(1.8, 2, seed + 9) > 0.35) & (ctx.face == "up")
        col[m] = px.shade(moss, 1.0)
        return col
    return mat


def hanami_root_spike():
    """Raízes do Hanami: três espinhos de madeira em degraus brotando do chão, pontas com seiva verde viva."""
    wood = bark(131)
    sap = energy(*SAP, (0, 10, 0), 3, seed=132, cool=False)
    c = []
    for k, (ox, oz, h) in enumerate(((0, 0, 12), (-3.2, 2.0, 8), (2.8, -2.4, 9))):
        w = 1.6 if k == 0 else 1.2
        segs = 3
        for s in range(segs):
            ww = w * (1 - s * 0.28)
            y0, y1 = h * s / (segs + 1), h * (s + 1) / (segs + 1)
            c.append(Cube(f"r{k}_{s}", ox - ww, y0, oz - ww + 0.01 * k, ox + ww, y1, oz + ww - 0.01 * k, wood))
        tw = w * 0.3
        c.append(Cube(f"r{k}_tip", ox - tw, h * segs / (segs + 1), oz - tw, ox + tw, h, oz + tw, sap, glow_all))
    root = Bone("root", (0, 0, 0), cubes=c)
    anims = idle(1.6, breathe("root", 1.6, 0.06, (0.4, 1, 0.4)))
    return preset(fx_model("hanami_root_spike", [root]), anims, "Raízes do Hanami (hanami_root_spike)")


def hanami_cursed_bud():
    """Broto amaldiçoado: botão fechado verde-escuro com pétalas em degraus e a ponta rosada que drena energia."""
    leaf = solid("#14301a", "#3e7a3a", "#a8e07a", 141, 2.0)
    pink = energy("#6a1a4a", "#ff6ab8", "#fff0fa", (0, 9, 0), 2.5, seed=142, cool=False)
    c = [Cube("stem", -0.4, 0, -0.4, 0.4, 3, 0.4, leaf),
         Cube("base", -1.6, 3, -1.6, 1.6, 5, 1.6, leaf),
         Cube("bulb", -2.2, 5, -2.2, 2.2, 8, 2.2, leaf),
         Cube("upper", -1.5, 8, -1.5, 1.5, 9.5, 1.5, leaf),
         Cube("tip", -0.8, 9.5, -0.8, 0.8, 10.8, 0.8, pink, glow_all)]
    root = Bone("root", (0, 0, 0), cubes=c)
    anims = idle(1.2, breathe("root", 1.2, 0.08), sway("root", 1.2, (-6, 0, 0), (6, 0, 0)))
    return preset(fx_model("hanami_cursed_bud", [root]), anims, "Broto Amaldiçoado (hanami_cursed_bud)")


def hanami_flower_field():
    """Campo de flores: nove flores (caule, corola e miolo) espalhadas em espiral, balançando; o miolo dourado
    brilha de leve (o pólen que acalma a vontade de lutar)."""
    stem = solid("#183a16", "#3e7a2a", "#8ad05a", 151)
    petal = solid("#8a5aa8", "#f4b8e8", "#fff4fb", 152, 2.0, bias=0.6)
    petal_w = solid("#7a8aa8", "#e6eefc", "#ffffff", 153, 2.0, bias=0.6)
    core = energy("#8a5a0a", "#ffd23a", "#fffbe0", (0, 3, 0), 1, seed=154, cool=False)
    bones = []
    golden = math.pi * (3 - math.sqrt(5))
    for i in range(9):
        r = 2.0 + 5.4 * math.sqrt(i / 8)
        a = i * golden
        x, z = round(math.cos(a) * r * 2) / 2, round(math.sin(a) * r * 2) / 2
        h = 2.5 + (i % 3) * 0.8
        p = petal if i % 2 == 0 else petal_w
        e = 0.01 * i
        cubes = [Cube(f"stem{i}", x - 0.25, 0, z - 0.25, x + 0.25, h, z + 0.25, stem),
                 Cube(f"bloom{i}", x - 1.2 - e, h, z - 1.2 - e, x + 1.2 + e, h + 0.8, z + 1.2 + e, p),
                 Cube(f"core{i}", x - 0.5, h + 0.8, z - 0.5, x + 0.5, h + 1.1, z + 0.5, core, glow_all)]
        bones.append(Bone(f"flower{i}", (x, 0, z), parent="root", cubes=cubes))
    root = Bone("root", (0, 0, 0))
    parts = [sway(f"flower{i}", 2.4, (0, 0, -6 if i % 2 else 6), (0, 0, 6 if i % 2 else -6)) for i in range(9)]
    return preset(fx_model("hanami_flower_field", [root] + bones), idle(2.4, *parts), "Campo de Flores (hanami_flower_field)")


FX_PRESETS = {
    "cursed_speech_wave": cursed_speech_wave,
    "projection_frame": projection_frame,
    "limitless_blue": limitless_blue,
    "limitless_red": limitless_red,
    "limitless_purple": limitless_purple,
    "blood_orb": blood_orb,
    "blood_piercing_beam": blood_piercing_beam,
    "blood_blade": blood_blade,
    "straw_doll_hammer": straw_doll_hammer,
    "straw_doll_nail": straw_doll_nail,
    "straw_doll_puppet": straw_doll_puppet,
    "shrine_slash_arc": shrine_slash_arc,
    "fuga_flame_arrow": fuga_flame_arrow,
    "ratio_cleaver": ratio_cleaver,
    "ratio_line_marker": ratio_line_marker,
    "construction_revolver": construction_revolver,
    "construction_bullet": construction_bullet,
    "construction_blade": construction_blade,
    "jogo_ember_insect": jogo_ember_insect,
    "jogo_volcano_vent": jogo_volcano_vent,
    "jogo_meteor": jogo_meteor,
    "hanami_root_spike": hanami_root_spike,
    "hanami_cursed_bud": hanami_cursed_bud,
    "hanami_flower_field": hanami_flower_field,
}
