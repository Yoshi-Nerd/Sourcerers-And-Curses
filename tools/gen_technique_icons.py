"""Gera os ícones 16×16 das técnicas (assets/sorcerers/textures/gui/technique/<key>.png).

Sem dependências: rasterização com supersampling 4×4 e PNG escrito à mão (zlib).
Cada ícone é um glifo na cor da família, com luz no topo e contorno escuro de 1 px.
Rodar da raiz do projeto:  python tools/gen_technique_icons.py
"""
import math
import os
import struct
import zlib

SIZE = 16
SS = 4
OUT = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "gui", "technique")
OUTLINE = (20, 16, 26)

FAMILY = {
    "fund": None,
    "threads": 0xD6D9E0,
    "flame": 0xFF8A3A,
    "iron": 0x9BC46A,
    "bell": 0xE8C547,
    "mirror": 0x9FE3FF,
    "ash": 0xB7A6C4,
    "wind": 0xB8F0D8,
    "thunder": 0xFF4D5E,
    "frost": 0x8FD8FF,
    "stone": 0xC9A27A,
    "roots": 0x6FCF5A,
    "form": 0xD97A9A,
    "exchange": 0xFFC85A,
    "venom": 0x9CD23A,
    "fever": 0xF0703A,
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
    """Arco de a0 a a1 graus (0 = direita, sentido horário na tela)."""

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


# ---------- glifos ----------
def flame(cx, by, h, w):
    return poly((cx, by - h), (cx + w * 0.55, by - h * 0.45), (cx + w * 0.5, by - h * 0.1), (cx, by),
                (cx - w * 0.5, by - h * 0.1), (cx - w * 0.55, by - h * 0.45))


def bell(cx, top, w, h):
    return [poly((cx - w * 0.3, top), (cx + w * 0.3, top), (cx + w * 0.5, top + h), (cx - w * 0.5, top + h)),
            circle(cx, top, w * 0.3), circle(cx, top + h + 1.1, 1.2)]


GLYPHS = {
    # fundamentos
    "reinforce": [ring(8, 8, 7, 1.6), poly((8, 3), (12, 8), (8, 13), (4, 8))],
    "pulse": [circle(8, 8, 2.6), ring(8, 8, 6.8, 1.4)],
    "dodge": [line(2.5, 3, 7, 8, 2), line(7, 8, 2.5, 13, 2), line(8.5, 3, 13, 8, 2), line(13, 8, 8.5, 13, 2)],
    "divergent_fist": [rect(2, 5, 9, 12), minus(rect(6, 3, 14, 10), rect(6.5, 3.5, 13.5, 9.5))],
    # Fios Cinzentos
    "thread_bind": [line(2, 2, 14, 14, 1.4), line(14, 2, 2, 14, 1.4), circle(8, 8, 2.4)],
    "thread_trap": [line(8, 1.5, 8, 14.5, 1.1), line(1.5, 8, 14.5, 8, 1.1), line(3, 3, 13, 13, 1.1),
                    line(13, 3, 3, 13, 1.1), ring(8, 8, 3.4, 1.1), ring(8, 8, 6.6, 1.1)],
    "thread_pull": [line(13, 3, 4, 12, 1.5), poly((2, 14), (2, 8), (8, 14)), circle(13, 3, 1.6)],
    "thread_share": [circle(3.5, 8, 2.4), circle(12.5, 8, 2.4), line(3.5, 8, 12.5, 8, 1.2), line(3.5, 6, 12.5, 10, 0.9)],
    "thread_cocoon": [minus(ellipse(8, 8, 4.8, 7), lambda x, y: int(y) % 3 == 0)],
    # Chama Votiva
    "votive_candle": [rect(5.5, 9, 10.5, 15), flame(8, 7.6, 7, 5)],
    "flame_circle": [ring(8, 8, 6.5, 1.5), flame(8, 6.5, 4.5, 3.2), flame(3.2, 12.5, 3, 2.4), flame(12.8, 12.5, 3, 2.4)],
    "votive_breath": [poly((2, 8), (14, 2.5), (11.5, 8), (14, 13.5)), circle(2.5, 8, 1.8)],
    "procession": [rect(1.5, 10, 4, 15), flame(2.75, 9.4, 3.6, 2.6), rect(6.75, 9, 9.25, 15), flame(8, 8.4, 4.2, 2.8),
                   rect(12, 10, 14.5, 15), flame(13.25, 9.4, 3.6, 2.6)],
    "pyre": [flame(8, 12.5, 12, 7), flame(3.8, 12.5, 7, 4.6), flame(12.2, 12.5, 7, 4.6), line(1.5, 13, 14.5, 15, 1.5),
             line(1.5, 15, 14.5, 13, 1.5)],
    # Sementes de Ferro
    "iron_seed": [ellipse(8, 9, 4, 5.6), line(8, 3.5, 11, 1, 1.3)],
    "iron_bloom": [circle(8, 4, 2.8), circle(12, 8, 2.8), circle(8, 12, 2.8), circle(4, 8, 2.8)],
    "iron_fist": [rect(3, 5, 13, 13), poly((3, 5), (5, 1), (7, 5)), poly((7, 5), (9, 1), (11, 5)), poly((11, 5), (13, 1.5), (13, 5))],
    "iron_thorns": [poly((1, 15), (3.5, 4), (6, 15)), poly((5, 15), (8, 1), (11, 15)), poly((10, 15), (12.5, 5), (15, 15))],
    "iron_forest": [poly((1, 15), (3.5, 6), (6, 15)), poly((5.5, 15), (8, 2), (10.5, 15)), poly((10, 15), (12.5, 6), (15, 15)),
                    rect(0.5, 14, 15.5, 15.5)],
    # Sino Fúnebre
    "funeral_toll": bell(8, 3, 11, 9),
    "echo": [circle(3.5, 8, 2.2), arc(3.5, 8, 6.5, 1.4, 300, 60), arc(3.5, 8, 10, 1.4, 305, 55), arc(3.5, 8, 13.5, 1.4, 310, 50)],
    "dirge": [circle(5, 12, 2.6), line(7.3, 12, 7.3, 2.5, 1.4), line(7.3, 2.5, 13, 4.5, 1.6), circle(12, 10.5, 2.2),
              line(14, 10.5, 14, 4.2, 1.2)],
    "double_toll": bell(4.6, 4, 6.5, 7) + bell(11.4, 4, 6.5, 7),
    "judgment_bell": bell(8, 5, 9, 7.5) + [line(1, 4, 3.5, 6, 1.2), line(15, 4, 12.5, 6, 1.2), line(0.8, 10, 3.2, 10, 1.2),
                                         line(15.2, 10, 12.8, 10, 1.2), line(8, 0.5, 8, 2, 1.2)],
    # Espelho Partido
    "mirror_reflect": [minus(poly((8, 1), (14, 8), (8, 15), (2, 8)), line(4.5, 9.5, 9.5, 4.5, 1.1))],
    "mirror_clone": [minus(rect(2, 4, 9, 14), rect(3.5, 5.5, 7.5, 12.5)), rect(7, 2, 14, 12)],
    "mirror_counter": [arc(8, 9, 6, 1.8, 180, 360), poly((14, 9), (16, 12.5), (11, 12.5)), rect(5, 13, 11, 14.5)],
    "mirror_shatter": [poly((1, 2), (7, 1), (5, 7)), poly((9, 1), (15, 3), (10, 7)), poly((2, 9), (7, 8), (4, 15)),
                       poly((9, 9), (15, 9), (12, 15)), circle(8, 8, 1.2)],
    "mirror_gallery": [rect(1, 3, 4.5, 13), rect(6.25, 2, 9.75, 14), rect(11.5, 3, 15, 13)],
    # Maré de Cinzas
    "ash_step": [ellipse(5, 10.5, 2.3, 3.6), circle(5, 5.6, 1.3), ellipse(11, 7, 2.3, 3.6), circle(11, 2.2, 1.3)],
    "ash_cloud": [circle(5, 9.5, 3.4), circle(9, 7, 4), circle(12, 10, 3), rect(4, 10, 13, 13)],
    # Investida de Cinzas: avanço em diagonal deixando cinza para trás.
    "ash_blades": [line(3, 13, 12, 4, 1.7), poly((15, 1), (9, 2.2), (13.8, 7)), circle(2.6, 13.4, 1.7), circle(5.6, 14.6, 1.1),
                   circle(1.4, 10.4, 1.0)],
    "ash_wave": [lambda x, y: abs(y - (8 + 3.2 * math.sin((x - 1) / 14 * 2 * math.pi))) <= 1.4 and 1 <= x <= 15,
                 lambda x, y: abs(y - (12.5 + 1.8 * math.sin((x - 3) / 14 * 2 * math.pi))) <= 0.8 and 2 <= x <= 14],
    "ash_storm": [arc(8, 8, 7, 1.6, 0, 250), arc(8, 8, 4.8, 1.5, 120, 20), arc(8, 8, 2.6, 1.4, 240, 140), circle(8, 8, 0.9)],
    # Vento Uivante
    "gale_burst": [circle(2.5, 8, 1.9), line(2.5, 8, 14, 2.5, 1.4), line(2.5, 8, 15, 8, 1.4), line(2.5, 8, 14, 13.5, 1.4)],
    "updraft": [line(8, 15, 8, 5, 1.7), poly((8, 1), (12.5, 6), (3.5, 6)), line(3, 15, 3, 9, 1.1), line(13, 15, 13, 9, 1.1)],
    "wind_blade": [minus(circle(7, 8.5, 6.5), circle(10, 6.5, 6))],
    "vortex": [arc(8, 8, 7.2, 1.5, 200, 90), arc(8, 8, 4.6, 1.4, 20, 270), circle(8, 8, 1.5)],
    "storm_eye": [minus(ellipse(8, 8, 7.2, 4.4), circle(8, 8, 3)), circle(8, 8, 1.5), arc(8, 8, 7.4, 1, 200, 340)],
    # Trovão Carmesim
    "spark": [poly((8, 1), (9.6, 6.4), (15, 8), (9.6, 9.6), (8, 15), (6.4, 9.6), (1, 8), (6.4, 6.4))],
    "chain_arc": [circle(2.5, 12.5, 1.9), circle(8, 3.5, 1.9), circle(13.5, 12.5, 1.9), line(2.5, 12.5, 6, 9, 1.2),
                  line(6, 9, 5, 6, 1.2), line(5, 6, 8, 3.5, 1.2), line(8, 3.5, 11, 6, 1.2), line(11, 6, 10, 9, 1.2),
                  line(10, 9, 13.5, 12.5, 1.2)],
    "flash_step": [poly((10, 1), (5, 9), (8.5, 9), (6.5, 15), (13.5, 6), (10, 6), (12.5, 1)), line(1, 4, 4.5, 4, 1.1),
                   line(1, 8, 3.5, 8, 1.1), line(1, 12, 4, 12, 1.1)],
    "lightning_rod": [rect(7, 6, 9, 15), poly((8, 1), (10.5, 6.2), (5.5, 6.2)), line(2.5, 1.5, 5, 5, 1.1),
                      line(13.5, 1.5, 11, 5, 1.1), rect(4.5, 14, 11.5, 15.5)],
    "thunderhead": [circle(5, 6, 3), circle(9, 4.5, 3.5), circle(12.2, 6.6, 2.6), rect(4, 6, 13, 8.6),
                    poly((8.4, 9.4), (5.6, 13), (8, 13), (7, 16), (11, 11.2), (8.6, 11.2), (10, 9.4))],
    # Geada Perpétua
    "ice_shard": [poly((14.5, 1.5), (11, 8.5), (2, 14.5), (7.5, 5))],
    "frost_armor": [minus(minus(poly((8, 1), (14, 3.5), (13, 10), (8, 15), (3, 10), (2, 3.5)), line(8, 4, 8, 12, 1.1)),
                          line(4.5, 7.5, 11.5, 7.5, 1.1))],
    "frozen_ground": [rect(1, 12.5, 15, 14.8), line(8, 1.5, 8, 10.5, 1.2), line(4.1, 3.75, 11.9, 8.25, 1.2),
                      line(4.1, 8.25, 11.9, 3.75, 1.2)],
    "frost_shatter": [poly((8, 1), (11, 6), (8, 8), (5, 6)), poly((12, 7.5), (15, 10.5), (11, 14.5), (9.6, 10.4)),
                      poly((4, 7.5), (6.4, 10.4), (5, 14.5), (1, 10.5)), circle(8, 11.5, 1.1)],
    "glacial_age": [line(8, 1, 8, 15, 1.5), line(1.9, 4.5, 14.1, 11.5, 1.5), line(1.9, 11.5, 14.1, 4.5, 1.5), circle(8, 8, 2.4),
                    line(6, 1.8, 8, 3.6, 1), line(10, 1.8, 8, 3.6, 1), line(6, 14.2, 8, 12.4, 1), line(10, 14.2, 8, 12.4, 1)],
    # Pedra Ancestral
    "stone_pillar": [rect(5, 7, 11, 15), poly((8, 1), (12.5, 5.6), (3.5, 5.6)), line(5, 10, 11, 10, 0.6)],
    "quake": [minus(rect(1, 9.5, 15, 15), line(4, 9.5, 7, 12.5, 1.1)), arc(8, 9.5, 4.6, 1.2, 200, 340),
              arc(8, 9.5, 7.6, 1.2, 205, 335)],
    "stone_skin": [minus(poly((8, 1), (14, 4.5), (14, 11.5), (8, 15), (2, 11.5), (2, 4.5)), ring(8, 8, 3.6, 1.1))],
    "fissure": [poly((1, 15), (5, 10.5), (4, 8), (9, 6), (8, 4), (15, 1), (10.5, 6.5), (11.5, 8.5), (6.5, 10.5), (7.5, 12.5))],
    "mountain_fall": [circle(8, 8.5, 5.2), line(4, 0.5, 4, 3, 1.1), line(8, 0.2, 8, 2.4, 1.1), line(12, 0.5, 12, 3, 1.1),
                      rect(1, 14.4, 15, 15.6)],
    # Raízes Famintas
    "sap_drain": [poly((8, 1), (12, 8.5), (4, 8.5)), circle(8, 10.5, 4.2)],
    "thorn_field": [lambda x, y: abs(y - (10.5 + 1.6 * math.sin((x - 1) / 14 * 3 * math.pi))) <= 1.1 and 1 <= x <= 15,
                    poly((3, 10), (4, 5), (5.5, 10)), poly((8, 10.5), (9.5, 4), (10.5, 11)), poly((12.5, 9.5), (14, 5.5), (14.5, 10.5))],
    "leaf_cocoon": [minus(lambda x, y: circle(3, 13, 10)(x, y) and circle(13, 3, 10)(x, y), line(3.5, 12.5, 12.5, 3.5, 0.9))],
    "strangle": [ring(8, 8, 6.8, 1.4), ring(8, 8, 3.6, 1.4), line(8, 1.2, 8, 4.8, 1.4), line(14.6, 9, 11.4, 9, 1.4)],
    "ancestral_tree": [rect(7, 9, 9, 15), circle(8, 5.6, 4.8), line(3.5, 15, 8, 12, 1.3), line(12.5, 15, 8, 12, 1.3)],
    # Forma Mutável
    "blade_arm": [rect(1, 10, 6.5, 14.5), poly((5.5, 10), (15, 1), (15, 3.5), (7.5, 14.5))],
    "deforming_touch": [rect(4, 8, 11.5, 14.5), line(4.8, 8, 4.8, 3, 1.5), line(7.1, 8, 7.1, 2, 1.5), line(9.4, 8, 9.4, 2.6, 1.5),
                        line(11.2, 9.5, 14, 6.5, 1.5)],
    "flesh_copy": [circle(5, 10, 4), ring(11, 6, 4, 1.3)],
    "absorbing_body": [circle(8, 8, 3.2), line(1, 1, 4.6, 4.6, 1.4), line(15, 1, 11.4, 4.6, 1.4), line(1, 15, 4.6, 11.4, 1.4),
                       line(15, 15, 11.4, 11.4, 1.4)],
    "soul_burst": [circle(8, 8, 2.6)] + [line(8 + 3.8 * math.cos(a), 8 + 3.8 * math.sin(a), 8 + 7.2 * math.cos(a), 8 + 7.2 * math.sin(a), 1.3)
                                         for a in [i * math.pi / 4 for i in range(8)]],
    # Troca
    "swap": [line(2, 5, 12.5, 5, 1.4), poly((15, 5), (11.5, 2), (11.5, 8)), line(14, 11, 3.5, 11, 1.4), poly((1, 11), (4.5, 8), (4.5, 14))],
    "swap_stone": [circle(11.5, 10.5, 3.6), circle(2.4, 12.6, 1.1), circle(3.8, 8.4, 1.1), circle(6.4, 5.2, 1.1)],
    "cross_swap": [line(2, 2, 12.5, 12.5, 1.4), poly((15, 15), (9.8, 14.6), (14.6, 9.8)), line(14, 2, 3.5, 12.5, 1.4),
                   poly((1, 15), (1.4, 9.8), (6.2, 14.6))],
    "feint": [minus(minus(lambda x, y: ellipse(8, 7.5, 5.2, 6.5)(x, y) and y < 13.5 or (y >= 13 and y <= 15 and 2.8 <= x <= 13.2 and int(x) % 3 != 1),
                          circle(6, 6.5, 1.3)), circle(10, 6.5, 1.3))],
    "exchange_wheel": [ring(8, 8, 6.6, 1.4), poly((8, 0.4), (10.4, 3.2), (5.6, 3.2)), poly((15.6, 8), (12.8, 10.4), (12.8, 5.6)),
                       poly((8, 15.6), (5.6, 12.8), (10.4, 12.8)), poly((0.4, 8), (3.2, 5.6), (3.2, 10.4)), circle(8, 8, 1.6)],
    # Miasma Venenoso
    "toxic_spit": [circle(11.5, 11.5, 3), circle(6.6, 6.6, 1.9), circle(3.4, 3.4, 1.2)],
    "miasma_cloud": [circle(5, 9.5, 3), circle(8.5, 7, 3.6), circle(11.6, 9.8, 2.8), rect(5, 9.5, 11.6, 12.6),
                     circle(5.5, 3.2, 1), circle(11, 2.6, 0.9)],
    "acid_blood": [lambda x, y: circle(8, 10, 4.4)(x, y) or poly((8, 1.2), (4.2, 8.4), (11.8, 8.4))(x, y)],
    "venom_burst": [circle(8, 8, 2.4)] + [circle(8 + 5.6 * math.cos(a), 8 + 5.6 * math.sin(a), 1.4)
                                         for a in [i * math.pi / 3 for i in range(6)]],
    "putrid_swamp": [ellipse(8, 11.5, 7, 3.4), circle(5, 6.4, 1.6), circle(10, 4.6, 1.2), circle(11.6, 8, 1)],
    # Febre Contagiosa
    "fever_touch": [rect(6.6, 2, 9.4, 11), circle(8, 12.2, 3.2), line(11, 4, 13.4, 4, 1), line(11, 7, 13.4, 7, 1)],
    "contagion": [circle(8, 8, 2.6), circle(2.8, 4, 1.5), circle(13.2, 4, 1.5), circle(8, 14, 1.5),
                  line(8, 8, 2.8, 4, 1), line(8, 8, 13.2, 4, 1), line(8, 8, 8, 14, 1)],
    "delirium": [arc(8, 8, 6.2, 1.2, 0, 270), arc(8, 8, 3.4, 1.2, 90, 360), circle(8, 8, 1.2)],
    "rot": [minus(circle(8, 8.4, 6), circle(12.6, 3.8, 4.2)), circle(5.4, 6, 0.9), circle(8, 11, 0.9)],
    "epidemic": [ring(8, 8, 6.8, 1.2), ring(8, 8, 3.8, 1.2), circle(8, 8, 1.4), circle(8, 1.2, 1), circle(14.8, 8, 1),
                 circle(8, 14.8, 1), circle(1.2, 8, 1)],
}

# Passivos: moldura em anel + símbolo pequeno da família (sempre ativos, sem nível).
PASSIVE_FRAME = ring(8, 8, 7.7, 1.2)
PASSIVES = {
    "grey_threads": [line(4.5, 4.5, 11.5, 11.5, 1.2), line(11.5, 4.5, 4.5, 11.5, 1.2), circle(8, 8, 1.6)],
    "votive_flame": [flame(8, 12.2, 8.2, 5.2)],
    "iron_seeds": [ellipse(8, 8.6, 3, 4.2), line(8, 4.4, 10.2, 2.8, 1.1)],
    "funeral_bell": bell(8, 4.4, 7, 5.6),
    "broken_mirror": [minus(poly((8, 3), (12.6, 8), (8, 13), (3.4, 8)), line(5.6, 9.6, 10.2, 5.4, 1))],
    "ash_tide": [circle(6, 9, 2.4), circle(9, 7.4, 2.8), circle(10.8, 9.6, 2), rect(6, 9, 11, 11.2)],
    "howling_wind": [line(3.5, 5.5, 12, 5.5, 1.2), line(3.5, 8.2, 13, 8.2, 1.2), line(3.5, 10.9, 10.5, 10.9, 1.2)],
    "crimson_thunder": [poly((9, 2.6), (5.2, 8.6), (8, 8.6), (6.6, 13.4), (11.4, 7), (8.8, 7), (10.4, 2.6))],
    "perpetual_frost": [line(8, 3, 8, 13, 1.2), line(3.7, 5.5, 12.3, 10.5, 1.2), line(3.7, 10.5, 12.3, 5.5, 1.2)],
    "ancient_stone": [poly((8, 3), (12.4, 5.5), (12.4, 10.5), (8, 13), (3.6, 10.5), (3.6, 5.5))],
    "hungry_roots": [lambda x, y: circle(4.6, 11.4, 7)(x, y) and circle(11.4, 4.6, 7)(x, y)],
    "mutable_form": [rect(5.2, 8, 10.8, 12.4), line(6, 8, 6, 4.4, 1.1), line(8, 8, 8, 3.6, 1.1), line(10, 8, 10, 4.4, 1.1)],
    "exchange": [circle(4.6, 8, 1.9), circle(11.4, 8, 1.9), arc(8, 8, 4.4, 1.1, 200, 340), arc(8, 8, 4.4, 1.1, 20, 160)],
    "venom_miasma": [lambda x, y: circle(8, 9.6, 3)(x, y) or poly((8, 3.4), (5.4, 8.6), (10.6, 8.6))(x, y)],
    "contagious_fever": [circle(8, 8, 2), circle(4.4, 5, 1.1), circle(11.6, 5, 1.1), circle(4.4, 11, 1.1), circle(11.6, 11, 1.1)],
}
PASSIVE_FAMILY = {
    "grey_threads": "threads", "votive_flame": "flame", "iron_seeds": "iron", "funeral_bell": "bell",
    "broken_mirror": "mirror", "ash_tide": "ash", "howling_wind": "wind", "crimson_thunder": "thunder",
    "perpetual_frost": "frost", "ancient_stone": "stone", "hungry_roots": "roots", "mutable_form": "form", "exchange": "exchange",
    "venom_miasma": "venom", "contagious_fever": "fever",
}
PASSIVE_OUT = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "gui", "passive")

# Itens das técnicas (só aparecem na mão/arremesso).
ITEMS = {
    "swap_stone": (0xA89A86, [circle(8, 8.6, 5.2), circle(6, 6, 2.4)]),
    "flesh_blade": (0xD97A9A, [poly((2, 14), (13.5, 1.5), (15, 1), (14.5, 2.5), (3.8, 15.2)), rect(1, 12.5, 4, 15.5)]),
}
ITEM_OUT = os.path.join("src", "main", "resources", "assets", "sorcerers", "textures", "item")

ORDER = ["reinforce", "pulse", "dodge", "divergent_fist",
         "thread_bind", "thread_trap", "thread_pull", "thread_share", "thread_cocoon",
         "votive_candle", "flame_circle", "votive_breath", "procession", "pyre",
         "iron_seed", "iron_bloom", "iron_fist", "iron_thorns", "iron_forest",
         "funeral_toll", "echo", "dirge", "double_toll", "judgment_bell",
         "mirror_reflect", "mirror_clone", "mirror_counter", "mirror_shatter", "mirror_gallery",
         "ash_step", "ash_cloud", "ash_blades", "ash_wave", "ash_storm",
         "gale_burst", "updraft", "wind_blade", "vortex", "storm_eye",
         "spark", "chain_arc", "flash_step", "lightning_rod", "thunderhead",
         "ice_shard", "frost_armor", "frozen_ground", "frost_shatter", "glacial_age",
         "stone_pillar", "quake", "stone_skin", "fissure", "mountain_fall",
         "sap_drain", "thorn_field", "leaf_cocoon", "strangle", "ancestral_tree",
         "blade_arm", "deforming_touch", "flesh_copy", "absorbing_body", "soul_burst",
         "swap", "swap_stone", "cross_swap", "feint", "exchange_wheel",
         "toxic_spit", "miasma_cloud", "acid_blood", "venom_burst", "putrid_swamp",
         "fever_touch", "contagion", "delirium", "rot", "epidemic"]
FAMILY_OF = (["fund"] * 4 + ["threads"] * 5 + ["flame"] * 5 + ["iron"] * 5 + ["bell"] * 5 + ["mirror"] * 5 + ["ash"] * 5
             + ["wind"] * 5 + ["thunder"] * 5 + ["frost"] * 5 + ["stone"] * 5 + ["roots"] * 5 + ["form"] * 5 + ["exchange"] * 5
             + ["venom"] * 5 + ["fever"] * 5)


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
                # luz em cima, sombra embaixo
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
        base = rgb(FAMILY[PASSIVE_FAMILY[key]])
        png(os.path.join(PASSIVE_OUT, key + ".png"), paint(base, render([PASSIVE_FRAME] + shapes)))
    print(len(PASSIVES), "passivos em", PASSIVE_OUT)
    os.makedirs(ITEM_OUT, exist_ok=True)
    for key, (color, shapes) in ITEMS.items():
        png(os.path.join(ITEM_OUT, key + ".png"), paint(rgb(color), render(shapes)))
    print(len(ITEMS), "itens em", ITEM_OUT)


if __name__ == "__main__":
    main()
