#!/usr/bin/env python3
"""Gera as skins 64x64 (formato Minecraft moderno, com camadas externas) dos 20 NPCs do mod.

Estilo único para todos (canônicos e originais): rampas de cor com deslocamento de matiz (sombras frias,
luzes quentes), luz vinda da frente-alto-direita do personagem, cabelo em mechas com faixa de brilho,
olhos de anime com cílio e brilho, sombra do cabelo na testa, roupas com costuras, botões, punhos e barra
na camada externa para dar volume.

Uso:  python tools/gen_npc_skins.py [--preview CAMINHO.png]
Saída: src/main/resources/assets/sorcerers/textures/entity/npc/<chave>.png
As flags Slim/Classic de cada NPC ficam em tools/gen_asset_pipeline.py (NPCS) e precisam bater com SLIM abaixo.
"""
import colorsys
import os
import struct
import sys
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "sorcerers", "textures", "entity", "npc")

# ------------------------------------------------------------------------------------------------ PNG

def write_png(path, pixels):
    h = len(pixels)
    w = len(pixels[0])
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            raw.extend(pixels[y][x])

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


# ------------------------------------------------------------------------------------------------ cor

def _clamp(v):
    return 0.0 if v < 0.0 else 1.0 if v > 1.0 else v


def _hue_toward(h, target, amt):
    d = ((target - h + 0.5) % 1.0) - 0.5
    return (h + d * amt) % 1.0


_TONE = {}


def tone(rgb, lv):
    """Tom de uma rampa: lv<0 sombra (mais fria e saturada), lv>0 luz (mais quente e clara)."""
    key = (rgb[:3], lv)
    if key in _TONE:
        return _TONE[key]
    r, g, b = (c / 255.0 for c in rgb[:3])
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    if lv < 0:
        a = -lv
        if s < 0.07:
            h = 0.64
            s = _clamp(s + 0.045 * a)
        else:
            h = _hue_toward(h, 0.70, min(0.5, 0.07 * a))
            s = _clamp(s * (1 + 0.09 * a) + 0.015 * a)
        v = _clamp(v * (1 - 0.12 * a) - 0.01 * a)
    elif lv > 0:
        a = lv
        if s >= 0.07:
            h = _hue_toward(h, 0.13, min(0.4, 0.06 * a))
        s = _clamp(s * (1 - 0.09 * a))
        v = _clamp(v + (1 - v) * 0.17 * a + 0.03 * a)
    r, g, b = colorsys.hsv_to_rgb(h, s, v)
    out = (int(round(r * 255)), int(round(g * 255)), int(round(b * 255)), 255)
    _TONE[key] = out
    return out


def mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3)) + (255,)


def noise(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def q(lv):
    return round(lv * 2) / 2.0


WHITE = (236, 238, 244)
SCLERA = (240, 240, 246)
BLACK = (22, 22, 28)
GOLD = (226, 186, 82)
SILVER = (196, 202, 214)

# ------------------------------------------------------------------------------------------------ geometria

# parte: (origem base, origem camada externa, largura, altura, profundidade)
PARTS = {
    "head": ((0, 0), (32, 0), 8, 8, 8),
    "body": ((16, 16), (16, 32), 8, 12, 4),
    "rarm": ((40, 16), (40, 32), 4, 12, 4),
    "larm": ((32, 48), (48, 48), 4, 12, 4),
    "rleg": ((0, 16), (0, 32), 4, 12, 4),
    "lleg": ((16, 48), (0, 48), 4, 12, 4),
}
FACE_LIGHT = {"front": 0.0, "right": -0.6, "left": -1.1, "back": -1.7, "top": 0.6, "bottom": -2.2}
PART_ID = {"head": 1, "body": 2, "rarm": 3, "larm": 4, "rleg": 5, "lleg": 6}
FACE_ID = {"front": 1, "right": 2, "left": 3, "back": 4, "top": 5, "bottom": 6}
MAT_JITTER = {"skin": 0.12, "cloth": 0.3, "hair": 0.5, "fur": 0.55, "flat": 0.0, "leather": 0.25}


class Skin:
    def __init__(self, slim=False, seed=1):
        self.p = [[(0, 0, 0, 0) for _ in range(64)] for _ in range(64)]
        self.slim = slim
        self.seed = seed
        self.skin_mask = set()

    # --- geometria
    def geom(self, part, layer):
        (bx, by), (ox, oy), w, h, d = PARTS[part]
        if self.slim and part in ("rarm", "larm"):
            w = 3
        x0, y0 = (bx, by) if layer == 0 else (ox, oy)
        return x0, y0, w, h, d

    def faces(self, part, layer):
        x0, y0, w, h, d = self.geom(part, layer)
        return {
            "top": (x0 + d, y0, w, d), "bottom": (x0 + d + w, y0, w, d),
            "right": (x0, y0 + d, d, h), "front": (x0 + d, y0 + d, w, h),
            "left": (x0 + d + w, y0 + d, d, h), "back": (x0 + d + w + d, y0 + d, w, h),
        }

    def width(self, part, face):
        return self.faces(part, 0)[face][2]

    def height(self, part, face):
        return self.faces(part, 0)[face][3]

    def ring_len(self, part):
        _, _, w, _, d = self.geom(part, 0)
        return 2 * (w + d)

    def face_at(self, part, u):
        _, _, w, _, d = self.geom(part, 0)
        if u < d:
            return "right", u
        if u < d + w:
            return "front", u - d
        if u < 2 * d + w:
            return "left", u - d - w
        return "back", u - 2 * d - w

    # --- escrita
    def put(self, x, y, c):
        if c is None:
            return
        if len(c) == 3:
            c = c + (255,)
        self.p[y][x] = c

    def xy(self, part, layer, face, fx, fy):
        x, y, w, h = self.faces(part, layer)[face]
        if fx < 0:
            fx += w
        if fy < 0:
            fy += h
        return x + fx, y + fy

    def dot(self, part, layer, face, fx, fy, c):
        x, y = self.xy(part, layer, face, fx, fy)
        self.put(x, y, c)
        self.skin_mask.discard((x, y))

    def get(self, part, layer, face, fx, fy):
        x, y = self.xy(part, layer, face, fx, fy)
        return self.p[y][x]

    def level(self, part, face, fx, fy, w, h, mat, extra=0.0):
        lv = FACE_LIGHT[face] + extra
        if face not in ("top", "bottom") and part != "head":
            lv += 0.6 - 1.2 * (fy / max(1, h - 1))
        if face in ("front", "back") and w >= 3:
            # sombreamento cilíndrico: meio mais claro, bordas mais escuras
            c = abs(fx - (w - 1) / 2.0) / ((w - 1) / 2.0)
            lv += 0.3 - 0.75 * c
        elif face in ("right", "left") and w >= 3:
            t = fx / (w - 1.0)
            if face == "left":
                t = 1.0 - t
            lv += (t - 0.5) * 0.7
        j = MAT_JITTER[mat]
        if mat == "hair":
            j = 0.0
        lv += (noise(fx * 3 + PART_ID[part] * 11, fy + FACE_ID[face] * 13, self.seed) - 0.5) * j
        return lv

    def shade(self, part, layer, face, fx, fy, base, mat="cloth", extra=0.0):
        x, y, w, h = self.faces(part, layer)[face]
        lv = self.level(part, face, fx, fy, w, h, mat, extra)
        if layer == 1:
            lv += 0.25
        self.put(x + fx, y + fy, tone(base, q(lv)))
        if mat == "skin" and layer == 0:
            self.skin_mask.add((x + fx, y + fy))
        else:
            self.skin_mask.discard((x + fx, y + fy))

    def fill_face(self, part, layer, face, base, mat="cloth", rows=None, cols=None, extra=0.0):
        _, _, w, h = self.faces(part, layer)[face]
        r0, r1 = rows if rows else (0, h - 1)
        c0, c1 = cols if cols else (0, w - 1)
        for fy in range(max(0, r0), min(h - 1, r1) + 1):
            for fx in range(max(0, c0), min(w - 1, c1) + 1):
                self.shade(part, layer, face, fx, fy, base, mat, extra)

    def ring(self, part, layer, base, mat="cloth", rows=None, extra=0.0, top=None, bottom=None):
        """Pinta as 4 faces laterais nas linhas dadas; top/bottom=True pinta também tampa/fundo."""
        for face in ("right", "front", "left", "back"):
            self.fill_face(part, layer, face, base, mat, rows, None, extra)
        h = self.height(part, "front")
        r0, r1 = rows if rows else (0, h - 1)
        if top if top is not None else r0 == 0:
            self.fill_face(part, layer, "top", base, mat, None, None, extra)
        if bottom if bottom is not None else r1 >= h - 1:
            self.fill_face(part, layer, "bottom", base, mat, None, None, extra)

    def ring_line(self, part, layer, r, c):
        for face in ("right", "front", "left", "back"):
            for fx in range(self.width(part, face)):
                self.dot(part, layer, face, fx, r, c)

    def save(self, key):
        write_png(os.path.join(OUT_DIR, key + ".png"), self.p)


# ------------------------------------------------------------------------------------------------ cabeça e rosto

def head_skin(s, skin):
    s.ring("head", 0, skin, "skin", top=True, bottom=True)
    # orelhas nas laterais
    for face in ("right", "left"):
        fx = 3 if face == "right" else 4
        for fy in (4, 5, 6):
            s.shade("head", 0, face, fx, fy, skin, "skin", -0.6)
        s.shade("head", 0, face, fx + (1 if face == "right" else -1), 5, skin, "skin", -1.2)
    # queixo e pescoço
    for fx in range(8):
        s.shade("head", 0, "front", fx, 7, skin, "skin", -0.45)


def face(s, skin, iris, brow, style="normal", lash=None, blush=False, mouth="neutral", bags=False, fem=False):
    F = lambda fx, fy, c: s.dot("head", 0, "front", fx, fy, c)
    lash = lash or tone(brow, -1.5)
    # sobrancelhas (linha 3)
    if style != "none":
        for fx in ((1, 2, 5, 6) if not fem and style != "narrow" else (2, 5)):
            F(fx, 3, tone(brow, -0.5))
        if fem:
            F(1, 3, tone(skin, -0.7))
            F(6, 3, tone(skin, -0.7))
    if style in ("normal", "sharp"):
        # olho direito do personagem = esquerda da imagem (x 1..2); esquerdo = x 5..6
        for outer, inner in ((1, 2), (6, 5)):
            F(outer, 4, lash)
            F(inner, 4, tone(iris, -1.5))
            F(outer, 5, tone(SCLERA, -0.3) if style == "sharp" else SCLERA)
            F(inner, 5, tone(iris, 0.5))
        if fem:
            F(0, 4, tone(lash, 0.5))
            F(7, 4, tone(lash, 0.5))
        if style == "sharp":
            F(1, 5, tone(skin, -0.6))
            F(6, 5, tone(skin, -0.6))
    elif style == "narrow":
        for fx in (1, 2, 5, 6):
            F(fx, 5, lash if fx in (2, 5) else tone(lash, 0.8))
            F(fx, 4, tone(skin, -0.35))
    # nariz
    F(4, 5, tone(skin, -0.6))
    if bags:
        for fx in (1, 2, 5, 6):
            F(fx, 6, mix(tone(skin, -0.8), (120, 90, 140), 0.25))
    if blush:
        F(1, 6, mix(tone(skin, 0), (236, 120, 130), 0.35))
        F(6, 6, mix(tone(skin, 0), (236, 120, 130), 0.35))
    if mouth == "neutral":
        lip = mix(tone(skin, -1.4), (170, 70, 80), 0.3 if fem else 0.12)
        F(3, 6, lip)
        F(4, 6, lip)
    elif mouth == "smile":
        lip = mix(tone(skin, -1.6), (160, 60, 70), 0.2)
        F(2, 6, tone(skin, -0.8))
        F(3, 6, lip)
        F(4, 6, lip)
        F(5, 6, tone(skin, -0.8))
    elif mouth == "frown":
        lip = tone(skin, -1.5)
        F(3, 6, lip)
        F(4, 6, lip)
        F(2, 7, tone(skin, -0.9))
        F(5, 7, tone(skin, -0.9))


def hair(s, col, bangs, side, back=8, ov_bangs=None, ov_side=None, ov_back=None, ov_top=True,
         shine=1, under_col=None):
    """bangs[fx]: linhas cobertas na frente; side[i] (i=0 junto à frente): linhas nas laterais; back: linhas atrás.
    ov_*: o mesmo na camada externa (volume). Mechas por coluna, faixa de brilho e pontas mais escuras."""
    seed = s.seed

    def strand(u):
        return (noise(u, 7, seed) - 0.5) * 1.1

    def paint(layer, face, fx, fy, n_rows, u):
        extra = strand(u)
        if face != "back" and fy == shine:
            extra += 1.0
        elif face != "back" and fy == shine + 1 and noise(u, 11, seed) > 0.55:
            extra += 0.7
        if fy == n_rows - 1 and n_rows > 1:
            extra -= 0.25 + 0.35 * noise(u, 13, seed)  # pontas levemente mais escuras, sem formar faixa
        base = under_col if (under_col and layer == 0 and face in ("right", "left") and fy >= 3) else col
        s.shade("head", layer, face, fx, fy, base, "hair", extra + (0.3 if layer else 0.0))

    # base: tampa inteira
    for layer in ((0, 1) if ov_top else (0,)):
        for fx in range(8):
            for fy in range(8):
                s.shade("head", layer, "top", fx, fy, col, "hair", strand(fx) + (0.3 if layer else 0) + 0.2 * (fy / 7.0))
    for layer, b, sd, bk in ((0, bangs, side, back), (1, ov_bangs, ov_side, ov_back)):
        if b:
            for fx in range(8):
                for fy in range(b[fx]):
                    paint(layer, "front", fx, fy, b[fx], 8 + fx)
        if sd:
            for i in range(8):
                for fy in range(sd[i]):
                    paint(layer, "right", 7 - i, fy, sd[i], 7 - i)
                    paint(layer, "left", i, fy, sd[i], 16 + i)
        if bk:
            cols = bk if isinstance(bk, list) else [bk] * 8
            for fx in range(8):
                for fy in range(cols[fx]):
                    paint(layer, "back", fx, fy, cols[fx], 24 + fx)
    # sombra do cabelo na testa
    for fx in range(8):
        n = bangs[fx] if bangs else 0
        if n < 8:
            x, y = s.xy("head", 0, "front", fx, n)
            if (x, y) in s.skin_mask:
                s.put(x, y, tone(s.p[y][x], -0.9))


def hair_down_back(s, col, rows, cols=(0, 7), layer=1):
    """Cabelo longo caindo nas costas (camada externa do tronco)."""
    for fx in range(cols[0], cols[1] + 1):
        for fy in range(rows):
            extra = (noise(fx, 3, s.seed) - 0.5) * 1.1 + (-0.8 if fy == rows - 1 else 0)
            s.shade("body", layer, "back", fx, fy, col, "hair", extra)
        if layer == 1:
            s.shade("body", 1, "top", fx, 3, col, "hair", 0.2)


# ------------------------------------------------------------------------------------------------ roupas

def arms(s, sleeve, skin, cuff=None, sleeve_rows=9, glove=None, mat="cloth"):
    for part in ("rarm", "larm"):
        s.ring(part, 0, sleeve, mat, rows=(0, sleeve_rows), top=True, bottom=False)
        s.ring(part, 0, glove or skin, "skin" if not glove else "leather", rows=(sleeve_rows + 1, 11), top=False, bottom=True)
        # dedos / nós dos dedos
        hand = glove or skin
        for face in ("front", "back"):
            w = s.width(part, face)
            for fx in range(0, w, 2):
                s.shade(part, 0, face, fx, 11, hand, "skin", -0.7)
        if cuff:
            for face in ("right", "front", "left", "back"):
                for fx in range(s.width(part, face)):
                    s.shade(part, 1, face, fx, sleeve_rows, cuff, "cloth", 0.2)
                    s.shade(part, 0, face, fx, sleeve_rows, cuff, "cloth", -0.2)
        # dobra do cotovelo
        if sleeve_rows >= 7:
            for fx in range(s.width(part, "front")):
                if fx % 2 == 0:
                    s.shade(part, 0, "front", fx, 5, sleeve, mat, 0.7)
                    s.shade(part, 0, "front", fx, 6, sleeve, mat, -0.8)
        # lado interno (junto ao tronco) mais escuro
        inner = "left" if part == "rarm" else "right"
        for fy in range(0, sleeve_rows + 1):
            for fx in range(4):
                x, y = s.xy(part, 0, inner, fx, fy)
                s.put(x, y, tone(s.p[y][x], -0.5))


def legs(s, pants, shoe, shoe_rows=2, sole=None, laces=None, pants_ov_cuff=True):
    top = 11 - shoe_rows
    for part in ("rleg", "lleg"):
        s.ring(part, 0, pants, "cloth", rows=(0, top), top=True, bottom=False)
        s.ring(part, 0, shoe, "leather", rows=(top + 1, 11), top=False, bottom=True)
        # biqueira com brilho e sola
        for fx in range(4):
            s.shade(part, 0, "front", fx, top + 1, shoe, "leather", 0.9 if fx in (1, 2) else 0.4)
            s.dot(part, 0, "front", fx, 11, tone(sole or shoe, -1.6))
            for face in ("right", "left", "back"):
                s.dot(part, 0, face, fx, 11, tone(sole or shoe, -1.8))
        if laces:
            s.dot(part, 0, "front", 1, top + 1, laces)
            s.dot(part, 0, "front", 2, top + 1, tone(laces, -0.6))
        # joelho
        if top >= 7:
            for fx in (1, 2):
                s.shade(part, 0, "front", fx, 5, pants, "cloth", 0.7)
            s.shade(part, 0, "front", 0, 6, pants, "cloth", -0.7)
            s.shade(part, 0, "front", 3, 6, pants, "cloth", -0.7)
        # vinco da calça
        for fy in range(1, top):
            s.shade(part, 0, "front", 1 if part == "rleg" else 2, fy, pants, "cloth", -0.6)
        # lado interno escuro
        inner = "left" if part == "rleg" else "right"
        for fy in range(0, 12):
            for fx in range(4):
                x, y = s.xy(part, 0, inner, fx, fy)
                s.put(x, y, tone(s.p[y][x], -0.6))
        if pants_ov_cuff:
            for face in ("right", "front", "left", "back"):
                for fx in range(4):
                    s.shade(part, 1, face, fx, top, pants, "cloth", 0.3)


def jacket(s, col, buttons=GOLD, collar=True, collar_rows=1, open_front=False, inner=None, inner_mat="cloth",
           hem=True, pockets=False, placket=True, button_rows=(3, 6, 9), skin=None):
    s.ring("body", 0, col, "cloth", top=True, bottom=True)
    # sombra do pescoço/cabeça
    for fx in range(8):
        s.shade("body", 0, "front", fx, 0, col, "cloth", -0.9 if 2 <= fx <= 5 else -0.4)
    if open_front and inner:
        for fy in range(0, 12):
            for fx in (2, 3, 4, 5) if fy < 7 else (3, 4):
                s.shade("body", 0, "front", fx, fy, inner, inner_mat, 0.1)
        for fy in range(0, 12):
            s.shade("body", 0, "front", 1 if fy < 7 else 2, fy, col, "cloth", 0.5)
            s.shade("body", 0, "front", 6 if fy < 7 else 5, fy, col, "cloth", 0.2)
    elif placket:
        for fy in range(1, 12):
            s.shade("body", 0, "front", 3, fy, col, "cloth", -0.8)
        for fy in button_rows:
            s.dot("body", 0, "front", 4, fy, tone(buttons, 0.6))
            s.dot("body", 0, "front", 4, fy + 1, tone(buttons, -1.0))
    # costuras laterais e dobras
    for fy in range(2, 11):
        if noise(fy, 1, s.seed) > 0.55:
            s.shade("body", 0, "front", 1, fy, col, "cloth", -0.5)
        if noise(fy, 2, s.seed) > 0.6:
            s.shade("body", 0, "front", 6, fy, col, "cloth", -0.6)
    for fx, fy, e in ((1, 9, 0.6), (2, 10, -0.6), (6, 9, 0.5), (5, 10, -0.6)):
        if not (open_front and 2 <= fx <= 5):
            s.shade("body", 0, "front", fx, fy, col, "cloth", e)
    if pockets:
        for fx in (0, 1, 6, 7):
            s.shade("body", 0, "front", fx, 8, col, "cloth", -1.0)
    if collar:
        # gola alta: linha superior do tronco + anel na base da cabeça (camada externa)
        for face in ("right", "front", "left", "back"):
            for fx in range(s.width("head", face)):
                # na frente a gola fica aberta sob o queixo (só cobre a boca se for gola de 3 linhas, como a do Toge)
                if face == "front" and collar_rows < 3 and 1 <= fx <= 6:
                    continue
                for k in range(collar_rows):
                    s.shade("head", 1, face, fx, 7 - k, col, "cloth", 0.3 - 0.3 * k)
        for fx in range(8):
            s.shade("body", 1, "top", fx, 0, col, "cloth", 0.4)
            s.shade("body", 1, "top", fx, 3, col, "cloth", 0.4)
        for fy in range(4):
            s.shade("body", 1, "top", 0, fy, col, "cloth", 0.4)
            s.shade("body", 1, "top", 7, fy, col, "cloth", 0.4)
    if hem:
        for face in ("right", "front", "left", "back"):
            for fx in range(s.width("body", face)):
                s.shade("body", 1, face, fx, 11, col, "cloth", 0.1)
                s.shade("body", 1, face, fx, 10, col, "cloth", 0.4)
        if placket and not open_front:
            s.dot("body", 1, "front", 3, 10, tone(col, -0.9))
            s.dot("body", 1, "front", 3, 11, tone(col, -1.1))


def spiral_button(s, part, layer, face, fx, fy):
    """Botão em espiral da Escola Jujutsu de Tóquio (2 px)."""
    s.dot(part, layer, face, fx, fy, tone(GOLD, 0.8))
    s.dot(part, layer, face, fx, fy + 1, tone(GOLD, -0.8))


def skirt(s, col, tights, shoe, pleat_rows=5, shoe_rows=3):
    legs(s, tights, shoe, shoe_rows=shoe_rows, pants_ov_cuff=False)
    for part in ("rleg", "lleg"):
        s.ring(part, 0, col, "cloth", rows=(0, pleat_rows - 1), top=True, bottom=False)
        for face in ("right", "front", "left", "back"):
            for fx in range(4):
                for fy in range(pleat_rows):
                    extra = 0.5 if (fx % 2 == 0) else -0.4
                    s.shade(part, 1, face, fx, fy, col, "cloth", extra)
        # meia-calça um pouco mais clara no joelho
        s.shade(part, 0, "front", 1, pleat_rows + 1, tights, "cloth", 0.8)
        s.shade(part, 0, "front", 2, pleat_rows + 1, tights, "cloth", 0.5)


def tie(s, col, pattern=None, rows=(1, 8)):
    for fy in range(rows[0], rows[1] + 1):
        s.shade("body", 0, "front", 3, fy, col, "cloth", 0.2)
        s.shade("body", 0, "front", 4, fy, col, "cloth", -0.3)
        if pattern and fy % 2 == 0:
            s.dot("body", 0, "front", 3 + (fy // 2) % 2, fy, pattern)
    s.dot("body", 0, "front", 3, rows[0], tone(col, 0.8))
    s.dot("body", 0, "front", 4, rows[0], tone(col, 0.4))


def suit(s, jacket_col, shirt, tie_col, tie_pattern=None, lapel=True):
    s.ring("body", 0, jacket_col, "cloth", top=True, bottom=True)
    for fy in range(0, 9):
        span = (2, 5) if fy < 3 else (3, 4) if fy < 7 else (3, 4)
        for fx in range(span[0], span[1] + 1):
            s.shade("body", 0, "front", fx, fy, shirt, "cloth", 0.2)
    tie(s, tie_col, tie_pattern, (0, 7))
    if lapel:
        for fy in range(0, 7):
            s.shade("body", 0, "front", 1 if fy < 5 else 2, fy, jacket_col, "cloth", 0.7)
            s.shade("body", 0, "front", 6 if fy < 5 else 5, fy, jacket_col, "cloth", 0.4)
    for fy in (8, 10):
        s.dot("body", 0, "front", 4, fy, tone(jacket_col, -1.2))
    for fx in (0, 1, 6, 7):
        s.shade("body", 0, "front", fx, 8, jacket_col, "cloth", -0.9)
    for face in ("right", "front", "left", "back"):
        for fx in range(s.width("body", face)):
            s.shade("body", 1, face, fx, 11, jacket_col, "cloth", 0.2)
    # gola da camisa
    s.shade("body", 1, "front", 2, 0, shirt, "cloth", 0.6)
    s.shade("body", 1, "front", 5, 0, shirt, "cloth", 0.6)


def belt(s, col, buckle=SILVER, row=11):
    for face in ("right", "front", "left", "back"):
        for fx in range(s.width("body", face)):
            s.shade("body", 0, face, fx, row, col, "leather", 0.0)
    s.dot("body", 0, "front", 3, row, tone(buckle, 0.6))
    s.dot("body", 0, "front", 4, row, tone(buckle, -0.4))


def glasses(s, frame, lens, rows=(4, 5), bridge=True, shades=False):
    """Óculos na camada externa. Lentes claras: só aro superior, ponte e hastes, deixando os olhos à mostra.
    Óculos escuros (shades): aro e lentes cobrem os olhos."""
    F = lambda fx, fy, c: s.dot("head", 1, "front", fx, fy, c)
    if shades:
        for fx in (1, 2, 5, 6):
            F(fx, rows[0], tone(frame, 0.2))
            F(fx, rows[1], tone(lens, -0.3 if fx in (2, 5) else 0.0))
        F(1, rows[1], tone(lens, 1.2))
        F(5, rows[1], tone(lens, 1.0))
        if bridge:
            F(3, rows[0], tone(frame, -0.3))
            F(4, rows[0], tone(frame, -0.3))
    else:
        top = rows[0] - 1
        for fx in (1, 2, 5, 6):
            F(fx, top, tone(frame, 0.4 if fx in (1, 6) else 0.1))
    if shades:
        F(0, rows[0], tone(frame, -0.6))
        F(7, rows[0], tone(frame, -0.6))
    # hastes nas laterais: finas e curtas nas lentes claras (na linha do aro), escuras nos óculos escuros
    trow, n = (rows[0], 4) if shades else (rows[0] - 1, 2)
    for face in ("right", "left"):
        for i in range(0, n):
            fx = 7 - i if face == "right" else i
            s.dot("head", 1, face, fx, trow, tone(frame, (-0.4 if shades else 0.3) - 0.2 * i))


# ------------------------------------------------------------------------------------------------ personagens

SKIN_FAIR = (240, 212, 190)
SKIN_LIGHT = (236, 204, 178)
SKIN_TAN = (214, 170, 132)
SKIN_PALE = (242, 220, 204)
TOKYO = (34, 38, 58)
KYOTO = (40, 32, 38)

SLIM = {"rct_master", "domain_master", "nobara", "maki", "nezumi", "mai", "miwa"}


def tokyo_uniform(s, skin, col=TOKYO, shoe=(30, 26, 30), collar_rows=1, pants=None):
    jacket(s, col, collar_rows=collar_rows)
    for fy in (3, 6, 9):
        spiral_button(s, "body", 0, "front", 4, fy)
    arms(s, col, skin, cuff=tone(col, 0.6))
    legs(s, pants or tone(col, -0.4), shoe, laces=tone(shoe, 1.5))


def gojo(s):
    sk = SKIN_FAIR
    head_skin(s, sk)
    face(s, sk, (90, 190, 255), (230, 234, 242), style="none")
    # venda preta ao redor da cabeça
    band = (24, 24, 32)
    for layer in (0, 1):
        for face_name in ("right", "front", "left", "back"):
            for fx in range(8):
                for fy in (3, 4, 5):
                    s.shade("head", layer, face_name, fx, fy, band, "cloth", (0.6 if fy == 3 else -0.3 if fy == 5 else 0.1))
    s.dot("head", 1, "front", 4, 4, tone(band, 1.0))
    white = (232, 236, 246)
    hair(s, white, bangs=[3, 3, 3, 3, 3, 3, 3, 3], side=[3, 3, 3, 4, 4, 5, 5, 6], back=7,
         ov_bangs=[4, 2, 5, 3, 2, 5, 2, 4], ov_side=[4, 3, 5, 3, 4, 3, 4, 3], ov_back=[4, 3, 5, 4, 3, 5, 3, 4], shine=0)
    jacket(s, (26, 28, 42), collar_rows=1, buttons=(60, 62, 80))
    # zíper central
    for fy in range(1, 11):
        s.dot("body", 0, "front", 4, fy, tone((70, 72, 92), 0.4 if fy % 2 else -0.2))
    arms(s, (26, 28, 42), sk, cuff=(40, 42, 60))
    legs(s, (22, 24, 34), (18, 18, 22), laces=(70, 70, 80))


def yaga(s):
    sk = SKIN_TAN
    head_skin(s, sk)
    face(s, sk, (60, 50, 40), (40, 32, 30), mouth="frown")
    hair(s, (44, 36, 34), bangs=[1, 1, 1, 1, 1, 1, 1, 1], side=[2, 3, 4, 5, 5, 5, 4, 3], back=5, shine=0)
    # cavanhaque e bigode
    for fx in (2, 3, 4, 5):
        s.dot("head", 0, "front", fx, 6, tone((44, 36, 34), -0.2 if fx in (2, 5) else 0.2))
    for fx in (3, 4):
        s.dot("head", 0, "front", fx, 7, tone((44, 36, 34), -0.4))
    s.dot("head", 0, "front", 3, 6, tone(sk, -1.6))
    glasses(s, (16, 16, 20), (20, 20, 28), shades=True)
    jacket(s, (40, 36, 44), collar=False, placket=False)
    # camisa clara por dentro e lapelas
    for fy in range(0, 5):
        for fx in (3, 4):
            s.shade("body", 0, "front", fx, fy, (200, 196, 186), "cloth")
    for fy in range(0, 6):
        s.shade("body", 0, "front", 2, fy, (40, 36, 44), "cloth", 0.8)
        s.shade("body", 0, "front", 5, fy, (40, 36, 44), "cloth", 0.5)
    for fy in (6, 9):
        s.dot("body", 0, "front", 4, fy, tone((40, 36, 44), -1.3))
    arms(s, (40, 36, 44), sk, cuff=(56, 50, 62))
    legs(s, (30, 28, 34), (26, 20, 18), laces=(80, 60, 50))


def kusakabe(s):
    sk = SKIN_LIGHT
    head_skin(s, sk)
    face(s, sk, (70, 60, 52), (52, 40, 32), style="sharp")
    hair(s, (64, 48, 38), bangs=[2, 3, 2, 3, 2, 3, 2, 2], side=[3, 3, 4, 4, 5, 5, 5, 5], back=6,
         ov_bangs=[1, 2, 0, 2, 1, 0, 2, 1], ov_top=True, shine=1)
    # barba por fazer
    for fx in (1, 2, 5, 6):
        s.dot("head", 0, "front", fx, 7, mix(tone(sk, -0.6), (70, 60, 56), 0.35))
    tokyo_uniform(s, sk, col=(30, 32, 44))
    # bainha de katana nas costas (camada externa)
    for fy in range(1, 12):
        s.dot("body", 1, "back", 6 - fy // 3, fy, tone((60, 30, 30), 0.3 if fy % 3 == 0 else -0.3))


def shoko(s):
    sk = SKIN_PALE
    head_skin(s, sk)
    face(s, sk, (92, 70, 58), (70, 50, 40), bags=True, fem=True)
    s.dot("head", 0, "front", 6, 6, (70, 50, 46))  # pinta sob o olho
    hc = (82, 56, 44)
    hair(s, hc, bangs=[3, 2, 2, 1, 1, 2, 2, 3], side=[8, 8, 8, 8, 8, 8, 8, 8], back=8,
         ov_bangs=[3, 0, 0, 0, 0, 0, 0, 3], ov_side=[7, 7, 6, 6, 5, 5, 4, 4], ov_back=8, shine=1)
    hair_down_back(s, hc, 6)
    # jaleco branco aberto sobre roupa escura
    coat = (226, 230, 232)
    jacket(s, coat, collar=False, placket=False, open_front=True, inner=(36, 34, 40), pockets=True)
    arms(s, coat, sk, cuff=tone(coat, -0.6))
    legs(s, (36, 34, 40), (22, 20, 24))


def yuki(s):
    sk = SKIN_LIGHT
    head_skin(s, sk)
    face(s, sk, (110, 76, 140), (176, 140, 60), fem=True, mouth="smile")
    hc = (236, 198, 102)
    hair(s, hc, bangs=[3, 3, 2, 2, 2, 2, 3, 4], side=[8, 8, 8, 8, 8, 8, 8, 8], back=8,
         ov_bangs=[4, 2, 0, 1, 0, 0, 2, 4], ov_side=[8, 8, 7, 7, 6, 6, 6, 6], ov_back=8, shine=1)
    hair_down_back(s, hc, 6)
    # top escuro, jaqueta de couro marrom aberta, cinto
    jacket(s, (96, 62, 40), collar=False, placket=False, open_front=True, inner=(30, 28, 36))
    belt(s, (40, 30, 24), buckle=GOLD)
    arms(s, (96, 62, 40), sk, cuff=(120, 82, 54), mat="leather")
    legs(s, (40, 40, 54), (60, 40, 30), shoe_rows=4, laces=(140, 110, 70))


def megumi(s):
    sk = SKIN_FAIR
    head_skin(s, sk)
    face(s, sk, (48, 110, 120), (24, 28, 40), style="sharp")
    hc = (24, 28, 44)
    hair(s, hc, bangs=[3, 2, 3, 2, 2, 3, 2, 3], side=[4, 3, 4, 4, 5, 5, 6, 6], back=7,
         ov_bangs=[4, 1, 3, 1, 2, 3, 1, 4], ov_side=[4, 2, 4, 3, 3, 4, 2, 4], ov_back=[4, 2, 4, 3, 4, 2, 4, 3], shine=1)
    tokyo_uniform(s, sk)


def nobara(s):
    sk = SKIN_FAIR
    head_skin(s, sk)
    face(s, sk, (150, 96, 56), (150, 82, 46), fem=True, mouth="smile")
    hc = (196, 104, 58)
    hair(s, hc, bangs=[3, 2, 2, 3, 2, 2, 3, 4], side=[7, 7, 7, 7, 6, 6, 6, 6], back=7,
         ov_bangs=[4, 0, 0, 1, 0, 0, 1, 4], ov_side=[7, 6, 6, 6, 5, 5, 5, 5], ov_back=7, shine=1)
    jacket(s, TOKYO, collar_rows=1)
    for fy in (3, 6):
        spiral_button(s, "body", 0, "front", 4, fy)
    belt(s, (60, 40, 32), row=9)
    arms(s, TOKYO, sk, cuff=tone(TOKYO, 0.6))
    skirt(s, (30, 32, 50), (30, 26, 32), (96, 60, 40))


def yuji(s):
    sk = SKIN_LIGHT
    head_skin(s, sk)
    face(s, sk, (150, 98, 58), (120, 70, 70), mouth="smile")
    hc = (232, 150, 160)
    # undercut: laterais raspadas mais escuras
    hair(s, hc, bangs=[2, 3, 2, 2, 3, 2, 2, 2], side=[5, 5, 5, 5, 5, 5, 5, 5], back=6,
         ov_bangs=[2, 2, 3, 1, 2, 3, 1, 2], ov_side=[2, 2, 1, 2, 1, 2, 1, 2], ov_back=3, shine=1,
         under_col=(110, 70, 70))
    tokyo_uniform(s, sk)
    # capuz vermelho sobre os ombros (camada externa)
    hood = (196, 46, 54)
    for fx in range(8):
        for fy in range(0, 4):
            s.shade("body", 1, "back", fx, fy, hood, "cloth", 0.3 if fy == 0 else -0.2 * fy)
        s.shade("body", 1, "top", fx, 3, hood, "cloth", 0.4)
        s.shade("body", 1, "top", fx, 0, hood, "cloth", 0.2)
    for fy in range(0, 2):
        for fx in (2, 5):
            s.shade("body", 1, "front", fx, fy, hood, "cloth", 0.4)
    for face_name in ("right", "left"):
        for fx in range(4):
            s.shade("body", 1, face_name, fx, 0, hood, "cloth", 0.0)


def maki(s):
    sk = SKIN_LIGHT
    head_skin(s, sk)
    face(s, sk, (176, 140, 62), (30, 60, 46), style="sharp", fem=True)
    hc = (34, 72, 54)
    hair(s, hc, bangs=[3, 3, 2, 2, 2, 2, 3, 3], side=[5, 4, 4, 4, 4, 4, 4, 4], back=[5, 5, 5, 6, 6, 5, 5, 5],
         ov_bangs=[3, 1, 0, 0, 0, 0, 1, 3], ov_side=[5, 3, 3, 2, 2, 2, 2, 2], ov_back=[3, 3, 4, 6, 6, 4, 3, 3], shine=1)
    hair_down_back(s, hc, 5, cols=(3, 4))  # rabo de cavalo
    glasses(s, (70, 40, 40), (120, 140, 160))
    jacket(s, TOKYO, collar_rows=1)
    for fy in (3, 6, 9):
        spiral_button(s, "body", 0, "front", 4, fy)
    arms(s, TOKYO, sk, cuff=tone(TOKYO, 0.6))
    legs(s, (28, 30, 46), (24, 22, 26), shoe_rows=3, laces=(90, 90, 100))
    # estojo de armas cruzado nas costas
    for fy in range(0, 12):
        s.dot("body", 1, "back", min(7, 1 + fy // 2), fy, tone((70, 46, 34), 0.2 if fy % 2 else -0.3))


def toge(s):
    sk = SKIN_FAIR
    head_skin(s, sk)
    face(s, sk, (130, 96, 176), (196, 190, 178), mouth="none")
    hc = (214, 208, 196)
    hair(s, hc, bangs=[3, 2, 3, 3, 2, 3, 2, 3], side=[4, 4, 4, 4, 5, 5, 5, 5], back=6,
         ov_bangs=[3, 1, 3, 2, 1, 3, 1, 3], ov_side=[3, 2, 3, 2, 3, 2, 2, 3], ov_back=4, shine=1)
    tokyo_uniform(s, sk, collar_rows=3)
    # Gola alta do uniforme subindo até o nariz (camada externa da cabeça), como no anime: cobre a boca e o selo
    # de serpente e presas do clã Inumaki; o selo aparece só de leve na lateral da bochecha, por cima da gola.
    for face_name in ("right", "front", "left", "back"):
        for fx in range(8):
            for fy in (5, 6, 7):
                s.shade("head", 1, face_name, fx, fy, TOKYO, "cloth", 0.5 if fy == 5 else (-0.1 if fy == 6 else -0.5))
    for fy in (5, 6, 7):
        s.dot("head", 1, "front", 4, fy, tone(SILVER, 0.2 if fy % 2 else -0.4))
    seal = (120, 70, 150)
    for fx, fy in ((1, 4), (6, 4)):
        s.dot("head", 0, "front", fx, fy, mix(tone(sk, -0.4), seal, 0.5))


def panda(s):
    W = (236, 236, 240)
    B = (30, 30, 36)
    head_skin(s, W)
    for face_name in ("right", "left"):
        for fy in (4, 5, 6):
            for fx in range(8):
                s.shade("head", 0, face_name, fx, fy, W, "fur", -0.3)
    # manchas dos olhos, olhos e focinho
    F = lambda fx, fy, c: s.dot("head", 0, "front", fx, fy, c)
    for fx, fy in ((1, 3), (2, 3), (0, 4), (1, 4), (2, 4), (0, 5), (1, 5), (2, 5), (1, 6),
                   (5, 3), (6, 3), (5, 4), (6, 4), (7, 4), (5, 5), (6, 5), (7, 5), (6, 6)):
        F(fx, fy, tone(B, 0.4 if fy == 3 else 0.0))
    F(2, 4, (246, 246, 250))
    F(5, 4, (246, 246, 250))
    F(1, 4, (10, 10, 12))
    F(6, 4, (10, 10, 12))
    for fx in (2, 3, 4, 5):
        F(fx, 6, tone(W, -0.5))
    F(3, 5, tone(B, 0.3))
    F(4, 5, tone(B, 0.3))
    F(3, 6, tone(B, -0.2))
    F(4, 6, tone(B, -0.2))
    # orelhas (camada externa, cantos do topo)
    for fx, fy in ((0, 0), (1, 0), (0, 1), (6, 0), (7, 0), (7, 1)):
        s.dot("head", 1, "front", fx, fy, tone(B, 0.3))
    for fx, fy in ((0, 6), (1, 6), (0, 7), (1, 7), (6, 6), (7, 6), (6, 7), (7, 7)):
        s.dot("head", 1, "top", fx, fy, tone(B, 0.2))
    # corpo: ombros pretos, barriga branca
    s.ring("body", 0, W, "fur", top=True, bottom=True)
    for face_name in ("right", "front", "left", "back"):
        for fx in range(s.width("body", face_name)):
            for fy in range(0, 4):
                s.shade("body", 0, face_name, fx, fy, B, "fur")
    for fy in range(6, 11):
        for fx in (2, 3, 4, 5):
            s.shade("body", 0, "front", fx, fy, W, "fur", 0.4)
    for part in ("rarm", "larm", "rleg", "lleg"):
        s.ring(part, 0, B, "fur", top=True, bottom=True)
        for face_name in ("right", "front", "left", "back"):
            for fx in range(s.width(part, face_name)):
                s.shade(part, 1, face_name, fx, 11, B, "fur", 0.6)
    # braçadeira e garras
    for part in ("rarm", "larm"):
        for face_name in ("right", "front", "left", "back"):
            for fx in range(s.width(part, face_name)):
                s.shade(part, 0, face_name, fx, 4, (150, 40, 50), "cloth", 0.2)
                s.shade(part, 0, face_name, fx, 5, (150, 40, 50), "cloth", -0.4)
        s.dot(part, 0, "front", 1, 4, tone(GOLD, 0.4))
        for fx in range(0, 4, 2):
            s.dot(part, 0, "front", fx, 11, (200, 200, 206))


def nanami(s):
    sk = SKIN_LIGHT
    head_skin(s, sk)
    face(s, sk, (70, 120, 90), (176, 150, 80), style="sharp", mouth="frown")
    hc = (226, 196, 112)
    # repartido de lado e penteado
    hair(s, hc, bangs=[2, 2, 2, 2, 3, 3, 3, 2], side=[3, 3, 3, 4, 4, 4, 4, 4], back=5,
         ov_bangs=[1, 1, 1, 1, 2, 3, 2, 1], ov_side=[2, 2, 2, 2, 2, 2, 2, 2], ov_back=2, shine=0)
    s.dot("head", 1, "front", 3, 0, tone(hc, -1.0))
    # óculos de lente esverdeada
    glasses(s, (40, 40, 34), (120, 170, 120), shades=True)
    suit(s, (204, 186, 150), (70, 110, 170), (226, 190, 70), tie_pattern=(60, 40, 20))
    belt(s, (60, 44, 34), row=11)
    arms(s, (204, 186, 150), sk, cuff=(70, 110, 170))
    legs(s, (196, 178, 142), (90, 60, 40), laces=(140, 100, 70))


def ijichi(s):
    sk = SKIN_PALE
    head_skin(s, sk)
    face(s, sk, (60, 50, 46), (24, 24, 30), bags=True, mouth="frown")
    hc = (26, 26, 32)
    hair(s, hc, bangs=[2, 2, 3, 2, 2, 2, 2, 2], side=[3, 3, 3, 4, 4, 4, 4, 4], back=5,
         ov_bangs=[1, 2, 2, 1, 1, 1, 2, 1], ov_side=[1, 1, 2, 2, 2, 2, 2, 2], ov_back=2, shine=1)
    glasses(s, (60, 60, 66), (180, 200, 220))
    suit(s, (30, 30, 36), (224, 226, 232), (46, 46, 60))
    arms(s, (30, 30, 36), sk, cuff=(224, 226, 232))
    legs(s, (26, 26, 32), (16, 16, 20), laces=(60, 60, 70))


def junpei(s):
    sk = SKIN_PALE
    head_skin(s, sk)
    face(s, sk, (80, 64, 60), (60, 46, 42), bags=True, mouth="frown")
    hc = (60, 46, 44)
    # franja longa cobrindo o olho direito
    hair(s, hc, bangs=[6, 6, 5, 3, 2, 2, 2, 3], side=[5, 5, 5, 5, 5, 5, 5, 5], back=7,
         ov_bangs=[6, 5, 4, 2, 1, 0, 1, 2], ov_side=[4, 4, 4, 4, 4, 4, 4, 4], ov_back=5, shine=1)
    # uniforme escolar comum (gakuran cinza-azulado)
    gak = (60, 68, 88)
    jacket(s, gak, collar_rows=1, buttons=SILVER)
    for fy in (3, 6, 9):
        s.dot("body", 0, "front", 4, fy, tone(SILVER, 0.6))
    arms(s, gak, sk, cuff=tone(gak, 0.5))
    legs(s, (44, 48, 62), (26, 24, 30), laces=(80, 80, 90))


def kurogane(s):
    sk = (206, 168, 140)
    head_skin(s, sk)
    face(s, sk, (196, 50, 50), (70, 70, 78), style="sharp", mouth="frown")
    # cicatriz atravessando o olho esquerdo
    for fx, fy in ((6, 2), (5, 3), (6, 4), (5, 5), (6, 6)):
        s.dot("head", 0, "front", fx, fy, mix(tone(sk, -1.0), (150, 70, 80), 0.4))
    hc = (98, 98, 108)
    hair(s, hc, bangs=[1, 1, 1, 1, 1, 1, 1, 1], side=[2, 2, 2, 2, 2, 2, 2, 2], back=3, shine=0)
    # sobretudo negro com faixa roxa, gola alta
    coat = (24, 22, 30)
    jacket(s, coat, collar_rows=2, buttons=(140, 70, 190))
    for fx in range(8):
        s.shade("body", 0, "front", fx, 8, (128, 52, 176), "cloth", 0.2)
        s.shade("body", 0, "back", fx, 8, (128, 52, 176), "cloth", -0.2)
    for face_name in ("right", "left"):
        for fx in range(4):
            s.shade("body", 0, face_name, fx, 8, (128, 52, 176), "cloth", 0.0)
    arms(s, coat, sk, cuff=(128, 52, 176), glove=(36, 32, 40))
    legs(s, (34, 30, 40), (20, 18, 22), shoe_rows=4, laces=(128, 52, 176))
    # barra longa do sobretudo sobre as pernas (camada externa)
    for part in ("rleg", "lleg"):
        for face_name in ("right", "front", "left", "back"):
            for fx in range(4):
                for fy in range(0, 5):
                    if face_name == "front" and ((part == "rleg" and fx == 3) or (part == "lleg" and fx == 0)):
                        continue
                    s.shade(part, 1, face_name, fx, fy, coat, "cloth", 0.2 - 0.2 * fy)


def nezumi(s):
    sk = SKIN_PALE
    head_skin(s, sk)
    face(s, sk, (226, 194, 60), (90, 50, 120), style="sharp", fem=True, mouth="smile")
    hc = (110, 66, 140)
    hair(s, hc, bangs=[4, 3, 2, 3, 2, 2, 3, 5], side=[7, 7, 6, 6, 5, 5, 5, 5], back=6,
         ov_bangs=[5, 2, 0, 2, 0, 1, 2, 6], ov_side=[7, 6, 5, 5, 4, 4, 4, 4], ov_back=6, shine=1)
    # jaqueta roxa com capuz baixado e cordões
    jk = (84, 44, 118)
    jacket(s, jk, collar=False, placket=False, open_front=True, inner=(30, 28, 36))
    for fy in (1, 2, 3):
        s.dot("body", 0, "front", 2, fy, (226, 194, 60))
        s.dot("body", 0, "front", 5, fy, (226, 194, 60))
    for fx in range(8):
        for fy in range(0, 3):
            s.shade("body", 1, "back", fx, fy, jk, "cloth", 0.3 - 0.3 * fy)
    arms(s, jk, sk, cuff=(60, 30, 86))
    legs(s, (30, 28, 38), (30, 26, 34), shoe_rows=4, laces=(226, 194, 60))


def todo(s):
    sk = SKIN_TAN
    head_skin(s, sk)
    face(s, sk, (60, 44, 34), (24, 22, 24), style="sharp", mouth="smile")
    # cicatriz na testa/sobrancelha esquerda
    for fx, fy in ((5, 1), (6, 2), (6, 3)):
        s.dot("head", 0, "front", fx, fy, mix(tone(sk, -1.1), (140, 70, 70), 0.4))
    hc = (24, 22, 26)
    # coque no alto, laterais curtas
    hair(s, hc, bangs=[1, 1, 1, 1, 1, 1, 1, 1], side=[2, 2, 2, 2, 2, 2, 2, 2], back=3,
         ov_bangs=[0, 0, 0, 1, 1, 0, 0, 0], ov_side=None, ov_back=[0, 0, 1, 2, 2, 1, 0, 0], shine=0)
    for fx in (2, 3, 4, 5):
        for fy in (2, 3, 4, 5):
            s.shade("head", 1, "top", fx, fy, hc, "hair", 0.6 if (fx + fy) % 3 == 0 else 0.0)
    s.dot("head", 1, "top", 3, 5, (200, 200, 210))
    s.dot("head", 1, "top", 4, 5, (200, 200, 210))
    # jaqueta escura de Kyoto aberta sobre regata branca, físico forte
    jacket(s, KYOTO, collar=False, placket=False, open_front=True, inner=(226, 224, 220))
    for fy in (4, 5):
        s.shade("body", 0, "front", 3, fy, (226, 224, 220), "cloth", -0.7)
    arms(s, KYOTO, sk, cuff=tone(KYOTO, 0.6))
    legs(s, (30, 26, 32), (22, 20, 24), laces=(80, 70, 70))


def mai(s):
    sk = SKIN_FAIR
    head_skin(s, sk)
    face(s, sk, (150, 120, 60), (28, 50, 40), style="sharp", fem=True)
    hc = (30, 56, 46)
    # curto, franja lateral longa sobre o olho esquerdo
    hair(s, hc, bangs=[2, 2, 2, 3, 3, 4, 5, 6], side=[6, 5, 5, 5, 4, 4, 4, 4], back=6,
         ov_bangs=[1, 1, 2, 2, 3, 4, 5, 6], ov_side=[6, 5, 4, 4, 3, 3, 3, 3], ov_back=5, shine=1)
    jacket(s, KYOTO, collar_rows=1, buttons=(186, 60, 80))
    for fy in (3, 6):
        s.dot("body", 0, "front", 4, fy, (186, 60, 80))
    arms(s, KYOTO, sk, cuff=(150, 46, 66))
    skirt(s, (36, 30, 36), (26, 22, 28), (30, 24, 26))
    # coldre do revólver na coxa direita (camada externa), com a coronha de madeira aparecendo
    holster = (58, 36, 26)
    for fy in range(5, 9):
        for fx in (0, 1):
            s.shade("rleg", 1, "right", fx, fy, holster, "leather", 0.3 - 0.15 * (fy - 5))
    s.dot("rleg", 1, "right", 1, 4, (122, 62, 30))
    s.dot("rleg", 1, "right", 0, 4, (92, 48, 26))


def kamo(s):
    sk = SKIN_LIGHT
    head_skin(s, sk)
    face(s, sk, (40, 30, 30), (26, 24, 30), style="narrow", mouth="neutral")
    hc = (26, 24, 30)
    hair(s, hc, bangs=[2, 2, 2, 1, 1, 2, 2, 2], side=[5, 5, 5, 5, 6, 6, 6, 6], back=8,
         ov_bangs=[2, 1, 0, 0, 0, 0, 1, 2], ov_side=[4, 4, 4, 4, 4, 4, 4, 4], ov_back=6, shine=1)
    hair_down_back(s, hc, 4, cols=(3, 4))
    # uniforme tradicional de Kyoto: robe escuro com faixa carmesim e gola alta
    robe = (44, 32, 44)
    jacket(s, robe, collar_rows=1, placket=False)
    for fy in range(0, 9):
        s.shade("body", 0, "front", 2 + min(fy, 2), fy, (220, 214, 206), "cloth", 0.0)
    for fx in range(8):
        s.shade("body", 0, "front", fx, 9, (160, 34, 44), "cloth", 0.2)
        s.shade("body", 0, "back", fx, 9, (160, 34, 44), "cloth", -0.2)
    for face_name in ("right", "left"):
        for fx in range(4):
            s.shade("body", 0, face_name, fx, 9, (160, 34, 44), "cloth", 0.0)
    arms(s, robe, sk, cuff=(160, 34, 44))
    legs(s, (36, 28, 36), (30, 24, 26), shoe_rows=2)
    # hakama larga (camada externa das pernas)
    for part in ("rleg", "lleg"):
        for face_name in ("right", "front", "left", "back"):
            for fx in range(4):
                for fy in range(0, 9):
                    s.shade(part, 1, face_name, fx, fy, (40, 30, 40), "cloth", (0.4 if fx % 2 == 0 else -0.3))


def miwa(s):
    sk = SKIN_FAIR
    head_skin(s, sk)
    face(s, sk, (60, 110, 180), (90, 140, 190), fem=True, blush=True)
    hc = (124, 182, 230)
    # franja reta e cabelo até os ombros
    hair(s, hc, bangs=[3, 3, 3, 3, 3, 3, 3, 3], side=[8, 8, 8, 8, 8, 8, 8, 8], back=8,
         ov_bangs=[3, 0, 0, 0, 0, 0, 0, 3], ov_side=[8, 8, 8, 7, 7, 7, 7, 7], ov_back=8, shine=1)
    hair_down_back(s, hc, 3)
    suit(s, (30, 38, 62), (232, 236, 244), (140, 176, 220))
    arms(s, (30, 38, 62), sk, cuff=(232, 236, 244))
    legs(s, (28, 34, 56), (20, 20, 26), shoe_rows=3, laces=(90, 100, 130))
    # bainha da katana na cintura (camada externa)
    for fy in range(6, 12):
        s.dot("body", 1, "left", min(3, fy - 6), fy, tone((40, 30, 30), 0.3 if fy % 2 else -0.2))


CHARACTERS = [
    ("mentor", gojo), ("principal", yaga), ("barrier_master", kusakabe), ("rct_master", shoko),
    ("domain_master", yuki), ("megumi", megumi), ("nobara", nobara), ("yuji", yuji), ("maki", maki),
    ("toge", toge), ("panda", panda), ("nanami", nanami), ("ijichi", ijichi), ("junpei", junpei),
    ("kurogane", kurogane), ("nezumi", nezumi), ("todo", todo), ("mai", mai), ("kamo", kamo), ("miwa", miwa),
]


# ------------------------------------------------------------------------------------------------ prévia

def _compose_view(sk, back=False):
    """Vista frontal (ou de costas) 2D 16x32 com a camada externa por cima."""
    out = [[(0, 0, 0, 0) for _ in range(16)] for _ in range(32)]

    def blit(part, face, dx, dy):
        for layer in (0, 1):
            x, y, w, h = sk.faces(part, layer)[face]
            for fy in range(h):
                for fx in range(w):
                    c = sk.p[y + fy][x + fx]
                    if c[3] > 0:
                        out[dy + fy][dx + fx] = c

    f = "back" if back else "front"
    aw = 3 if sk.slim else 4
    blit("head", f, 4, 0)
    blit("body", f, 4, 8)
    left_arm, right_arm = ("larm", "rarm") if back else ("rarm", "larm")
    blit(left_arm, f, 4 - aw, 8)
    blit(right_arm, f, 12, 8)
    left_leg, right_leg = ("lleg", "rleg") if back else ("rleg", "lleg")
    blit(left_leg, f, 4, 20)
    blit(right_leg, f, 8, 20)
    return out


def preview(skins, path, scale=6):
    cols = 5
    cell_w, cell_h = 36, 36
    rows = (len(skins) + cols - 1) // cols
    W, H = cols * cell_w * scale, rows * cell_h * scale
    img = [[(46, 48, 58, 255) for _ in range(W)] for _ in range(H)]
    for i, sk in enumerate(skins):
        cx, cy = (i % cols) * cell_w, (i // cols) * cell_h
        for v, view in enumerate((_compose_view(sk), _compose_view(sk, True))):
            ox = cx + 1 + v * 17
            for y in range(32):
                for x in range(16):
                    c = view[y][x]
                    if c[3] == 0:
                        continue
                    for yy in range(scale):
                        row = img[(cy + 2 + y) * scale + yy]
                        for xx in range(scale):
                            row[(ox + x) * scale + xx] = c
    write_png(path, img)


def faces_preview(skins, path, scale=14):
    cols = 5
    cell = 20
    rows = (len(skins) + cols - 1) // cols
    W, H = cols * cell * scale, rows * 10 * scale
    img = [[(46, 48, 58, 255) for _ in range(W)] for _ in range(H)]
    for i, sk in enumerate(skins):
        cx, cy = (i % cols) * cell, (i // cols) * 10
        for v, face_name in enumerate(("front", "right")):
            for layer in (0, 1):
                x, y, w, h = sk.faces("head", layer)[face_name]
                for fy in range(h):
                    for fx in range(w):
                        c = sk.p[y + fy][x + fx]
                        if c[3] == 0:
                            continue
                        for yy in range(scale):
                            row = img[(cy + 1 + fy) * scale + yy]
                            for xx in range(scale):
                                row[(cx + 1 + v * 9 + fx) * scale + xx] = c
    write_png(path, img)


def main():
    built = []
    for i, (key, fn) in enumerate(CHARACTERS):
        s = Skin(slim=key in SLIM, seed=101 + i * 17)
        fn(s)
        # garante base opaca (nenhum furo na camada interna)
        for part in PARTS:
            for face_name, (x, y, w, h) in s.faces(part, 0).items():
                for fy in range(h):
                    for fx in range(w):
                        if s.p[y + fy][x + fx][3] == 0:
                            s.p[y + fy][x + fx] = tone(BLACK, 0)
        s.save(key)
        built.append(s)
    if "--preview" in sys.argv:
        out = sys.argv[sys.argv.index("--preview") + 1]
        preview(built, out)
        faces_preview(built, out.replace(".png", "_faces.png"))
    print("Geradas %d skins em %s" % (len(built), OUT_DIR))


if __name__ == "__main__":
    main()
