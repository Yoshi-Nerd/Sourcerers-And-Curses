"""Gera a textura 64×64 do Boneco de Treino (assets/sorcerers/textures/entity/training_dummy.png).

Layout do modelo humanoide (cabeça, tronco, braços e pernas; membros esquerdos espelham os direitos).
Cabeça de saco de estopa com olhos costurados, tronco de palha amarrado com corda, braços de palha e
pernas de madeira. Sem dependências: PNG escrito à mão (zlib).
Rodar da raiz do projeto:  python tools/gen_dummy_texture.py
"""
import os
import random
import struct
import zlib

W = H = 64
OUT = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "entity", "training_dummy.png")
rnd = random.Random(7)
px = [[(0, 0, 0, 0)] * W for _ in range(H)]


def jitter(c, amount):
    d = rnd.randint(-amount, amount)
    return tuple(max(0, min(255, v + d)) for v in c[:3]) + (255,)


def fill(x0, y0, w, h, base, amount=14, streak=False):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            c = base
            if streak and (x + (y // 3)) % 3 == 0:
                c = tuple(int(v * 0.82) for v in base)
            px[y][x] = jitter(c, amount)


def box(u, v, w, h, d, base, **kw):
    """Pinta todas as faces de um cubo w×h×d com origem de UV em (u, v)."""
    fill(u + d, v, w, d, base, **kw)          # topo
    fill(u + d + w, v, w, d, base, **kw)      # baixo
    fill(u, v + d, d, h, base, **kw)          # direita
    fill(u + d, v + d, w, h, base, **kw)      # frente
    fill(u + d + w, v + d, d, h, base, **kw)  # esquerda
    fill(u + 2 * d + w, v + d, w, h, base, **kw)  # trás


BURLAP = (196, 160, 104)
STRAW = (222, 190, 92)
WOOD = (122, 84, 50)
ROPE = (150, 112, 62)
STITCH = (58, 38, 28)
RED = (176, 52, 46)

# Cabeça (saco de estopa)
box(0, 0, 8, 8, 8, BURLAP, amount=10)
# Olhos em X e boca costurada na frente (8..16, 8..16)
for (cx, cy) in ((10, 11), (13, 11)):
    px[cy - 1][cx - 1] = px[cy + 1][cx + 1] = px[cy][cx] = STITCH + (255,)
    px[cy - 1][cx + 1] = px[cy + 1][cx - 1] = STITCH + (255,)
for x in range(9, 15):
    if x % 2 == 1:
        px[14][x] = STITCH + (255,)
# Alvo vermelho no peito e corda na cintura
box(16, 16, 8, 12, 4, STRAW, amount=16, streak=True)
for y in range(22, 26):
    for x in range(21, 27):
        if (x - 23.5) ** 2 + (y - 23.5) ** 2 <= 4.5:
            px[y][x] = jitter(RED, 8)
for x in range(16, 40):
    px[29][x] = jitter(ROPE, 8)
    px[30][x] = jitter(ROPE, 8)
# Braços de palha com corda no punho
box(40, 16, 4, 12, 4, STRAW, amount=16, streak=True)
for x in range(40, 56):
    px[29][x] = jitter(ROPE, 8)
# Pernas de madeira (estaca)
box(0, 16, 4, 12, 4, WOOD, amount=10)
for y in range(20, 32, 3):
    for x in range(0, 16):
        if rnd.random() < 0.3:
            px[y][x] = tuple(int(v * 0.8) for v in px[y][x][:3]) + (255,)

os.makedirs(os.path.dirname(OUT), exist_ok=True)
raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in px)


def chunk(t, data):
    c = struct.pack(">I", len(data)) + t + data
    return c + struct.pack(">I", zlib.crc32(t + data) & 0xFFFFFFFF)


png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
with open(OUT, "wb") as f:
    f.write(png)
print("ok", OUT)
