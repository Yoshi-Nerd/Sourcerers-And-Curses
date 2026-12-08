"""Pixel art procedural do Produtor de Assets: paleta com hue-shifting, contorno escuro automático, metal de lâmina,
faixas/bandagens enroladas, tecido de uniforme com botões dourados em espiral, máscara emissiva (_glowmask) e a
prévia ampliada (render em software com NEAREST).

Regras (CLAUDE.md):
- Nada de cor chapada: toda cor sai de rampa com hue-shifting (sombra puxa para azul/roxo, luz para amarelo/ciano).
- Contorno de 1 texel escuro e saturado, nunca #000000.
- Glowmask: mesmo tamanho da textura, fundo 100% transparente, só os pixels que brilham. O GeckoLib copia a cor
  da base para a camada brilhante com o alfa do glowmask e APAGA o pixel da base: pinte a cor da luz na própria
  base e use alfa 255.
"""
import colorsys
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

from geckolib_builder import FACE_SHADE, face_frame

# ---------------------------------------------------------------- pintura

class FaceCtx:
    """O que o pintor recebe: tamanho da face em texels, coordenadas de mundo por texel e utilidades."""

    def __init__(self, model, cube, face, rect, rng):
        u0, v0, w, h = rect
        self.model, self.cube, self.face = model, cube, face
        self.w, self.h = w, h
        self.shade = FACE_SHADE[face]
        self.rng = rng
        d = model.density
        uu = (np.arange(w) + 0.5) / d
        vv = (np.arange(h) + 0.5) / d
        U, V = np.meshgrid(uu, vv)
        p0, du, dv = face_frame(cube, face)
        self.x = p0[0] + du[0] * U + dv[0] * V
        self.y = p0[1] + du[1] * U + dv[1] * V
        self.z = p0[2] + du[2] * U + dv[2] * V
        self.iu, self.iv = np.meshgrid(np.arange(w), np.arange(h))
        # Distância (em texels) até a borda da face: base do contorno escuro.
        self.edge = np.minimum(np.minimum(self.iu, w - 1 - self.iu), np.minimum(self.iv, h - 1 - self.iv))

    def noise(self, scale=1.0, octaves=2, seed=0):
        return value_noise(self.x, self.y, self.z, scale, octaves, seed)


def _hash3(ix, iy, iz, seed):
    h = (ix * 374761393 + iy * 668265263 + iz * 2147483647 + seed * 144665) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def value_noise(x, y, z, scale=1.0, octaves=2, seed=0):
    """Ruído de valor 3D trilinear (-1..1), determinístico: o mesmo ponto do modelo dá o mesmo valor em toda face."""
    total = np.zeros_like(x, dtype=np.float64)
    amp, norm, s = 1.0, 0.0, scale
    for o in range(octaves):
        px, py, pz = x * s, y * s, z * s
        ix, iy, iz = np.floor(px).astype(np.int64), np.floor(py).astype(np.int64), np.floor(pz).astype(np.int64)
        fx, fy, fz = px - ix, py - iy, pz - iz
        fx, fy, fz = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy), fz * fz * (3 - 2 * fz)
        acc = np.zeros_like(total)
        for cx in (0, 1):
            for cy in (0, 1):
                for cz in (0, 1):
                    wgt = (fx if cx else 1 - fx) * (fy if cy else 1 - fy) * (fz if cz else 1 - fz)
                    acc += wgt * _hash3(ix + cx, iy + cy, iz + cz, seed + o)
        total += amp * (acc * 2 - 1)
        norm += amp
        amp *= 0.5
        s *= 2.0
    return total / norm


def rgb(hexstr):
    hexstr = hexstr.lstrip("#")
    return np.array([int(hexstr[i:i + 2], 16) for i in (0, 2, 4)], dtype=np.float64)


def fill(ctx, color):
    return np.broadcast_to(rgb(color) if isinstance(color, str) else np.asarray(color, float), (ctx.h, ctx.w, 3)).copy()


def lerp_color(a, b, t):
    a = rgb(a) if isinstance(a, str) else np.asarray(a, float)
    b = rgb(b) if isinstance(b, str) else np.asarray(b, float)
    t = np.clip(t, 0, 1)[..., None]
    return a + (b - a) * t


# Tintas do hue-shifting: a sombra puxa para azul/roxo, a luz para amarelo quente (ou ciano em metal frio).
SHADOW_TINT = rgb("#2b2160")
WARM_LIGHT = rgb("#ffe7a3")
COOL_LIGHT = rgb("#c6fbff")
OUTLINE_FLOOR = 14.0  # contorno nunca chega a #000000


def _c(color):
    return rgb(color) if isinstance(color, str) else np.asarray(color, float)


def shade(col, k, cool=False):
    """Hue-shifted shading: k < 1 escurece puxando o matiz para azul/roxo; k > 1 clareia puxando para
    amarelo (ou ciano com cool=True). Funciona em cor única ou em array (..., 3)."""
    col = np.asarray(col, float)
    k = np.asarray(k, float)
    if k.ndim:
        k = k[..., None]
    dark = col * np.minimum(k, 1.0)
    t_dark = np.clip((1.0 - k) * 0.55, 0, 0.45)
    dark = dark + (SHADOW_TINT * np.minimum(k, 1.0) - dark) * t_dark
    light_tint = COOL_LIGHT if cool else WARM_LIGHT
    t_light = np.clip((k - 1.0) * 0.9, 0, 0.6)
    return dark + (light_tint - dark) * t_light


def ramp(dark, mid, light, t, cool=False):
    """Rampa de 3 cores da paleta (t 0..1), já com hue-shift nas pontas: base para gradientes metálicos e tecidos."""
    t = np.clip(np.asarray(t, float), 0, 1)
    lo = lerp_color(shade(_c(dark), 0.92), _c(mid), t * 2)
    hi = lerp_color(_c(mid), shade(_c(light), 1.08, cool), t * 2 - 1)
    return np.where((t < 0.5)[..., None], lo, hi)


def face_light(ctx, col, cool=False):
    """Luz fixa por face (topo claro, laterais e base escuras) com hue-shifting, nunca multiplicação chapada."""
    return shade(col, 0.62 + 0.5 * ctx.shade, cool)


def outline(ctx, col, amount=0.55, width=1):
    """Auto-outline: a borda de 1 texel de cada face vira a sombra profunda da própria cor (hue-shift para roxo),
    com piso de OUTLINE_FLOOR para nunca virar preto puro."""
    m = (ctx.edge < width)[..., None]
    dark = np.maximum(shade(col, amount), OUTLINE_FLOOR)
    return np.where(m, dark, col)


# ---------------------------------------------------------------- materiais genéricos

def metal_blade(ctx, dark="#3d4560", mid="#8f9bb4", light="#e9f0fa", edge_faces=("east", "west"), ridge_x=0.0):
    """Aço de lâmina: gradiente do sulco (escuro, frio) para o fio (claro, ciano), reflexo diagonal e fio quase branco
    nas faces finas. Sem cor chapada em nenhum texel."""
    if ctx.face in edge_faces:
        t = 0.82 + ctx.noise(2.5, 1, 9) * 0.12
        return ramp(dark, mid, light, t, cool=True)
    if ctx.face in ("up", "down"):
        return face_light(ctx, ramp(dark, mid, light, 0.55 + ctx.noise(3, 1, 4) * 0.1, cool=True), cool=True)
    half = max(0.25, float(np.abs(ctx.x - ridge_x).max()))
    t = (np.abs(ctx.x - ridge_x) / half) ** 1.5
    streak = np.exp(-((ctx.y - ctx.x * 1.4 - 20.0) ** 2) / 5.0) * 0.22   # reflexo diagonal
    t = t * 0.85 + streak + ctx.noise(3.0, 2, 11) * 0.04
    return outline(ctx, face_light(ctx, ramp(dark, mid, light, t, cool=True), cool=True), 0.6)


def bandage(ctx, base="#d9d4c8", shadow="#8f8aa3", dot=None, pitch=1.5, diagonal=True):
    """Faixas/bandagens enroladas: tiras diagonais com sobreposição sombreada; dot = cor dos pontinhos (Nanami)."""
    d = ctx.model.density
    s = (ctx.y + ((ctx.x + ctx.z) * 0.6 if diagonal else 0)) / pitch
    phase = s - np.floor(s)
    col = ramp(shadow, base, shade(_c(base), 1.15), 0.25 + phase * 0.75)
    col = col + ctx.noise(4, 1, 23)[..., None] * 4
    if dot is not None:
        dots = ((np.floor(ctx.y * d) + np.floor((ctx.x + ctx.z) * d) * 3) % 7 == 0) & (phase > 0.3) & (phase < 0.8)
        col[dots] = _c(dot)
    return outline(ctx, face_light(ctx, col), 0.6)


def cord_wrap(ctx, cord="#2c3048", base="#14151f", pitch=1.0):
    """Cabo trançado (tsuka-ito): losangos de cordão sobre a alma escura, com hue-shift nas dobras."""
    d = ctx.model.density
    k = (np.floor(ctx.y * d / pitch) + np.floor((ctx.x + ctx.z) * d / pitch)) % 4
    t = 0.55 + ctx.noise(4, 1, 17) * 0.25
    col = np.where((k < 2)[..., None], ramp(base, cord, shade(_c(cord), 1.3), t), shade(_c(base), 0.9 + 0.1 * t))
    if ctx.face in ("up", "down"):
        col = ramp(base, cord, cord, 0.3 + ctx.noise(5, 1, 2) * 0.1)
    return outline(ctx, face_light(ctx, col), 0.6)


def dark_fabric(ctx, base="#1a1d33", seam=True):
    """Tecido escuro de uniforme (azul-marinho quase preto): trama fina, dobras e costura nas bordas."""
    d = ctx.model.density
    weave = ((np.floor(ctx.x * d) + np.floor(ctx.y * d) + np.floor(ctx.z * d)) % 2) * 0.05
    fold = np.sin(ctx.y * 2.1 + ctx.x * 0.4) * 0.05
    t = 0.5 + weave + fold + ctx.noise(3, 2, 31) * 0.05
    # Tecido escuro: luz puxa para o frio (azul/ciano), sombra para o roxo; costura um tom acima, sem virar faixa.
    col = ramp(shade(_c(base), 0.6), _c(base), shade(_c(base), 1.35, cool=True), t, cool=True)
    if seam and ctx.face in ("north", "south", "east", "west"):
        m = (ctx.iv == 0) | (ctx.iv == ctx.h - 1)
        col[m] = shade(_c(base), 1.12, cool=True)
    return face_light(ctx, col, cool=True)


def spiral_button(ctx, cx, cy, r=0.75, gold="#c99a2e", fabric=None):
    """Botão dourado com espiral (uniforme Jujutsu) desenhado na face, centro (cx, cy) em unidades de modelo."""
    col = fabric if fabric is not None else dark_fabric(ctx)
    dx, dy = ctx.x - cx, ctx.y - cy
    rr = np.sqrt(dx * dx + dy * dy)
    inside = rr < r
    ang = np.arctan2(dy, dx)
    spiral = np.mod(ang / (2 * np.pi) + rr / (r * 0.55), 1.0) < 0.5
    g = _c(gold)
    col = col.copy()
    col[inside & spiral] = shade(g, 1.2)[None, :] if g.ndim == 1 else shade(g, 1.2)
    col[inside & ~spiral] = shade(g, 0.75)
    ring = (rr >= r) & (rr < r + 0.5 / ctx.model.density)
    col[ring] = shade(g, 0.45)
    return col


def glow_where(ctx, mask, alpha=255):
    """Máscara emissiva a partir de um booleano da face (fundo 0, pixels marcados com o alfa dado)."""
    g = np.zeros((ctx.h, ctx.w))
    g[mask] = alpha
    return g


def paint(model, seed=1):
    """Pinta a textura base e o glowmask: devolve dois arrays (H, W, 4) uint8."""
    tex = np.zeros((model.tex_h, model.tex_w, 4), dtype=np.float64)
    glow = np.zeros((model.tex_h, model.tex_w), dtype=np.float64)
    rng = np.random.default_rng(seed)
    for _, c in model.cubes():
        for f in c.faces:
            u, v, w, h = c.uv[f]
            ctx = FaceCtx(model, c, f, (u, v, w, h), rng)
            col = np.asarray(c.mat(ctx), dtype=np.float64)
            tex[v:v + h, u:u + w, :3] = col
            tex[v:v + h, u:u + w, 3] = 255
            if c.glow is not None:
                g = np.asarray(c.glow(ctx), dtype=np.float64)
                glow[v:v + h, u:u + w] = np.clip(g, 0, 255)
    base = np.clip(np.round(tex), 0, 255).astype(np.uint8)
    mask = np.zeros((model.tex_h, model.tex_w, 4), dtype=np.uint8)
    on = glow > 0
    mask[on, 0:3] = 255
    mask[on, 3] = np.clip(np.round(glow[on]), 1, 255).astype(np.uint8)
    return base, mask


# ---------------------------------------------------------------- prévia

def _rot(yaw, pitch):
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rx = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]])
    return rx @ ry


NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
LIGHT = np.array([-0.35, 0.8, -0.5])
LIGHT = LIGHT / np.linalg.norm(LIGHT)


def render_view(model, base, mask, yaw, pitch, scale, extra_cubes=()):
    """Rasteriza o modelo em projeção ortográfica com z-buffer, amostragem nearest e brilho com bloom.

    Com yaw 0 a câmera fica ao norte olhando para o sul: vê a frente (face north) do modelo; pitch > 0 olha de cima.
    """
    R = _rot(yaw, pitch)
    cubes = [(c, base, mask) for _, c in model.cubes()] + [(c, t, m) for c, t, m in extra_cubes]
    pts = []
    for c, _, _ in cubes:
        for x in (c.lo[0], c.hi[0]):
            for y in (c.lo[1], c.hi[1]):
                for z in (c.lo[2], c.hi[2]):
                    pts.append(R @ np.array([-x, -y, z]))
    pts = np.array(pts)
    pad = 2.0
    mn, mx = pts.min(axis=0) - pad, pts.max(axis=0) + pad
    W = int(math.ceil((mx[0] - mn[0]) * scale))
    H = int(math.ceil((mx[1] - mn[1]) * scale))
    color = np.zeros((H, W, 3))
    alpha = np.zeros((H, W))
    glowbuf = np.zeros((H, W, 3))
    zbuf = np.full((H, W), np.inf)
    ys, xs = np.mgrid[0:H, 0:W]
    px = xs + 0.5
    py = ys + 0.5

    def proj(p):
        q = R @ np.array([-p[0], -p[1], p[2]])
        return np.array([(q[0] - mn[0]) * scale, (q[1] - mn[1]) * scale, q[2]])

    for c, tex, gm in cubes:
        for f in c.faces:
            n = R @ (np.array(NORMALS[f], dtype=float) * np.array([-1, -1, 1]))
            if n[2] >= 0:  # a câmera olha para +z: só faces viradas para -z aparecem
                continue
            fw, fh = c.face_units(f)
            p0, du, dv = face_frame(c, f)
            s0 = proj(p0)
            su = proj(np.add(p0, np.multiply(du, fw))) - s0
            sv = proj(np.add(p0, np.multiply(dv, fh))) - s0
            m = np.array([[su[0], sv[0]], [su[1], sv[1]]])
            det = np.linalg.det(m)
            if abs(det) < 1e-9:
                continue
            inv = np.linalg.inv(m)
            corners = np.array([s0, s0 + su, s0 + sv, s0 + su + sv])
            x0, x1 = max(0, int(corners[:, 0].min())), min(W, int(corners[:, 0].max()) + 2)
            y0, y1 = max(0, int(corners[:, 1].min())), min(H, int(corners[:, 1].max()) + 2)
            if x0 >= x1 or y0 >= y1:
                continue
            dx = px[y0:y1, x0:x1] - s0[0]
            dy = py[y0:y1, x0:x1] - s0[1]
            a = inv[0, 0] * dx + inv[0, 1] * dy
            b = inv[1, 0] * dx + inv[1, 1] * dy
            inside = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
            depth = s0[2] + a * su[2] + b * sv[2]
            zb = zbuf[y0:y1, x0:x1]
            vis = inside & (depth < zb)
            if not vis.any():
                continue
            u, v, rw, rh = c.uv[f]
            tu = np.clip((u + a * rw).astype(int), u, u + rw - 1)
            tv = np.clip((v + b * rh).astype(int), v, v + rh - 1)
            texel = tex[tv, tu].astype(float)
            g = gm[tv, tu, 3].astype(float) / 255.0 if gm is not None else np.zeros_like(a)
            nn = np.array(NORMALS[f], dtype=float)
            lam = 0.55 + 0.45 * max(0.0, float(nn @ LIGHT))
            lit = texel[..., :3] * lam
            emissive = texel[..., :3] * g[..., None]
            shaded = lit * (1 - g[..., None]) + emissive
            cview = color[y0:y1, x0:x1]
            gview = glowbuf[y0:y1, x0:x1]
            aview = alpha[y0:y1, x0:x1]
            cview[vis] = shaded[vis]
            gview[vis] = emissive[vis]
            aview[vis] = 1.0
            zb[vis] = depth[vis]
    # Bloom: brilho borrado somado por cima (o shader do jogo não faz isso; aqui só para ler a camada emissiva).
    gimg = Image.fromarray(np.clip(glowbuf, 0, 255).astype(np.uint8), "RGB")
    bloom = np.asarray(gimg.filter(ImageFilter.GaussianBlur(scale * 0.9)), dtype=float) * 1.6
    bloom_a = np.clip(bloom.max(axis=2) / 255.0, 0, 1)
    out = np.zeros((H, W, 4))
    out[..., :3] = np.clip(color * alpha[..., None] + bloom, 0, 255)
    out[..., 3] = np.clip(np.maximum(alpha, bloom_a) * 255, 0, 255)
    return Image.fromarray(out.astype(np.uint8), "RGBA")


def preview_sheet(model, base, mask, path, title, extra_cubes=(), scale=14):
    """Folha de prévia: frente, 3/4 e lateral ampliados + a textura e o glowmask em escala nearest."""
    views = [("frente", 0, 0), ("3/4", 35, 22), ("lateral", 90, 0), ("costas 3/4", 215, 15)]
    imgs = [(label, render_view(model, base, mask, yaw, pitch, scale, extra_cubes)) for label, yaw, pitch in views]
    tz = max(4, min(12, 384 // max(model.tex_w, model.tex_h)))
    tex_img = Image.fromarray(base, "RGBA").resize((model.tex_w * tz, model.tex_h * tz), Image.NEAREST)
    mask_img = Image.fromarray(mask, "RGBA").resize((model.tex_w * tz, model.tex_h * tz), Image.NEAREST)
    margin, label_h = 24, 22
    row_h = max(im.height for _, im in imgs)
    width = sum(im.width for _, im in imgs) + margin * (len(imgs) + 1)
    width = max(width, tex_img.width * 2 + margin * 3)
    height = margin + label_h + row_h + margin + label_h + tex_img.height + margin + 18
    sheet = Image.new("RGBA", (width, height), (0, 0, 0, 255))
    # Fundo em degradê escuro (a leitura do brilho depende de fundo escuro).
    grad = np.linspace(34, 14, height)[:, None, None] * np.array([0.85, 0.85, 1.0])
    sheet = Image.fromarray(np.dstack([np.broadcast_to(grad, (height, width, 3)).astype(np.uint8),
                                       np.full((height, width), 255, np.uint8)]), "RGBA")
    d = ImageDraw.Draw(sheet)
    font = _font(14)
    d.text((margin, 4), title, fill=(230, 230, 240, 255), font=font)
    x = margin
    for label, im in imgs:
        d.text((x, margin + 4), label, fill=(170, 170, 190, 255), font=font)
        sheet.alpha_composite(im, (x, margin + label_h + (row_h - im.height) // 2))
        x += im.width + margin
    y = margin + label_h + row_h + margin
    checker = _checker(tex_img.size)
    d.text((margin, y), f"textura {model.tex_w}x{model.tex_h}", fill=(170, 170, 190, 255), font=font)
    d.text((margin * 2 + tex_img.width, y), "_glowmask (alfa)", fill=(170, 170, 190, 255), font=font)
    t1 = checker.copy()
    t1.alpha_composite(tex_img)
    t2 = checker.copy()
    t2.alpha_composite(mask_img)
    sheet.alpha_composite(t1, (margin, y + label_h))
    sheet.alpha_composite(t2, (margin * 2 + tex_img.width, y + label_h))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    sheet.convert("RGB").save(path, optimize=True)


def _font(size):
    for name in ("segoeui.ttf", "arial.ttf", "DejaVuSans.ttf"):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            continue
    return ImageFont.load_default()


def _checker(size, cell=8):
    w, h = size
    ys, xs = np.mgrid[0:h, 0:w]
    c = (((xs // cell) + (ys // cell)) % 2) * 18 + 40
    return Image.fromarray(np.dstack([c, c, c, np.full_like(c, 255)]).astype(np.uint8), "RGBA")
