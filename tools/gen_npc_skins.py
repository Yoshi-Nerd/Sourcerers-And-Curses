#!/usr/bin/env python3
"""Gera skins 64x64 estilizadas (formato Minecraft wide) para todos os 11 NPCs canônicos da Escola Jujutsu."""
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


def paint_box(img, ox, oy, w, h, d, base, noise=6):
    faces = [
        (ox + d, oy, w, d, 10),
        (ox + d + w, oy, w, d, -14),
        (ox, oy + d, d, h, -6),
        (ox + d, oy + d, w, h, 0),
        (ox + d + w, oy + d, d, h, -6),
        (ox + d + w + d, oy + d, w, h, -10),
    ]
    for fx, fy, fw, fh, bias in faces:
        for y in range(fy, fy + fh):
            for x in range(fx, fx + fw):
                n = (((x * 37 + y * 17) % 5) - 2) * (noise // 2)
                img[y][x] = shade(base, bias + n)


def build_human_npc(filename, skin, hair, hair_hi, top_col, pants_col, accent, trim, eye,
                    blindfold=False, glasses=False, high_collar=False, hood_col=None, goatee=False):
    img = blank()
    white = (238, 240, 244, 255)
    boot = (24, 22, 28, 255)
    paint_box(img, 0, 0, 8, 8, 8, skin, noise=4)
    fill(img, 8, 0, 8, 8, hair)
    fill(img, 24, 8, 8, 8, hair)
    fill(img, 0, 8, 8, 5, hair)
    fill(img, 16, 8, 8, 5, hair)
    fill(img, 8, 8, 8, 2, hair)
    img[10][8] = hair
    img[10][15] = hair

    if blindfold:
        bf = (20, 20, 26, 255)
        fill(img, 0, 10, 32, 3, bf)
        fill(img, 32, 10, 32, 3, shade(bf, 10))
        img[14][11] = shade(skin, -18)
        img[14][12] = shade(skin, -18)
    else:
        img[12][9] = white
        img[12][10] = eye
        img[12][13] = eye
        img[12][14] = white
        img[11][9] = shade(hair, 4)
        img[11][10] = shade(hair, 4)
        img[11][13] = shade(hair, 4)
        img[11][14] = shade(hair, 4)
        img[14][11] = shade(skin, -24)
        img[14][12] = shade(skin, -24)
        if glasses:
            gl = (26, 26, 36, 255)
            glint = (120, 132, 168, 255)
            fill(img, 9, 11, 2, 2, gl)
            fill(img, 13, 11, 2, 2, gl)
            img[11][11] = gl
            img[11][12] = gl
            img[11][9] = glint
            img[11][13] = glint
        if goatee:
            fill(img, 10, 14, 4, 2, shade(hair, -10))

    if high_collar:
        col = shade(top_col, 6)
        fill(img, 8, 13, 8, 3, col)
        fill(img, 40, 13, 8, 3, shade(col, 10))
        img[14][11] = (180, 186, 198, 255)
        img[14][12] = (180, 186, 198, 255)

    # Hair overlay
    fill(img, 40, 0, 8, 8, hair_hi)
    fill(img, 56, 8, 8, 5, hair_hi)
    fill(img, 40, 8, 8, 2, hair_hi)

    # Torso
    paint_box(img, 16, 16, 8, 12, 4, top_col, noise=4)
    fill(img, 20, 20, 8, 2, shade(top_col, -8))
    if hood_col:
        fill(img, 16, 20, 24, 3, hood_col)
        fill(img, 21, 20, 6, 4, hood_col)
    else:
        img[20][23] = trim
        img[20][24] = trim
        img[22][23] = trim
        img[24][23] = trim
    fill(img, 16, 28, 24, 2, accent)
    img[28][23] = trim

    # Arms
    paint_box(img, 40, 16, 4, 12, 4, top_col, noise=4)
    paint_box(img, 32, 48, 4, 12, 4, top_col, noise=4)
    fill(img, 40, 28, 16, 1, trim)
    fill(img, 40, 29, 16, 3, skin)
    fill(img, 48, 16, 4, 4, skin)
    fill(img, 32, 60, 16, 1, trim)
    fill(img, 32, 61, 16, 3, skin)
    fill(img, 40, 48, 4, 4, skin)

    # Legs
    paint_box(img, 0, 16, 4, 12, 4, pants_col, noise=4)
    paint_box(img, 16, 48, 4, 12, 4, pants_col, noise=4)
    fill(img, 0, 29, 16, 3, boot)
    fill(img, 8, 16, 4, 4, boot)
    fill(img, 16, 61, 16, 3, boot)
    fill(img, 24, 48, 4, 4, boot)
    write_png(os.path.join(OUT_DIR, filename), 64, 64, img)


def build_panda():
    """Panda (2º Ano): pelagem branca e preta icônica com braçadeiras da Escola Jujutsu."""
    img = blank()
    white = (236, 236, 240, 255)
    black = (26, 26, 30, 255)
    band = (146, 36, 48, 255)
    gold = (224, 188, 86, 255)
    paint_box(img, 0, 0, 8, 8, 8, white, noise=4)
    # Orelhas pretas no overlay + manchas nos olhos
    fill(img, 40, 0, 2, 2, black)
    fill(img, 46, 0, 2, 2, black)
    fill(img, 9, 11, 2, 2, black)
    fill(img, 13, 11, 2, 2, black)
    img[11][10] = (240, 240, 245, 255)
    img[11][13] = (240, 240, 245, 255)
    fill(img, 11, 13, 2, 1, black)
    # Tronco branco com faixa preta nos ombros
    paint_box(img, 16, 16, 8, 12, 4, white, noise=4)
    fill(img, 16, 20, 24, 3, black)
    # Braços pretos com braçadeira carmesim
    paint_box(img, 40, 16, 4, 12, 4, black, noise=4)
    paint_box(img, 32, 48, 4, 12, 4, black, noise=4)
    fill(img, 40, 24, 16, 2, band)
    fill(img, 32, 56, 16, 2, band)
    img[24][45] = gold
    img[56][37] = gold
    # Pernas pretas
    paint_box(img, 0, 16, 4, 12, 4, black, noise=4)
    paint_box(img, 16, 48, 4, 12, 4, black, noise=4)
    write_png(os.path.join(OUT_DIR, "npc_panda.png"), 64, 64, img)


if __name__ == "__main__":
    uniform = (24, 28, 44, 255)
    uniform_dark = (18, 20, 32, 255)
    gold = (224, 188, 88, 255)

    # 0: Satoru Gojo — cabelo branco, venda preta, uniforme escuro da Escola Jujutsu
    build_human_npc("npc_mentor.png", (238, 210, 188, 255), (236, 240, 248, 255), (248, 250, 255, 255),
                    uniform, uniform_dark, uniform_dark, gold, (80, 190, 255, 255), blindfold=True)
    # 1: Masamichi Yaga — cabelo escuro, óculos escuros, cavanhaque, uniforme de diretor
    build_human_npc("npc_principal.png", (222, 188, 162, 255), (56, 44, 42, 255), (76, 60, 56, 255),
                    (36, 30, 42, 255), (24, 20, 30, 255), (128, 36, 48, 255), gold, (40, 40, 40, 255),
                    glasses=True, goatee=True)
    # 2: Atsuya Kusakabe — sobretudo cáqui/bege de mestre de barreiras, cabelo castanho bagunçado
    build_human_npc("npc_barrier_master.png", (228, 196, 170, 255), (76, 56, 42, 255), (96, 72, 54, 255),
                    (164, 146, 114, 255), (34, 38, 52, 255), (68, 168, 212, 255), gold, (64, 68, 76, 255))
    # 3: Shoko Ieiri — jaleco branco médico, cabelo castanho, faixa verde-esmeralda
    build_human_npc("npc_rct_master.png", (236, 206, 184, 255), (92, 62, 46, 255), (114, 78, 58, 255),
                    (226, 232, 230, 255), (32, 34, 44, 255), (52, 178, 122, 255), gold, (92, 72, 58, 255))
    # 4: Yuki Tsukumo — cabelo loiro longo, jaqueta branca/roxa, postura de Grau Especial
    build_human_npc("npc_domain_master.png", (238, 206, 182, 255), (232, 196, 98, 255), (246, 214, 124, 255),
                    (230, 224, 238, 255), (48, 28, 66, 255), (156, 56, 196, 255), gold, (112, 76, 142, 255))
    # 5: Megumi Fushiguro — cabelo espetado azul-preto, uniforme azul-marinho
    build_human_npc("npc_megumi.png", (236, 206, 184, 255), (22, 26, 40, 255), (34, 40, 60, 255),
                    (26, 32, 54, 255), (20, 24, 40, 255), (38, 72, 116, 255), gold, (56, 108, 126, 255))
    # 6: Nobara Kugisaki — cabelo laranja-acobreado curto, uniforme escuro com botões dourados
    build_human_npc("npc_nobara.png", (238, 208, 186, 255), (186, 96, 54, 255), (210, 118, 70, 255),
                    uniform, uniform_dark, (156, 48, 64, 255), gold, (156, 92, 52, 255))
    # 7: Yuji Itadori — cabelo rosa, capuz/gola vermelha sobre uniforme da Escola Jujutsu
    build_human_npc("npc_yuji.png", (234, 200, 174, 255), (224, 134, 146, 255), (240, 156, 166, 255),
                    uniform, uniform_dark, (186, 42, 52, 255), gold, (132, 84, 52, 255), hood_col=(186, 42, 52, 255))
    # 8: Maki Zenin — cabelo verde-escuro, óculos, uniforme com detalhes verde-jade
    build_human_npc("npc_maki.png", (234, 202, 178, 255), (34, 68, 52, 255), (48, 88, 68, 255),
                    uniform, uniform_dark, (52, 112, 82, 255), gold, (176, 140, 62, 255), glasses=True)
    # 9: Toge Inumaki — cabelo prata-bege, gola alta cobrindo a boca
    build_human_npc("npc_toge.png", (238, 210, 188, 255), (206, 202, 192, 255), (224, 220, 212, 255),
                    uniform, uniform_dark, (96, 84, 148, 255), (196, 204, 218, 255), (112, 84, 156, 255), high_collar=True)
    # 10: Panda
    build_panda()
    # 11: Kento Nanami — cabelo loiro penteado, óculos verdes, terno bege-areia, camisa azul e gravata amarela pontilhada
    build_human_npc("npc_nanami.png", (236, 204, 178, 255), (222, 192, 108, 255), (242, 214, 134, 255),
                    (196, 180, 152, 255), (176, 160, 134, 255), (46, 98, 162, 255), (228, 196, 68, 255),
                    (66, 146, 108, 255), glasses=True)
    # 12: Kiyotaka Ijichi — cabelo preto curto, óculos, terno preto de gerente auxiliar, gravata escura
    build_human_npc("npc_ijichi.png", (232, 202, 178, 255), (24, 24, 30, 255), (40, 40, 48, 255),
                    (30, 30, 36, 255), (24, 24, 30, 255), (220, 222, 228, 255), (60, 62, 74, 255),
                    (70, 60, 52, 255), glasses=True)
    # 13: Junpei Yoshino — franja longa castanho-escura cobrindo um olho, uniforme escolar comum azul-acinzentado
    build_human_npc("npc_junpei.png", (230, 204, 186, 255), (58, 44, 40, 255), (78, 60, 54, 255),
                    (64, 74, 96, 255), (40, 44, 58, 255), (122, 64, 168, 255), (186, 190, 204, 255),
                    (70, 58, 64, 255))
    # 14: Daigo Kurogane (original) — renegado de cabelo raspado cinza, sobretudo negro com faixa roxa
    build_human_npc("npc_kurogane.png", (210, 172, 146, 255), (88, 88, 96, 255), (110, 110, 120, 255),
                    (22, 20, 26, 255), (34, 30, 40, 255), (128, 52, 176, 255), (164, 70, 210, 255),
                    (180, 60, 60, 255), high_collar=True)
    # 15: Mio Nezumi (original) — renegada de cabelo violeta, jaqueta com capuz roxo e olhos amarelos
    build_human_npc("npc_nezumi.png", (236, 210, 194, 255), (104, 62, 132, 255), (130, 84, 162, 255),
                    (48, 40, 60, 255), (28, 26, 36, 255), (96, 44, 140, 255), (200, 168, 60, 255),
                    (220, 190, 60, 255), hood_col=(84, 40, 120, 255))
    # 16: Aoi Todo — cabelo preto em coque, faixa clara/uniforme de Kyoto, físico imponente
    build_human_npc("npc_todo.png", (220, 180, 148, 255), (24, 24, 28, 255), (42, 42, 48, 255),
                    (46, 36, 44, 255), (30, 24, 30, 255), (186, 56, 56, 255), gold, (48, 36, 32, 255))
    # 17: Mai Zenin — cabelo verde-escuro curto, uniforme escuro de Kyoto com detalhe carmesim
    build_human_npc("npc_mai.png", (236, 206, 184, 255), (28, 56, 44, 255), (42, 76, 60, 255),
                    (32, 28, 40, 255), (22, 20, 30, 255), (156, 46, 68, 255), gold, (152, 122, 58, 255))
    # 18: Noritoshi Kamo — cabelo preto penteado, uniforme tradicional de Kyoto com detalhes carmesim
    build_human_npc("npc_kamo.png", (232, 202, 178, 255), (26, 24, 30, 255), (44, 40, 48, 255),
                    (52, 32, 40, 255), (32, 22, 28, 255), (168, 34, 44, 255), gold, (60, 44, 42, 255),
                    high_collar=True)
    # 19: Kasumi Miwa — cabelo azul-claro com franja reta, terno azul-marinho de Kyoto e gravata clara
    build_human_npc("npc_miwa.png", (238, 212, 192, 255), (118, 176, 224, 255), (146, 200, 242, 255),
                    (32, 42, 68, 255), (24, 32, 54, 255), (110, 170, 226, 255), (224, 232, 244, 255),
                    (74, 134, 198, 255))
    print("Generated 20 NPC skins (13 Escola + 3 renegados + 4 Kyoto) in", OUT_DIR)
