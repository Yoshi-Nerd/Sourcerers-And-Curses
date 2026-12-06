#!/usr/bin/env python3
"""Gera texturas do Uniforme da Escola Jujutsu (4 icones 16x16 + layers 64x32) e bloco Santuario Selado (16x16)."""
import os
import struct
import zlib

ITEM_DIR = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "item")
ARMOR_DIR = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "models", "armor")
BLOCK_DIR = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "block")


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


def blank(w, h):
    return [[(0, 0, 0, 0) for _ in range(w)] for _ in range(h)]


def fill(img, x0, y0, w, h, col):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            img[y][x] = col


NAVY = (24, 28, 48, 255)
NAVY_HI = (38, 44, 72, 255)
NAVY_DK = (15, 18, 32, 255)
GOLD = (232, 190, 74, 255)
CRIMSON = (176, 42, 58, 255)
BOOT = (30, 26, 36, 255)


def gen_item_icons():
    # Headband / Venda Jujutsu
    img = blank(16, 16)
    fill(img, 2, 5, 12, 6, NAVY_DK)
    fill(img, 3, 6, 10, 4, NAVY)
    fill(img, 3, 6, 10, 1, NAVY_HI)
    fill(img, 7, 7, 2, 2, GOLD)
    fill(img, 12, 8, 2, 3, CRIMSON)
    write_png(os.path.join(ITEM_DIR, "jujutsu_headband.png"), 16, 16, img)

    # Jacket / Casaco Jujutsu
    img = blank(16, 16)
    fill(img, 4, 2, 8, 12, NAVY)
    fill(img, 2, 3, 2, 8, NAVY_DK)
    fill(img, 12, 3, 2, 8, NAVY_DK)
    fill(img, 5, 2, 6, 2, NAVY_HI)
    fill(img, 6, 2, 4, 1, CRIMSON)
    img[5][8] = GOLD
    img[8][8] = GOLD
    img[11][8] = GOLD
    write_png(os.path.join(ITEM_DIR, "jujutsu_jacket.png"), 16, 16, img)

    # Pants / Calça Jujutsu
    img = blank(16, 16)
    fill(img, 4, 2, 8, 3, NAVY_DK)
    fill(img, 4, 5, 3, 9, NAVY)
    fill(img, 9, 5, 3, 9, NAVY)
    fill(img, 7, 3, 2, 1, GOLD)
    write_png(os.path.join(ITEM_DIR, "jujutsu_pants.png"), 16, 16, img)

    # Boots / Botas Jujutsu
    img = blank(16, 16)
    fill(img, 3, 7, 4, 6, BOOT)
    fill(img, 9, 7, 4, 6, BOOT)
    fill(img, 2, 11, 5, 2, NAVY_DK)
    fill(img, 9, 11, 5, 2, NAVY_DK)
    fill(img, 3, 7, 4, 1, CRIMSON)
    fill(img, 9, 7, 4, 1, CRIMSON)
    write_png(os.path.join(ITEM_DIR, "jujutsu_boots.png"), 16, 16, img)


def gen_armor_layers():
    # Layer 1 (64x32): Helmet, Chestplate, Boots
    l1 = blank(64, 32)
    # Headband on helmet UV (8..24, 10..13)
    fill(l1, 0, 10, 32, 4, NAVY_DK)
    fill(l1, 8, 11, 8, 2, NAVY_HI)
    l1[11][11] = GOLD
    l1[11][12] = GOLD
    # Jacket on chest UV (16..40, 16..32) + arms (40..56, 16..32)
    fill(l1, 16, 16, 24, 16, NAVY)
    fill(l1, 20, 20, 8, 12, NAVY_HI)
    fill(l1, 20, 20, 8, 2, CRIMSON)
    l1[23][24] = GOLD
    l1[26][24] = GOLD
    l1[29][24] = GOLD
    fill(l1, 40, 16, 16, 16, NAVY_DK)
    fill(l1, 40, 29, 16, 2, CRIMSON)
    # Boots on leg UV (0..16, 24..32)
    fill(l1, 0, 24, 16, 8, BOOT)
    fill(l1, 0, 24, 16, 1, CRIMSON)
    write_png(os.path.join(ARMOR_DIR, "jujutsu_uniform_layer_1.png"), 64, 32, l1)

    # Layer 2 (64x32): Leggings
    l2 = blank(64, 32)
    fill(l2, 16, 20, 24, 12, NAVY_DK)
    fill(l2, 0, 16, 16, 16, NAVY)
    fill(l2, 23, 28, 2, 2, GOLD)
    write_png(os.path.join(ARMOR_DIR, "jujutsu_uniform_layer_2.png"), 64, 32, l2)


def gen_shrine_block():
    img = blank(16, 16)
    wood = (88, 52, 34, 255)
    wood_dk = (58, 34, 22, 255)
    paper = (234, 224, 200, 255)
    fill(img, 0, 0, 16, 16, wood)
    for i in range(16):
        img[0][i] = wood_dk
        img[15][i] = wood_dk
        img[i][0] = wood_dk
        img[i][15] = wood_dk
    # Cursed seal paper talisman across center
    fill(img, 5, 2, 6, 12, paper)
    fill(img, 7, 4, 2, 8, CRIMSON)
    fill(img, 6, 6, 4, 1, CRIMSON)
    fill(img, 6, 9, 4, 1, CRIMSON)
    # Corner gold clasps
    fill(img, 1, 1, 2, 2, GOLD)
    fill(img, 13, 1, 2, 2, GOLD)
    fill(img, 1, 13, 2, 2, GOLD)
    fill(img, 13, 13, 2, 2, GOLD)
    write_png(os.path.join(BLOCK_DIR, "sealed_shrine.png"), 16, 16, img)


if __name__ == "__main__":
    gen_item_icons()
    gen_armor_layers()
    gen_shrine_block()
    print("Generated armor + shrine textures.")
