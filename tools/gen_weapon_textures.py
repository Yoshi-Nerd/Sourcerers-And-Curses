"""Gera texturas 16x16 das 5 novas ferramentas amaldiçoadas em assets/sorcerers/textures/item/."""
import os
import struct
import zlib

OUT_DIR = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "item")


def write_png(path, w, h, pixels):
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r, g, b, a = pixels[y * w + x]
            raw.extend((r, g, b, a))

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


def render_grid(grid, palette):
    pixels = [(0, 0, 0, 0)] * (16 * 16)
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            if ch in palette:
                pixels[y * 16 + x] = palette[ch]
    return pixels


# 1. Cutelo 7:3 (Ratio Cleaver) — lâmina larga com bandagem branca de bolinhas pretas
CLEAVER = [
    "................",
    "..........ssss..",
    ".........sWWWs..",
    "........sWBWWs..",
    ".......sWWWBWs..",
    "......sWBWWWWs..",
    ".....sWWWBWWs...",
    "....sWBWWWWs....",
    "....sWWWWWs.....",
    "...gghWWWs......",
    "...ghggss.......",
    "..hgh...........",
    ".hgh............",
    ".hh.............",
    "................",
    "................",
]
CLEAVER_PAL = {
    "s": (180, 195, 210, 255),
    "W": (240, 240, 245, 255),
    "B": (35, 35, 45, 255),
    "g": (95, 95, 110, 255),
    "h": (90, 55, 35, 255),
}

# 2. Nuvem Brincalhona (Playful Cloud) — bastão triplo vermelho-carmesim com elos dourados
PLAYFUL = [
    "................",
    "...........gg...",
    "..........rRr...",
    ".........rRr....",
    "........rRr.....",
    ".......ggc......",
    "......cgg.......",
    ".....rRr........",
    "....rRr.........",
    "...rRr..........",
    "..ggc...........",
    "..cgg...........",
    "..rRr...........",
    ".rRr............",
    ".gg.............",
    "................",
]
PLAYFUL_PAL = {
    "r": (155, 25, 35, 255),
    "R": (215, 45, 55, 255),
    "g": (230, 185, 65, 255),
    "c": (165, 175, 185, 255),
}

# 3. Osso de Dragão (Dragon Bone) — lâmina pesada escura com núcleo cinético ciano-esmeralda
DRAGON = [
    "................",
    "............dd..",
    "...........dEd..",
    "..........dEcd..",
    ".........dEcd...",
    "........dEcd....",
    ".......dEcd.....",
    "......dEcd......",
    ".....dEcd.......",
    "....ggcd........",
    "...gEgd.........",
    "..hgg...........",
    ".hgh............",
    ".hh.............",
    "................",
    "................",
]
DRAGON_PAL = {
    "d": (45, 50, 62, 255),
    "c": (90, 105, 125, 255),
    "E": (70, 235, 215, 255),
    "g": (130, 140, 155, 255),
    "h": (60, 42, 35, 255),
}

# 4. Katana Divisora de Almas (Split Soul Katana) — lâmina fina espectral violeta + tsuba peluda branca
SOUL = [
    "................",
    ".............p..",
    "............pS..",
    "...........pS...",
    "..........pS....",
    ".........pS.....",
    "........pS......",
    ".......pS.......",
    "......pS........",
    ".....wSw........",
    "....wWWw........",
    "...khw..........",
    "..kh............",
    ".gk.............",
    "................",
    "................",
]
SOUL_PAL = {
    "S": (225, 230, 245, 255),
    "p": (175, 105, 245, 255),
    "W": (245, 245, 252, 255),
    "w": (205, 208, 220, 255),
    "k": (35, 32, 42, 255),
    "h": (80, 45, 115, 255),
    "g": (220, 180, 75, 255),
}

# 5. Demônio Carniceiro (Slaughter Demon) — adaga curva rápida com faixa vermelha
SLAUGHTER = [
    "................",
    "................",
    "................",
    "..........ss....",
    ".........sSSs...",
    "........sSSs....",
    ".......sSSs.....",
    "......sSSs......",
    ".....ggss.......",
    "....rg..........",
    "...hr...........",
    "..rh............",
    ".hr.............",
    "................",
    "................",
    "................",
]
SLAUGHTER_PAL = {
    "s": (85, 92, 105, 255),
    "S": (165, 175, 192, 255),
    "g": (180, 145, 65, 255),
    "r": (185, 38, 45, 255),
    "h": (70, 45, 35, 255),
}

ITEMS = {
    "ratio_cleaver": (CLEAVER, CLEAVER_PAL),
    "playful_cloud": (PLAYFUL, PLAYFUL_PAL),
    "dragon_bone": (DRAGON, DRAGON_PAL),
    "soul_katana": (SOUL, SOUL_PAL),
    "slaughter_demon": (SLAUGHTER, SLAUGHTER_PAL),
}

if __name__ == "__main__":
    for name, (grid, pal) in ITEMS.items():
        out = os.path.join(OUT_DIR, f"{name}.png")
        write_png(out, 16, 16, render_grid(grid, pal))
        print(f"Wrote {out}")
