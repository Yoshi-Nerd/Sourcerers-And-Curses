"""Gera os ícones 16×16 das técnicas canônicas (assets/sorcerers/textures/gui/technique/<key>.png)
e passivos (assets/sorcerers/textures/gui/passive/<family>.png).

Sem dependências: rasterização com supersampling 4×4 e PNG escrito à mão (zlib).
Rodar da raiz do projeto:  python tools/gen_technique_icons.py
"""
import math
import os
import struct
import zlib

SIZE = 16
SS = 4
OUT = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "gui", "technique")
PASSIVE_OUT = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "gui", "passive")
ITEM_OUT = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "item")
OUTLINE = (20, 16, 26)

FAMILY = {
    "fund": None,
    "cursed_speech": 0xE8C547,
    "projection": 0x6CD6FF,
    "limitless": 0x5A98FF,
    "blood_manipulation": 0xD6324A,
    "straw_doll": 0xD88A56,
    "shrine": 0xC8263A,
    "ratio": 0xE0B44A,
    "construction": 0x8BE2FF,
    "boogie_woogie": 0xFFBE46,
    "disaster_flames": 0xFF6A28,
    "disaster_plants": 0x56C84C,
}
FUND_COLORS = {"reinforce": 0x6FD3FF, "pulse": 0x3FA9F5, "dodge": 0xB8C4D8, "divergent_fist": 0xF2C14E}


# ---------- primitivas (coordenadas em pixels 0..16) ----------
def circle(cx, cy, r):
    return lambda x, y: (x - cx) ** 2 + (y - cy) ** 2 <= r * r


def ring(cx, cy, r, w):
    return lambda x, y: (r - w) ** 2 <= (x - cx) ** 2 + (y - cy) ** 2 <= r * r


def ellipse(cx, cy, rx, ry):
    return lambda x, y: ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1


def rect(x0, y0, x1, y1):
    return lambda x, y: x0 <= x <= x1 and y0 <= y <= y1


def line(x0, y0, x1, y1, w):
    dx, dy = x1 - x0, y1 - y0
    l2 = dx * dx + dy * dy or 1e-9

    def f(x, y):
        t = max(0.0, min(1.0, ((x - x0) * dx + (y - y0) * dy) / l2))
        px, py = x0 + t * dx, y0 + t * dy
        return (x - px) ** 2 + (y - py) ** 2 <= (w / 2) ** 2

    return f


def poly(*pts):
    def f(x, y):
        inside = False
        n = len(pts)
        for i in range(n):
            xi, yi = pts[i]
            xj, yj = pts[(i + 1) % n]
            if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
                inside = not inside
        return inside

    return f


def arc(cx, cy, r, w, a0, a1):
    def f(x, y):
        d2 = (x - cx) ** 2 + (y - cy) ** 2
        if not ((r - w) ** 2 <= d2 <= r * r):
            return False
        a = math.degrees(math.atan2(y - cy, x - cx)) % 360
        lo, hi = a0 % 360, a1 % 360
        return lo <= a <= hi if lo <= hi else a >= lo or a <= hi

    return f


def minus(a, b):
    return lambda x, y: a(x, y) and not b(x, y)


def flame(cx, by, h, w):
    return poly((cx, by - h), (cx + w * 0.55, by - h * 0.45), (cx + w * 0.5, by - h * 0.1), (cx, by),
                (cx - w * 0.5, by - h * 0.1), (cx - w * 0.55, by - h * 0.45))


def star(cx, cy, r_out, r_in, n=4):
    pts = []
    for i in range(n * 2):
        r = r_out if i % 2 == 0 else r_in
        a = i * math.pi / n - math.pi / 2
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return poly(*pts)


GLYPHS = {
    # Fundamentos
    "reinforce": [ring(8, 8, 7, 1.6), poly((8, 3), (12, 8), (8, 13), (4, 8))],
    "pulse": [circle(8, 8, 2.6), ring(8, 8, 6.8, 1.4)],
    "dodge": [line(2.5, 3, 7, 8, 2), line(7, 8, 2.5, 13, 2), line(8.5, 3, 13, 8, 2), line(13, 8, 8.5, 13, 2)],
    "divergent_fist": [rect(2, 5, 9, 12), minus(rect(6, 3, 14, 10), rect(6.5, 3.5, 13.5, 9.5))],
    # 0: Fala Amaldiçoada
    "cs_halt": [rect(4, 3, 6.5, 13), rect(9.5, 3, 12, 13)],
    "cs_blast": [circle(3, 8, 2), arc(3, 8, 6.5, 1.4, 300, 60), arc(3, 8, 10.5, 1.4, 305, 55), arc(3, 8, 14, 1.4, 310, 50)],
    "cs_plummet": [line(8, 2, 8, 12.5, 2), poly((3.5, 9.5), (12.5, 9.5), (8, 15))],
    "cs_twist": [arc(8, 8, 6, 1.6, 20, 220), arc(8, 8, 3.2, 1.4, 200, 40), circle(8, 8, 1.2)],
    "cs_sleep": [arc(8, 8, 5.5, 1.6, 40, 260), circle(11.5, 4.5, 1.4)],
    "cs_die": [star(8, 8, 7, 2.2, 4), ring(8, 8, 5.5, 1.1)],
    # 1: Projeção
    "proj_trace": [line(2, 13, 8, 5, 1.6), line(8, 5, 14, 10, 1.6), circle(14, 10, 1.8)],
    "proj_freeze": [minus(rect(2, 3, 14, 13), rect(4, 5, 12, 11)), circle(8, 8, 2)],
    "proj_blitz": [line(2, 4, 14, 4, 1.5), line(3, 8, 15, 8, 1.8), line(2, 12, 13, 12, 1.5)],
    "proj_ricochet": [line(2, 13, 13, 8, 1.6), line(13, 8, 4, 3, 1.6), poly((2, 3), (6, 2), (5, 6))],
    "proj_overdrive": [ring(8, 8, 6.5, 1.5), poly((6, 4), (12, 8), (6, 12))],
    "proj_mach": [poly((2, 8), (14, 2), (10, 8), (14, 14)), line(1, 5, 4, 5, 1.2), line(1, 11, 4, 11, 1.2)],
    # 2: Ilimitado
    "lim_blue": [circle(8, 8, 3.4), ring(8, 8, 6.8, 1.2)],
    "lim_infinity": [ring(5, 8, 3.6, 1.3), ring(11, 8, 3.6, 1.3)],
    "lim_warp": [circle(3.5, 12.5, 2), circle(12.5, 3.5, 2), line(4, 12, 12, 4, 1.4)],
    "lim_red": [circle(8, 8, 3.2), line(8, 1, 8, 4, 1.3), line(8, 12, 8, 15, 1.3), line(1, 8, 4, 8, 1.3), line(12, 8, 15, 8, 1.3)],
    "lim_max_blue": [circle(8, 8, 5), ring(8, 8, 7.2, 1.2)],
    "lim_purple": [circle(5.5, 8, 4), circle(10.5, 8, 4), star(8, 8, 6.5, 2, 4)],
    # 3: Manipulação de Sangue
    "bm_convergence": [circle(8, 8, 2.8), line(2, 2, 6, 6, 1.2), line(14, 2, 10, 6, 1.2), line(2, 14, 6, 10, 1.2), line(14, 14, 10, 10, 1.2)],
    "bm_piercing": [line(1, 8, 13, 8, 2), poly((15, 8), (10, 4.5), (10, 11.5))],
    "bm_scale": [ring(8, 8, 6.4, 1.6), poly((8, 4), (11, 8), (8, 12), (5, 8))],
    "bm_slicing": [arc(8, 8, 6.5, 1.7, 210, 30), arc(8, 8, 4, 1.5, 30, 210)],
    "bm_binding": [ring(8, 8, 6.5, 1.4), line(3, 3, 13, 13, 1.4), line(13, 3, 3, 13, 1.4)],
    "bm_supernova": [circle(8, 8, 2.4)] + [circle(8 + 5.4 * math.cos(a), 8 + 5.4 * math.sin(a), 1.4) for a in [i * math.pi / 3 for i in range(6)]],
    # 4: Boneco de Palha
    "sd_nail": [rect(4, 2, 12, 4), rect(7, 4, 9, 13), poly((7, 13), (9, 13), (8, 15))],
    "sd_volley": [rect(3, 3, 5, 13), rect(7, 2, 9, 14), rect(11, 3, 13, 13)],
    "sd_hairpin": [star(8, 8, 6.8, 2.2, 6), circle(8, 8, 2)],
    "sd_trap_nails": [poly((2, 14), (4, 5), (6, 14)), poly((6, 14), (8, 3), (10, 14)), poly((10, 14), (12, 5), (14, 14))],
    "sd_resonance": [circle(8, 5, 2.6), rect(5, 8, 11, 14), line(2, 11, 5, 11, 1.2), line(11, 11, 14, 11, 1.2)],
    "sd_grand_resonance": [circle(8, 5, 2.8), rect(5, 8, 11, 14), ring(8, 8, 7.2, 1.2)],
    # 5: Santuário
    "sh_dismantle": [line(2, 14, 14, 2, 1.8), line(4, 15, 15, 4, 1.1)],
    "sh_cleave": [line(2, 12, 12, 2, 1.7), line(2, 4, 14, 12, 1.7)],
    "sh_spiderweb": [line(8, 1, 8, 15, 1.1), line(1, 8, 15, 8, 1.1), line(3, 3, 13, 13, 1.1), line(13, 3, 3, 13, 1.1), ring(8, 8, 5.2, 1.1)],
    "sh_net": [line(2, 5, 14, 5, 1.2), line(2, 11, 14, 11, 1.2), line(5, 2, 5, 14, 1.2), line(11, 2, 11, 14, 1.2)],
    "sh_rush": [line(2, 3, 14, 9, 1.5), line(2, 8, 14, 14, 1.5), line(5, 2, 14, 6, 1.2)],
    "sh_fuga": [flame(8, 14, 12, 7.5), line(2, 10, 14, 10, 1.6), poly((15, 10), (11, 7), (11, 13))],
    # 6: Proporção
    "rat_strike": [line(2, 13, 14, 3, 2), circle(10, 6.3, 2)],
    "rat_mark": [rect(2, 7, 14, 9), rect(5.5, 4, 7, 12), rect(9.5, 4, 11, 12)],
    "rat_collapse": [poly((2, 14), (8, 2), (14, 14)), line(8, 2, 8, 14, 1.5)],
    "rat_dash": [line(2, 8, 12, 8, 2), poly((15, 8), (10, 4), (10, 12)), line(3, 4, 7, 4, 1.2)],
    "rat_guard_break": [minus(poly((8, 2), (14, 5), (12, 12), (8, 15), (4, 12), (2, 5)), line(3, 13, 13, 3, 1.8))],
    "rat_overtime_cleave": [line(2, 14, 14, 2, 2.2), star(11, 5, 4.5, 1.5, 4)],
    # 7: Construção
    "con_shot": [circle(12, 5, 2), line(3, 13, 11, 6, 1.8), line(2, 10, 6, 6, 1)],
    "con_barricade": [rect(2, 4, 14, 13), line(2, 8.5, 14, 8.5, 1.1), line(8, 4, 8, 13, 1.1)],
    "con_hidden_round": [circle(8, 8, 2.5), arc(8, 8, 6.2, 1.3, 30, 150), arc(8, 8, 6.2, 1.3, 210, 330)],
    "con_blade": [poly((2, 14), (13, 2), (15, 2), (14, 4), (4, 15)), rect(1.5, 12, 4.5, 15)],
    "con_caltrops": [poly((4, 13), (6, 7), (8, 13)), poly((8, 13), (10, 5), (12, 13)), poly((6, 9), (8, 3), (10, 9))],
    "con_piercer": [line(1, 13, 13, 3, 2.2), poly((15, 2), (10, 2.5), (13.5, 7))],
    # 8: Boogie Woogie
    "bw_clap": [rect(3, 4, 7, 13), rect(9, 4, 13, 13), star(8, 3, 3.5, 1.2, 4)],
    "bw_stone": [circle(11.5, 10.5, 3.6), circle(2.4, 12.6, 1.1), circle(3.8, 8.4, 1.1), circle(6.4, 5.2, 1.1)],
    "bw_feint": [ellipse(8, 7.5, 5, 6), circle(6, 6.5, 1.2), circle(10, 6.5, 1.2)],
    "bw_cross": [line(2, 2, 13, 13, 1.5), poly((15, 15), (10, 14.5), (14.5, 10)), line(14, 2, 3, 13, 1.5), poly((1, 15), (1.5, 10), (6, 14.5))],
    "bw_combo": [line(2, 5, 12, 5, 1.5), poly((15, 5), (11, 2.5), (11, 7.5)), line(14, 11, 4, 11, 1.5), poly((1, 11), (5, 8.5), (5, 13.5))],
    "bw_vibraslap": [ring(8, 8, 6.5, 1.4), circle(4.5, 8, 1.8), circle(11.5, 8, 1.8), line(8, 2, 8, 14, 1.2)],
    # 9: Chamas da Calamidade
    "df_ember": [flame(8, 13, 9, 6), circle(4, 5, 1.2), circle(12, 4, 1.2)],
    "df_eruption": [poly((2, 15), (6, 8), (10, 8), (14, 15)), flame(8, 8, 6.5, 5)],
    "df_geyser": [rect(5.5, 7, 10.5, 15), flame(8, 7, 6, 7)],
    "df_flame_wall": [flame(3.5, 14, 10, 4), flame(8, 14, 12, 4.5), flame(12.5, 14, 10, 4)],
    "df_pyre": [ring(8, 8, 6.6, 1.4), flame(8, 11.5, 8, 5.5)],
    "df_meteor": [circle(9.5, 9.5, 4.5), line(2, 2, 6.5, 6.5, 2), line(5, 1.5, 8, 4.5, 1.3), line(1.5, 5, 4.5, 8, 1.3)],
    # 10: Plantas da Calamidade
    "dp_roots": [line(8, 2, 8, 14, 1.8), line(8, 8, 3, 13, 1.4), line(8, 8, 13, 13, 1.4), line(8, 5, 4, 3, 1.2)],
    "dp_seeds": [ellipse(5, 6, 2.4, 3.6), ellipse(11, 10, 2.4, 3.6)],
    "dp_flower_field": [circle(8, 4, 2.3), circle(11.5, 7.5, 2.3), circle(8, 11, 2.3), circle(4.5, 7.5, 2.3), circle(8, 7.5, 1.8)],
    "dp_wooden_ball": [circle(8, 8, 5.5), line(4, 6, 12, 6, 1), line(4, 10, 12, 10, 1)],
    "dp_wooden_wall": [rect(2, 3, 5.5, 14), rect(6.2, 2, 9.8, 14), rect(10.5, 3, 14, 14)],
    "dp_solar_beam": [circle(8, 5.5, 3.5), line(8, 9, 8, 15, 2.5), line(2.5, 5.5, 4, 5.5, 1.2), line(12, 5.5, 13.5, 5.5, 1.2)],
}

PASSIVE_FRAME = ring(8, 8, 7.7, 1.2)
PASSIVES = {
    "cursed_speech": [circle(5, 8, 2), arc(5, 8, 6, 1.3, 300, 60), arc(5, 8, 9, 1.2, 305, 55)],
    "projection": [minus(rect(3.5, 4.5, 12.5, 11.5), rect(5, 6, 11, 10)), circle(8, 8, 1.4)],
    "limitless": [ring(5.5, 8, 2.8, 1.2), ring(10.5, 8, 2.8, 1.2)],
    "blood_manipulation": [circle(8, 10, 3.2), poly((8, 3.2), (5.2, 8.8), (10.8, 8.8))],
    "straw_doll": [rect(6, 3.5, 10, 5), rect(7.2, 5, 8.8, 12.5)],
    "shrine": [line(4, 12, 12, 4, 1.4), line(4, 4, 12, 12, 1.4)],
    "ratio": [rect(3.5, 7.2, 12.5, 8.8), rect(6, 4.8, 7.4, 11.2), rect(9, 4.8, 10.4, 11.2)],
    "construction": [poly((8, 3), (12.4, 5.5), (12.4, 10.5), (8, 13), (3.6, 10.5), (3.6, 5.5))],
    "boogie_woogie": [circle(4.6, 8, 1.9), circle(11.4, 8, 1.9), arc(8, 8, 4.4, 1.1, 200, 340), arc(8, 8, 4.4, 1.1, 20, 160)],
    "disaster_flames": [flame(8, 12.2, 8.2, 5.2)],
    "disaster_plants": [lambda x, y: circle(4.6, 11.4, 7)(x, y) and circle(11.4, 4.6, 7)(x, y)],
}

ITEMS = {
    "swap_stone": (0xA89A86, [circle(8, 8.6, 5.2), circle(6, 6, 2.4)]),
}

ORDER = [
    "reinforce", "pulse", "dodge", "divergent_fist",
    "cs_halt", "cs_blast", "cs_plummet", "cs_twist", "cs_sleep", "cs_die",
    "proj_trace", "proj_freeze", "proj_blitz", "proj_ricochet", "proj_overdrive", "proj_mach",
    "lim_blue", "lim_infinity", "lim_warp", "lim_red", "lim_max_blue", "lim_purple",
    "bm_convergence", "bm_piercing", "bm_scale", "bm_slicing", "bm_binding", "bm_supernova",
    "sd_nail", "sd_volley", "sd_hairpin", "sd_trap_nails", "sd_resonance", "sd_grand_resonance",
    "sh_dismantle", "sh_cleave", "sh_spiderweb", "sh_net", "sh_rush", "sh_fuga",
    "rat_strike", "rat_mark", "rat_collapse", "rat_dash", "rat_guard_break", "rat_overtime_cleave",
    "con_shot", "con_barricade", "con_hidden_round", "con_blade", "con_caltrops", "con_piercer",
    "bw_clap", "bw_stone", "bw_feint", "bw_cross", "bw_combo", "bw_vibraslap",
    "df_ember", "df_eruption", "df_geyser", "df_flame_wall", "df_pyre", "df_meteor",
    "dp_roots", "dp_seeds", "dp_flower_field", "dp_wooden_ball", "dp_wooden_wall", "dp_solar_beam",
]
FAMILY_OF = (
    ["fund"] * 4
    + ["cursed_speech"] * 6
    + ["projection"] * 6
    + ["limitless"] * 6
    + ["blood_manipulation"] * 6
    + ["straw_doll"] * 6
    + ["shrine"] * 6
    + ["ratio"] * 6
    + ["construction"] * 6
    + ["boogie_woogie"] * 6
    + ["disaster_flames"] * 6
    + ["disaster_plants"] * 6
)


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def shade(c, k):
    return tuple(max(0, min(255, round(v * k))) for v in c)


def render(shapes):
    cov = [[0.0] * SIZE for _ in range(SIZE)]
    for py in range(SIZE):
        for px in range(SIZE):
            hit = 0
            for sy in range(SS):
                for sx in range(SS):
                    x = px + (sx + 0.5) / SS
                    y = py + (sy + 0.5) / SS
                    if any(s(x, y) for s in shapes):
                        hit += 1
            cov[py][px] = hit / (SS * SS)
    return cov


def png(path, pixels):
    raw = b"".join(b"\x00" + bytes(v for p in row for v in p) for row in pixels)

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n")
        f.write(chunk(b"IHDR", struct.pack(">IIBBBBB", SIZE, SIZE, 8, 6, 0, 0, 0)))
        f.write(chunk(b"IDAT", zlib.compress(raw, 9)))
        f.write(chunk(b"IEND", b""))


def paint(base, cov):
    px = []
    for y in range(SIZE):
        row = []
        for x in range(SIZE):
            a = cov[y][x]
            if a > 0.02:
                c = shade(base, 1.22 - 0.42 * y / (SIZE - 1))
                row.append(c + (round(255 * min(1.0, a * 1.15)),))
            else:
                near = any(0 <= x + dx < SIZE and 0 <= y + dy < SIZE and cov[y + dy][x + dx] > 0.35
                           for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                row.append(OUTLINE + (220,) if near else (0, 0, 0, 0))
        px.append(row)
    return px


def main():
    os.makedirs(OUT, exist_ok=True)
    for key, fam in zip(ORDER, FAMILY_OF):
        base = rgb(FUND_COLORS[key] if fam == "fund" else FAMILY[fam])
        png(os.path.join(OUT, key + ".png"), paint(base, render(GLYPHS[key])))
    print(len(ORDER), "ícones em", OUT)
    os.makedirs(PASSIVE_OUT, exist_ok=True)
    for key, shapes in PASSIVES.items():
        base = rgb(FAMILY[key])
        png(os.path.join(PASSIVE_OUT, key + ".png"), paint(base, render([PASSIVE_FRAME] + shapes)))
    print(len(PASSIVES), "passivos em", PASSIVE_OUT)
    os.makedirs(ITEM_OUT, exist_ok=True)
    for key, (color, shapes) in ITEMS.items():
        png(os.path.join(ITEM_OUT, key + ".png"), paint(rgb(color), render(shapes)))
    print(len(ITEMS), "itens em", ITEM_OUT)


if __name__ == "__main__":
    main()
