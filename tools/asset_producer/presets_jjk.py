"""Presets de assets GeckoLib do mod (modelo + pintura + brilho + animação), um por item.

Cada preset devolve um dict:
  model          Model de geckolib_builder (ossos e cubos, com o pintor e o brilho de cada cubo)
  anims          {"idle": {...}} no formato de geckolib_builder.animation_json (easing sempre, nada linear)
  item_model     JSON do models/item/<id>.json (builtin/entity com display, ou ícone 2D)
  icon           função opcional que devolve o ícone 16x16 (RGBA uint8) em textures/item/<id>.png
  preview_extra  cubos só da prévia (ex.: cabeça de manequim), nunca exportados
"""
import numpy as np

import pixel_art_core as px
from geckolib_builder import Bone, Cube, armor_model, item_display, item_model, sway_idle

# ======================================================================= Lança Invertida do Céu

SPEAR_GLOW = "#cfd9ff"      # luz fria (branco-violeta) do fio que anula técnicas
SPEAR_EDGE_FROM_Y = 15.5    # o brilho começa um pouco acima da guarda


def spear_blade(ctx):
    col = px.metal_blade(ctx, dark="#3a4258", mid="#8d99b3", light="#eef4fb")
    g = spear_edge_glow(ctx) > 0
    col[g] = px.rgb(SPEAR_GLOW)
    return col


def spear_edge_glow(ctx):
    """Brilho sutil só no fio (faces finas leste/oeste das peças de lâmina), da guarda até a ponta."""
    if ctx.face not in ("east", "west"):
        return np.zeros((ctx.h, ctx.w))
    return px.glow_where(ctx, ctx.y > SPEAR_EDGE_FROM_Y)


def spear_fuller(ctx):
    """Sulco central: aço escuro azulado com hue-shift, sem brilho (a luz fica nas bordas)."""
    t = 0.3 + ctx.noise(2.0, 1, 13) * 0.08
    return px.outline(ctx, px.face_light(ctx, px.ramp("#262b3d", "#4d566e", "#7d88a3", t, cool=True), cool=True), 0.6)


def spear_iron(ctx):
    """Guarda, colar e gancho: ferro escuro martelado (frio nas sombras, highlight quente no topo)."""
    t = 0.45 + ctx.noise(2.2, 3, 5) * 0.25
    col = px.ramp("#1f2130", "#4b5063", "#9aa0b4", t)
    return px.outline(ctx, px.face_light(ctx, col), 0.55)


def spear_handle(ctx):
    return px.cord_wrap(ctx, cord="#32364f", base="#12131c")


def spear_chain(ctx):
    t = 0.55 + ctx.noise(3.0, 2, 21) * 0.3
    return px.outline(ctx, px.face_light(ctx, px.ramp("#2d3142", "#717889", "#c3cad6", t, cool=True), cool=True), 0.55)


def inverted_spear():
    """Lança Invertida do Céu (adaga do Toji): lâmina reta de dois gumes + segunda ponta em gancho de um lado
    (bifurcada e assimétrica), gancho curto de ferro do outro, cabo trançado, elo na ponta do cabo e corrente.

    Pegada no centro do bloco (y = 8): o display do item segura pelo cabo.
    """
    c = []
    # Elo da ponta do cabo (quadrado vazado no plano XY).
    c += [Cube("ring_l", -2, 1, -0.5, -1, 5, 0.5, spear_chain), Cube("ring_r", 1, 1, -0.5, 2, 5, 0.5, spear_chain),
          Cube("ring_t", -1, 4, -0.5, 1, 5, 0.5, spear_chain), Cube("ring_b", -1, 1, -0.5, 1, 2, 0.5, spear_chain)]
    # Cabo, colar e guarda.
    c += [Cube("pommel_cap", -1.25, 5, -1.25, 1.25, 5.5, 1.25, spear_iron),
          Cube("handle", -1, 5.5, -1, 1, 12, 1, spear_handle),
          Cube("collar", -1.25, 12, -1.25, 1.25, 13, 1.25, spear_iron),
          Cube("guard", -3.5, 13, -0.75, 3.5, 14.5, 0.75, spear_iron),
          # Gancho curto de ferro (+x) que se curva para dentro.
          Cube("hook_a", 3, 14.5, -0.5, 4, 16, 0.5, spear_iron),
          Cube("hook_b", 2.5, 16, -0.5, 3.5, 17, 0.5, spear_iron),
          Cube("hook_tip", 2, 16.5, -0.5, 2.5, 17.5, 0.5, spear_iron)]
    # Lâmina principal afinando em degraus até a ponta.
    c += [Cube("blade_1", -1.25, 14.5, -0.4, 1.25, 22, 0.4, spear_blade, glow=spear_edge_glow),
          Cube("blade_2", -1, 22, -0.35, 1, 25, 0.35, spear_blade, glow=spear_edge_glow),
          Cube("blade_3", -0.6, 25, -0.3, 0.6, 27, 0.3, spear_blade, glow=spear_edge_glow),
          Cube("blade_tip", -0.25, 27, -0.25, 0.25, 28.5, 0.25, spear_blade, glow=spear_edge_glow),
          Cube("fuller", -0.3, 15, -0.5, 0.3, 24.5, 0.5, spear_fuller)]
    # Segunda ponta (-x): sai da guarda, sobe e curva para fora, formando o gancho duplo com o ferro do outro lado.
    c += [Cube("prong_1", -3.5, 14.5, -0.3, -2.25, 17, 0.3, spear_blade, glow=spear_edge_glow),
          Cube("prong_2", -4, 17, -0.3, -3, 19, 0.3, spear_blade, glow=spear_edge_glow),
          Cube("prong_3", -4.25, 19, -0.25, -3.5, 20.5, 0.25, spear_blade, glow=spear_edge_glow),
          Cube("prong_tip", -4.5, 20.5, -0.2, -4, 21.5, 0.2, spear_blade, glow=spear_edge_glow)]
    # Corrente: dois elos alternando o plano, num osso próprio que balança na animação.
    links = [Cube("link1_l", -1, -1.5, -0.25, -0.5, 1, 0.25, spear_chain),
             Cube("link1_r", 0.5, -1.5, -0.25, 1, 1, 0.25, spear_chain),
             Cube("link2_f", -0.25, -4.5, -1, 0.25, -1, -0.5, spear_chain),
             Cube("link2_b", -0.25, -4.5, 0.5, 0.25, -1, 1, spear_chain),
             Cube("link2_bot", -0.25, -5, -1, 0.25, -4.5, 1, spear_chain)]
    chain = Bone("chain", (0, 1, 0), parent="root", cubes=links)
    model = item_model("inverted_spear", c, [chain])
    anims = {"idle": sway_idle("chain")}
    return {"model": model, "anims": anims, "item_model": item_display(), "icon": None, "preview_extra": None,
            "title": "Lança Invertida do Céu (inverted_spear) - GeoItem"}


# ======================================================================= Venda do Gojo

SIX_EYES_CORE = "#5ff4ff"
SIX_EYES_RIM = "#a9f0ff"
EYE_X = (-1.75, 1.75)
EYE_Y = 27.85


def blindfold_cloth(ctx):
    return px.dark_fabric(ctx, base="#16161f")


def blindfold_front(ctx):
    """Relevo da frente: o mesmo pano com o halo azul do Seis Olhos atravessando; as fendas viram luz."""
    col = blindfold_cloth(ctx)
    if ctx.face != "north":
        return col
    for ex in EYE_X:
        r2 = ((ctx.x - ex) / 1.5) ** 2 + ((ctx.y - EYE_Y) / 0.9) ** 2
        col = col + np.exp(-r2 * 1.4)[..., None] * np.array([10, 38, 64])
    core, rim = six_eyes_masks(ctx)
    col[rim] = px.rgb(SIX_EYES_RIM)
    col[core] = px.rgb(SIX_EYES_CORE)
    return col


def six_eyes_masks(ctx):
    core = np.zeros((ctx.h, ctx.w), bool)
    rim = np.zeros((ctx.h, ctx.w), bool)
    for ex in EYE_X:
        dx, dy = np.abs(ctx.x - ex), np.abs(ctx.y - EYE_Y)
        core |= (dx < 0.55) & (dy < 0.3)
        rim |= (dx < 1.05) & (dy < 0.3) & ~core
    return core, rim


def six_eyes_glow(ctx):
    """Seis Olhos: núcleo ciano intenso e borda em ciano claro (alfa 255), só na face da frente do relevo."""
    g = np.zeros((ctx.h, ctx.w))
    if ctx.face != "north":
        return g
    core, rim = six_eyes_masks(ctx)
    g[core | rim] = 255
    return g


def mannequin(ctx):
    return px.face_light(ctx, px.ramp("#5f6273", "#8d8f99", "#b9bbc4", 0.5 + ctx.noise(2, 1, 41) * 0.1))


def gojo_blindfold():
    """Venda do Gojo: faixa preta justa na altura dos olhos, por fora da camada de chapéu (4,5..5,0), com relevo
    na frente, nó na nuca e duas pontas que balançam. Seis Olhos emissivos em ciano através do pano."""
    y0, y1 = 26.5, 29.5
    band = [Cube("band_front", -5, y0, -5, 5, y1, -4.5, blindfold_cloth),
            Cube("relief", -3.5, 27, -5.25, 3.5, 29, -5, blindfold_front, glow=six_eyes_glow),
            Cube("band_back", -5, y0, 4.5, 5, y1, 5, blindfold_cloth),
            Cube("band_left", -5, y0, -4.5, -4.5, y1, 4.5, blindfold_cloth),
            Cube("band_right", 4.5, y0, -4.5, 5, y1, 4.5, blindfold_cloth),
            Cube("knot", -1, 27, 5, 1, 29.5, 6, blindfold_cloth)]
    tails = Bone("tails", (0, 28.5, 5.5), parent="armorHead", cubes=[
        Cube("tail_l", -1.75, 22.5, 5.25, -0.5, 28, 5.75, blindfold_cloth),
        Cube("tail_r", 0.5, 22, 5.4, 1.75, 28, 5.9, blindfold_cloth)])
    model = armor_model("gojo_blindfold", {"armorHead": band}, [tails])
    anims = {"idle": sway_idle("tails", length=3.0, rot_a=(6, 0, 0), rot_b=(16, 0, 3))}
    item_json = {"parent": "minecraft:item/generated", "textures": {"layer0": "sorcerers:item/gojo_blindfold"}}
    extra = [Cube("mannequin_head", -4, 24, -4, 4, 32, 4, mannequin)]
    return {"model": model, "anims": anims, "item_model": item_json, "icon": blindfold_icon,
            "preview_extra": extra, "title": "Venda do Gojo (gojo_blindfold) - armadura GeckoLib (armorHead)"}


def blindfold_icon():
    """Ícone 16x16 do inventário: laço de pano visto de frente (hue-shift do preto para o roxo), nó com pontas e
    os Seis Olhos em ciano. Contorno escuro saturado, nunca #000000."""
    pal = {
        ".": None, "o": "#0d0b1a", "d": "#1b1a2a", "m": "#2a2840", "h": "#45405f", "b": SIX_EYES_CORE, "c": "#2f6f92",
    }
    grid = [
        "................",
        "................",
        "................",
        "...oooooooooo...",
        "..ohhhhhhhhhho..",
        ".omdcbcddcbcdmo.",
        ".odmmmmmmmmmmdo.",
        "..oddddddddddo..",
        "...oooooooooo...",
        "......omho......",
        ".....odoodo.....",
        ".....omo.omo....",
        "....odo...odo...",
        "....oo.....oo...",
        "................",
        "................",
    ]
    out = np.zeros((16, 16, 4), dtype=np.uint8)
    for y, row in enumerate(grid):
        for x, ch in enumerate(row.ljust(16, ".")[:16]):
            col = pal.get(ch)
            if col:
                out[y, x, :3] = px.rgb(col).astype(np.uint8)
                out[y, x, 3] = 255
    return out

# ======================================================================= Talismã da Fortuna

FORTUNE_GOLD = "#ffd65a"   # luz dourada da escrita do selo


def talisman_paper(ctx):
    """Papel de ofuda envelhecido: creme com fibras (ruído), sombra puxando para o roxo e contorno marrom.
    Na frente (norte), três linhas de escrita em dourado brilhante e uma faixa vermelha no topo e na base."""
    t = 0.55 + ctx.noise(3.0, 3, 41) * 0.18
    col = px.ramp("#8c6f55", "#e6d3a8", "#fff6da", t)
    if ctx.face in ("north", "south"):
        band = (ctx.y > 13.0) | (ctx.y < 3.5)
        col[band] = px.ramp("#5a1420", "#a8262f", "#e2553f", t[band] * 0.9)
        glyph = fortune_glyph_mask(ctx)
        col[glyph] = px.rgb(FORTUNE_GOLD)
    return px.outline(ctx, px.face_light(ctx, col), 0.5)


def fortune_glyph_mask(ctx):
    """Escrita estilizada (traço vertical + três travessões) no centro da frente e do verso."""
    if ctx.face not in ("north", "south"):
        return np.zeros((ctx.h, ctx.w), dtype=bool)
    x, y = ctx.x, ctx.y
    stem = (np.abs(x) < 0.3) & (y > 4.0) & (y < 12.5)
    bars = (np.abs(x) < 1.3) & ((np.abs(y - 11.5) < 0.26) | (np.abs(y - 9.0) < 0.26) | (np.abs(y - 6.5) < 0.26))
    dots = (np.abs(np.abs(x) - 1.0) < 0.3) & (np.abs(y - 5.0) < 0.3)
    return stem | bars | dots


def talisman_glow(ctx):
    return px.glow_where(ctx, fortune_glyph_mask(ctx))


def talisman_seal(ctx):
    """Carimbo vermelho do selo (hanko) em relevo, com o centro em ouro emissivo."""
    t = 0.5 + ctx.noise(4.0, 2, 7) * 0.2
    col = px.ramp("#4a0f1c", "#b3202e", "#ff6a4a", t)
    core = (np.abs(ctx.x) < 0.5) & (np.abs(ctx.y - 3.0) < 0.5) & (ctx.face == "north")
    col[core] = px.rgb(FORTUNE_GOLD)
    return px.outline(ctx, px.face_light(ctx, col), 0.5)


def talisman_seal_glow(ctx):
    if ctx.face != "north":
        return np.zeros((ctx.h, ctx.w))
    return px.glow_where(ctx, (np.abs(ctx.x) < 0.5) & (np.abs(ctx.y - 3.0) < 0.5))


def talisman_cord(ctx):
    t = 0.5 + ctx.noise(3.0, 2, 17) * 0.25
    return px.outline(ctx, px.face_light(ctx, px.ramp("#3d0c16", "#9a1d2b", "#e8584a", t)), 0.55)


def fortune_talisman():
    """Talismã da Fortuna: ofuda de papel creme com faixas vermelhas, escrita dourada emissiva, carimbo hanko na
    base e cordão vermelho com borla no topo. Flutua e respira devagar (idle). Pegada no centro (y = 8)."""
    paper = [Cube("paper", -2.5, 2, -0.25, 2.5, 14, 0.25, talisman_paper, glow=talisman_glow)]
    seal = [Cube("seal", -1, 2, -0.75, 1, 4, -0.25, talisman_seal, glow=talisman_seal_glow)]
    cord = [Cube("cord_loop_l", -1, 14, -0.25, -0.5, 15.5, 0.25, talisman_cord),
            Cube("cord_loop_r", 0.5, 14, -0.25, 1, 15.5, 0.25, talisman_cord),
            Cube("cord_loop_t", -1, 15.5, -0.25, 1, 16, 0.25, talisman_cord),
            Cube("tassel", -0.5, 0, -0.25, 0.5, 2, 0.25, talisman_cord)]
    body = Bone("body", (0, 8, 0), parent="root", cubes=paper + seal + cord)
    model = item_model("fortune_talisman", [], [body])
    anims = {"idle": {"length": 2.4, "loop": True, "bones": {"body": {
        "position": [(0.0, [0, 0, 0], "easeInOutSine"), (1.2, [0, 0.6, 0], "easeInOutSine"), (2.4, [0, 0, 0], "easeInOutSine")],
        "rotation": [(0.0, [0, -6, -2], "easeInOutSine"), (1.2, [0, 6, 2], "easeInOutSine"), (2.4, [0, -6, -2], "easeInOutSine")],
        "scale": [(0.0, [1, 1, 1], "easeInOutSine"), (1.2, [1.03, 1.03, 1.03], "easeInOutSine"), (2.4, [1, 1, 1], "easeInOutSine")]}}}}
    # Slot: escala 0,8 (13 px de altura) centralizada (y = -8,16 * 0,8). Mão: papel pequeno, pegada no terço de baixo.
    return {"model": model, "anims": anims, "item_model": item_display(hand=(0, 0, 0), gui=(0, 0, 0), gui_offset=(0, -6.5, 0),
            gui_scale=0.8, particle="minecraft:item/paper", fp_scale=0.45, fp_offset=(1, -0.5, 1), tp_scale=0.5,
            tp_offset=(0, -1.5, 0.5), ground_scale=0.4, ground_offset=(0, -1, 0), fixed_offset=(0, -7, 0), fixed_scale=0.85),
            "icon": None, "preview_extra": None,
            "title": "Talismã da Fortuna (fortune_talisman) - GeoItem"}


PRESETS = {
    "fortune_talisman": fortune_talisman,
    "inverted_spear": inverted_spear,
    "gojo_blindfold": gojo_blindfold,
}
