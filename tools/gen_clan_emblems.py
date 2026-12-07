"""Gera os emblemas 32x32 dos 4 clãs canônicos (Inumaki, Zenin, Gojo, Kamo).

Desenho original (medalhão + símbolo temático), sem copiar brasões oficiais.
Saída: src/main/resources/assets/sorcerers/textures/gui/clan/<chave>.png
Para usar arte feita à mão, basta substituir o PNG no mesmo caminho.
Uso: python tools/gen_clan_emblems.py
"""

import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "sorcerers", "textures", "gui", "clan")
S = 32
C = 15.5  # centro em coordenadas de pixel


def write_png(path, pixels):
    raw = bytearray()
    for row in pixels:
        raw.append(0)
        for px in row:
            raw.extend(px)

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", S, S, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


def rgb(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, 255)


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)


class Canvas:
    def __init__(self):
        self.p = [[(0, 0, 0, 0) for _ in range(S)] for _ in range(S)]

    def fill(self, test, color_at):
        for y in range(S):
            for x in range(S):
                cx, cy = x - C, y - C
                if test(cx, cy):
                    self.p[y][x] = color_at(cx, cy)

    def outline(self, color):
        out = [row[:] for row in self.p]
        for y in range(S):
            for x in range(S):
                if self.p[y][x][3]:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < S and 0 <= ny < S and self.p[ny][nx][3]:
                        out[y][x] = color
                        break
        self.p = out


def medallion(cv, ring, inner):
    """Disco com anel metálico, gradiente vertical e brilho no topo."""
    ring_hi, ring_lo = shade(ring, 1.25), shade(ring, 0.6)
    cv.fill(lambda x, y: x * x + y * y <= 14.6 ** 2,
            lambda x, y: ring_hi if y < -6 else ring_lo if y > 7 else ring)
    cv.fill(lambda x, y: x * x + y * y <= 12.2 ** 2,
            lambda x, y: shade(inner, 1.15 - (y + 12) / 48.0))
    # Oito tachas no anel.
    for i in range(8):
        a = i * math.pi / 4
        tx, ty = math.cos(a) * 13.4, math.sin(a) * 13.4
        cv.fill(lambda x, y, tx=tx, ty=ty: (x - tx) ** 2 + (y - ty) ** 2 <= 0.8, lambda x, y: (255, 244, 210, 255))


def inumaki():
    cv = Canvas()
    gold, purple, cream = rgb(0xE8C547), rgb(0x3A1E4E), rgb(0xF1E6C8)
    medallion(cv, gold, purple)
    # Janome (olho de serpente): anéis concêntricos.
    cv.fill(lambda x, y: 6.2 ** 2 >= x * x + (y + 2) ** 2 >= 4.4 ** 2, lambda x, y: cream)
    cv.fill(lambda x, y: x * x + (y + 2) ** 2 <= 2.2 ** 2, lambda x, y: rgb(0xC9A6FF))
    # Presas (selo da boca) embaixo.
    for sx in (-3.0, 3.0):
        cv.fill(lambda x, y, sx=sx: 5 <= y <= 10 and abs(x - sx) <= (10 - y) * 0.32, lambda x, y: cream)
    # Traços do selo nas bochechas.
    cv.fill(lambda x, y: abs(y - 6.5) < 0.6 and 6 <= abs(x) <= 9, lambda x, y: gold)
    cv.outline((16, 8, 22, 255))
    return cv


def zenin():
    cv = Canvas()
    teal, green, steel = rgb(0x6CD6FF), rgb(0x123A2E), rgb(0xD8E4EA)
    medallion(cv, teal, green)
    # Duas lâminas cruzadas.
    for sgn in (1, -1):
        cv.fill(lambda x, y, s=sgn: abs(x - s * y) <= 1.3 and abs(x + s * y) <= 15,
                lambda x, y: steel if y < 0 else shade(steel, 0.8))
    # Losango central (o "ponto de projeção").
    cv.fill(lambda x, y: abs(x) + abs(y) <= 3.6, lambda x, y: rgb(0x9CF0C0))
    cv.fill(lambda x, y: abs(x) + abs(y) <= 1.6, lambda x, y: green)
    cv.outline((6, 20, 16, 255))
    return cv


def gojo():
    cv = Canvas()
    blue, navy, white = rgb(0x5A98FF), rgb(0x0E1A3C), rgb(0xF2F6FF)
    medallion(cv, blue, navy)

    def eye(x, y):
        # Vesica: interseção de dois círculos.
        return (x * x + (y - 7.5) ** 2 <= 11 ** 2) and (x * x + (y + 7.5) ** 2 <= 11 ** 2)

    cv.fill(eye, lambda x, y: white)
    cv.fill(lambda x, y: x * x + y * y <= 3.6 ** 2,
            lambda x, y: rgb(0x8FE3FF) if x * x + y * y > 2.2 ** 2 else rgb(0x2E7BFF))
    cv.fill(lambda x, y: x * x + y * y <= 1.0, lambda x, y: (8, 12, 30, 255))
    cv.fill(lambda x, y: (x + 1.2) ** 2 + (y + 1.3) ** 2 <= 0.5, lambda x, y: (255, 255, 255, 255))
    # Arco "infinito" acima e abaixo do olho.
    cv.fill(lambda x, y: abs(math.hypot(x, y + 1.5) - 8.6) <= 0.55 and y < -5.5, lambda x, y: rgb(0x8FE3FF))
    cv.fill(lambda x, y: abs(math.hypot(x, y - 1.5) - 8.6) <= 0.55 and y > 5.5, lambda x, y: rgb(0x8FE3FF))
    cv.outline((6, 10, 26, 255))
    return cv


def kamo():
    cv = Canvas()
    crimson, dark, blood = rgb(0xD6324A), rgb(0x2A0A10), rgb(0xE01E3C)
    medallion(cv, crimson, dark)

    def drop(x, y):
        # Gota: círculo embaixo + ponta triangular em cima.
        if x * x + (y - 3) ** 2 <= 5.6 ** 2:
            return True
        return -9.5 <= y <= 3 and abs(x) <= (y + 9.5) * 0.45

    cv.fill(drop, lambda x, y: blood if x < 1.5 else shade(blood, 0.72))
    cv.fill(lambda x, y: (x + 2.2) ** 2 + (y - 1.5) ** 2 <= 1.3, lambda x, y: (255, 190, 196, 255))
    # Gotículas laterais.
    for sx in (-7.5, 7.5):
        cv.fill(lambda x, y, sx=sx: (x - sx) ** 2 + (y - 6) ** 2 <= 1.6, lambda x, y: blood)
    cv.outline((20, 4, 8, 255))
    return cv


def main():
    for key, fn in (("inumaki", inumaki), ("zenin", zenin), ("gojo", gojo), ("kamo", kamo)):
        path = os.path.join(OUT_DIR, key + ".png")
        write_png(path, fn().p)
        print("ok", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
