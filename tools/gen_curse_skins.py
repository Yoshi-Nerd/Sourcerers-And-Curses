#!/usr/bin/env python3
"""Gera skins 64x64 estilizadas (formato Minecraft humanoid) para as 3 variantes de CursedSpiritEntity."""
import os
import struct
import zlib

OUT_DIR = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "entity")


def write_png(path, w, h, pixels):
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        row = pixels[y]
        for x in range(w):
            r, g, b, a = row[x]
            raw.extend((r, g, b, a))

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


def blank():
    return [[(0, 0, 0, 0) for _ in range(64)] for _ in range(64)]


def fill(img, x0, y0, w, h, col):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            img[y][x] = col


def shade(col, delta):
    r, g, b, a = col
    return (max(0, min(255, r + delta)), max(0, min(255, g + delta)), max(0, min(255, b + delta)), a)


def paint_box(img, ox, oy, w, h, d, base, noise=8):
    faces = [
        (ox + d, oy, w, d, 12),
        (ox + d + w, oy, w, d, -14),
        (ox, oy + d, d, h, -6),
        (ox + d, oy + d, w, h, 0),
        (ox + d + w, oy + d, d, h, -6),
        (ox + d + w + d, oy + d, w, h, -10),
    ]
    for fx, fy, fw, fh, bias in faces:
        for y in range(fy, fy + fh):
            for x in range(fx, fx + fw):
                n = (((x * 41 + y * 23) % 7) - 3) * (noise // 2)
                img[y][x] = shade(base, bias + n)


def build_curse(filename, body, torso, limbs, eye, glow, markings, wrap=None, third_eye=False):
    img = blank()
    # Head (0, 0, 8x8x8)
    paint_box(img, 0, 0, 8, 8, 8, body, noise=10)
    # Torso (16, 16, 8x12x4)
    paint_box(img, 16, 16, 8, 12, 4, torso, noise=10)
    # Right Arm (40, 16, 4x12x4) + Left Arm (32, 48, 4x12x4)
    paint_box(img, 40, 16, 4, 12, 4, limbs, noise=10)
    paint_box(img, 32, 48, 4, 12, 4, limbs, noise=10)
    # Right Leg (0, 16, 4x12x4) + Left Leg (16, 48, 4x12x4)
    paint_box(img, 0, 16, 4, 12, 4, shade(limbs, -14), noise=8)
    paint_box(img, 16, 48, 4, 12, 4, shade(limbs, -14), noise=8)

    # Eerie glowing eyes on front face (x=8..15, y=8..15)
    fill(img, 9, 10, 2, 2, (14, 10, 20, 255))
    fill(img, 13, 10, 2, 2, (14, 10, 20, 255))
    img[11][10] = eye
    img[11][13] = eye
    img[10][9] = glow
    img[10][14] = glow
    if third_eye:
        fill(img, 11, 8, 2, 2, (18, 10, 24, 255))
        img[9][11] = eye
        img[9][12] = glow

    # Jagged grin / cursed mouth
    fill(img, 10, 14, 4, 1, (18, 10, 24, 255))
    img[14][11] = markings
    img[14][13] = markings

    # Cursed sigil markings on torso front (x=20..27, y=20..31)
    fill(img, 23, 21, 2, 8, markings)
    fill(img, 21, 23, 6, 1, markings)
    fill(img, 22, 26, 4, 1, glow)
    # Back runes (x=32..39, y=20..31)
    fill(img, 35, 22, 2, 6, markings)
    fill(img, 33, 24, 6, 1, glow)

    # Forearm cursed bands
    fill(img, 44, 25, 4, 2, markings)
    fill(img, 36, 57, 4, 2, markings)
    fill(img, 44, 28, 4, 1, glow)
    fill(img, 36, 60, 4, 1, glow)

    # Optional loincloth / dark shroud wrap on lower torso/legs
    if wrap:
        fill(img, 16, 28, 24, 4, wrap)
        fill(img, 0, 20, 16, 4, wrap)
        fill(img, 16, 52, 16, 4, wrap)

    # Overlay hat/aura wisps (32, 0, 8x8x8)
    for x in range(40, 48):
        if x % 2 == 0:
            img[8][x] = glow
            img[9][x] = markings

    write_png(os.path.join(OUT_DIR, filename), 64, 64, img)


def main():
    # 0: Lesser Cursed Spirit (Errante / Resto) — roxo sombrio, olhos ciano-violeta brilhantes
    build_curse(
        "curse_lesser.png",
        body=(52, 42, 74, 255),
        torso=(38, 30, 58, 255),
        limbs=(46, 36, 66, 255),
        eye=(95, 235, 255, 255),
        glow=(165, 110, 255, 255),
        markings=(24, 18, 38, 255),
    )
    # 1: Elite Cursed Spirit (Maldição Marcada) — carmesim-obsidiana com marcas rubras e 3º olho
    build_curse(
        "curse_elite.png",
        body=(64, 26, 42, 255),
        torso=(42, 18, 30, 255),
        limbs=(54, 22, 36, 255),
        eye=(255, 70, 90, 255),
        glow=(255, 175, 75, 255),
        markings=(170, 34, 58, 255),
        wrap=(26, 14, 22, 255),
        third_eye=True,
    )
    # 2: Finger Bearer (Portador de Dedo — Chefe) — pele pálida cadavérica, marcas negras e olhos carmesim
    build_curse(
        "curse_finger_bearer.png",
        body=(214, 206, 218, 255),
        torso=(196, 188, 202, 255),
        limbs=(204, 196, 210, 255),
        eye=(255, 42, 58, 255),
        glow=(255, 140, 70, 255),
        markings=(30, 22, 36, 255),
        wrap=(44, 34, 52, 255),
        third_eye=True,
    )
    # 3: Mahito — pele pálida azulada, cabelo longo azul-cinza, costuras faciais e túnica escura
    build_mahito()
    # 4: Hanami — pele esbranquiçada, raízes escuras nos olhos, faixa clara no braço esquerdo e marcas botânicas
    build_hanami()
    print("Generated 5 cursed spirit skins in", OUT_DIR)


def build_mahito():
    img = blank()
    skin = (206, 214, 224, 255)
    hair = (126, 152, 186, 255)
    hair_hi = (152, 178, 212, 255)
    tunic = (36, 38, 52, 255)
    pants = (28, 30, 42, 255)
    stitch = (30, 24, 40, 255)
    # Cabeça pálida com cabelo azul-cinza e cicatrizes de costura
    paint_box(img, 0, 0, 8, 8, 8, skin, noise=4)
    fill(img, 8, 0, 8, 8, hair)
    fill(img, 24, 8, 8, 8, hair)
    fill(img, 0, 8, 8, 7, hair)
    fill(img, 16, 8, 8, 7, hair)
    fill(img, 8, 8, 8, 2, hair)
    # Overlay cabelo longo
    fill(img, 40, 0, 8, 8, hair_hi)
    fill(img, 56, 8, 8, 7, hair_hi)
    fill(img, 40, 8, 8, 2, hair_hi)
    # Olhos heterocromáticos (azul e cinza) + costuras no rosto
    img[12][9] = (235, 240, 248, 255)
    img[12][10] = (72, 145, 220, 255)
    img[12][13] = (140, 155, 175, 255)
    img[12][14] = (235, 240, 248, 255)
    # Costura horizontal no nariz/bochecha e vertical na testa
    fill(img, 8, 13, 8, 1, stitch)
    img[10][11] = stitch
    img[11][11] = stitch
    img[14][11] = (90, 62, 76, 255)
    img[14][12] = (90, 62, 76, 255)
    # Tronco (túnica larga azul-escura com costura no pescoço)
    paint_box(img, 16, 16, 8, 12, 4, tunic, noise=5)
    fill(img, 21, 20, 6, 2, skin)
    fill(img, 22, 21, 4, 1, stitch)
    # Braços com mangas escuras e mãos pálidas costuradas
    paint_box(img, 40, 16, 4, 12, 4, tunic, noise=5)
    paint_box(img, 32, 48, 4, 12, 4, tunic, noise=5)
    fill(img, 40, 28, 16, 4, skin)
    fill(img, 32, 60, 16, 4, skin)
    fill(img, 40, 28, 16, 1, stitch)
    fill(img, 32, 60, 16, 1, stitch)
    # Pernas (calça larga escura + pés descalços pálidos)
    paint_box(img, 0, 16, 4, 12, 4, pants, noise=5)
    paint_box(img, 16, 48, 4, 12, 4, pants, noise=5)
    fill(img, 0, 29, 16, 3, skin)
    fill(img, 16, 61, 16, 3, skin)
    write_png(os.path.join(OUT_DIR, "curse_mahito.png"), 64, 64, img)


def build_hanami():
    img = blank()
    skin = (224, 220, 210, 255)
    bark = (58, 44, 34, 255)
    bark_hi = (84, 64, 48, 255)
    marking = (42, 46, 44, 255)
    cloth = (38, 34, 42, 255)
    wrap = (234, 228, 216, 255)
    petal = (144, 64, 136, 255)
    # Cabeça pálida com raízes saindo dos olhos e marcações cinzentas
    paint_box(img, 0, 0, 8, 8, 8, skin, noise=5)
    fill(img, 8, 11, 2, 2, bark)
    fill(img, 14, 11, 2, 2, bark)
    fill(img, 9, 10, 1, 2, bark_hi)
    fill(img, 14, 10, 1, 2, bark_hi)
    fill(img, 10, 14, 4, 1, marking)
    fill(img, 11, 8, 2, 2, marking)
    # Tronco pálido com faixas escuras de madeira/marcas botânicas e tecido escuro na cintura
    paint_box(img, 16, 16, 8, 12, 4, skin, noise=5)
    fill(img, 20, 20, 8, 2, marking)
    fill(img, 21, 24, 6, 2, petal)
    fill(img, 16, 28, 24, 4, cloth)
    # Braço direito (pálido com marcas) e esquerdo (enfaixado com botão floral)
    paint_box(img, 40, 16, 4, 12, 4, skin, noise=5)
    fill(img, 40, 22, 16, 2, bark)
    paint_box(img, 32, 48, 4, 12, 4, wrap, noise=4)
    fill(img, 32, 52, 16, 2, petal)
    fill(img, 32, 56, 16, 1, bark)
    # Pernas (tecido escuro + pele pálida nas canelas)
    paint_box(img, 0, 16, 4, 12, 4, cloth, noise=5)
    paint_box(img, 16, 48, 4, 12, 4, cloth, noise=5)
    fill(img, 0, 28, 16, 4, skin)
    fill(img, 16, 60, 16, 4, skin)
    write_png(os.path.join(OUT_DIR, "curse_hanami.png"), 64, 64, img)


if __name__ == "__main__":
    main()
