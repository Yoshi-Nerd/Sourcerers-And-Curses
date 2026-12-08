"""Builder de geometrias GeckoLib (.geo.json formato 1.12.0) e animações (.animation.json).

Monta ossos (bones), pivôs, rotação de osso e cubos; calcula o UV por face e empacota o atlas sozinho; traz os
templates de GeoItem (arma segurada) e de armadura (hierarquia padrão de ossos do GeckoLib); valida tudo.

Convenções (iguais às do CLAUDE.md):
- Coordenadas Bedrock/GeckoLib em unidades de modelo (16 = 1 bloco), y para cima, frente = norte (-z).
- Densidade de texel uniforme: DENSITY texels por unidade em todas as faces (padrão 2, equivale a um pacote 32x).
- UV por face (nunca box UV): cada face tem o próprio retângulo no atlas, sem sobreposição.
- Sem rotação de cubo: curvas em degraus (pixel art). Rotação só de osso (pivô), nas animações e nos templates.
"""
import json
import math
import os

import numpy as np
from PIL import Image

DENSITY = 2
MAX_TEXTURE = 128
MAX_CUBES = 64
FACES = ("north", "south", "east", "west", "up", "down")
# Sombreamento fixo por face (o mesmo que o Minecraft aplica em blocos), usado na pintura e na prévia.
FACE_SHADE = {"up": 1.0, "down": 0.55, "north": 0.82, "south": 0.82, "east": 0.68, "west": 0.68}


# ---------------------------------------------------------------- modelo

class Cube:
    def __init__(self, name, x0, y0, z0, x1, y1, z1, mat, glow=None, faces=FACES):
        lo = (min(x0, x1), min(y0, y1), min(z0, z1))
        hi = (max(x0, x1), max(y0, y1), max(z0, z1))
        self.name = name
        self.lo, self.hi = lo, hi
        self.mat = mat          # função de pintura: mat(ctx) -> rgb (h, w, 3) float 0..255
        self.glow = glow        # função opcional: glow(ctx) -> alfa (h, w) 0..255
        self.faces = tuple(faces)
        self.uv = {}            # face -> (u, v, w, h) em texels

    @property
    def size(self):
        return tuple(self.hi[i] - self.lo[i] for i in range(3))

    def face_units(self, face):
        sx, sy, sz = self.size
        return {"north": (sx, sy), "south": (sx, sy), "east": (sz, sy), "west": (sz, sy),
                "up": (sx, sz), "down": (sx, sz)}[face]


class Bone:
    def __init__(self, name, pivot, parent=None, cubes=None):
        self.name = name
        self.pivot = tuple(pivot)
        self.parent = parent
        self.cubes = list(cubes or [])


class Model:
    def __init__(self, ident, kind, bones, density=DENSITY):
        assert kind in ("item", "armor", "entity", "fx")
        self.id = ident
        self.kind = kind
        self.bones = bones
        self.density = density
        self.tex_w = self.tex_h = 0

    def cubes(self):
        for b in self.bones:
            for c in b.cubes:
                yield b, c

    def bone(self, name):
        for b in self.bones:
            if b.name == name:
                return b
        return None


# ---------------------------------------------------------------- atlas

def _texels(units, d):
    return max(1, int(math.ceil(units * d - 1e-6)))


def pack(model):
    """Empacota todas as faces em prateleiras e escolhe a menor textura potência de 2 que cabe."""
    rects = []
    for _, c in model.cubes():
        for f in c.faces:
            fw, fh = c.face_units(f)
            rects.append((_texels(fw, model.density), _texels(fh, model.density), c, f))
    rects.sort(key=lambda r: (-r[1], -r[0]))
    for size in (16, 32, 64, 128, 256):
        for w, h in ((size, size // 2), (size, size), (size, size * 2)):
            placed = _shelf(rects, w, h)
            if placed is not None:
                for (u, v, rw, rh, c, f) in placed:
                    c.uv[f] = (u, v, rw, rh)
                model.tex_w, model.tex_h = w, h
                return w, h
    raise ValueError(f"{model.id}: faces não cabem em 256x512")


def _shelf(rects, w, h):
    x = y = shelf_h = 0
    out = []
    for rw, rh, c, f in rects:
        if rw > w:
            return None
        if x + rw > w:
            y += shelf_h
            x = shelf_h = 0
        if y + rh > h:
            return None
        out.append((x, y, rw, rh, c, f))
        x += rw
        shelf_h = max(shelf_h, rh)
    return out


def face_frame(cube, face):
    """Canto superior esquerdo visto de fora, direção do u e do v (vetores unitários em unidades de modelo)."""
    (x0, y0, z0), (x1, y1, z1) = cube.lo, cube.hi
    return {
        "north": ((x1, y1, z0), (-1, 0, 0), (0, -1, 0)),
        "south": ((x0, y1, z1), (1, 0, 0), (0, -1, 0)),
        "east": ((x1, y1, z1), (0, 0, -1), (0, -1, 0)),
        "west": ((x0, y1, z0), (0, 0, 1), (0, -1, 0)),
        "up": ((x0, y1, z0), (1, 0, 0), (0, 0, 1)),
        "down": ((x0, y0, z1), (1, 0, 0), (0, 0, -1)),
    }[face]



# ---------------------------------------------------------------- exportação

def _num(v):
    r = round(float(v), 4)
    return int(r) if r == int(r) else r


def geo_json(model):
    bones = []
    for b in model.bones:
        cubes = []
        for c in b.cubes:
            uv = {}
            for f in c.faces:
                u, v, w, h = c.uv[f]
                # UV por face: o GeckoLib usa o retângulo como está (sem a inversão do box UV).
                uv[f] = {"uv": [u, v], "uv_size": [w, h]}
            cubes.append({"origin": [_num(a) for a in c.lo], "size": [_num(a) for a in c.size], "uv": uv})
        entry = {"name": b.name, "pivot": [_num(a) for a in b.pivot]}
        if b.parent:
            entry["parent"] = b.parent
        if cubes:
            entry["cubes"] = cubes
        bones.append(entry)
    lo, hi = bounds(model)
    vb_w = max(abs(lo[0]), abs(hi[0]), abs(lo[2]), abs(hi[2])) * 2 / 16 + 1
    vb_h = (hi[1] - lo[1]) / 16 + 1
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.{model.id}",
                "texture_width": model.tex_w,
                "texture_height": model.tex_h,
                "visible_bounds_width": _num(math.ceil(vb_w * 2) / 2),
                "visible_bounds_height": _num(math.ceil(vb_h * 2) / 2),
                "visible_bounds_offset": [0, _num((lo[1] + hi[1]) / 32), 0],
            },
            "bones": bones,
        }],
    }


def animation_json(model, anims):
    """anims: {nome_curto: {"length": s, "loop": bool, "bones": {osso: {"rotation"|"position": [(t, [x,y,z], easing)]}}}}."""
    out = {}
    for name, a in anims.items():
        bones = {}
        for bone, chans in a["bones"].items():
            bones[bone] = {}
            for chan, keys in chans.items():
                frames = {}
                for t, vec, easing in keys:
                    k = {"vector": [_num(x) for x in vec]}
                    if easing:
                        k["easing"] = easing
                    frames[f"{float(t):.4g}" if t != int(t) else f"{int(t)}.0"] = k
                bones[bone][chan] = frames
        out[f"animation.{model.id}.{name}"] = {"loop": a.get("loop", True), "animation_length": a["length"], "bones": bones}
    return {"format_version": "1.8.0", "animations": out, "geckolib_format_version": 2}


def bounds(model):
    lo = [1e9] * 3
    hi = [-1e9] * 3
    for _, c in model.cubes():
        for i in range(3):
            lo[i] = min(lo[i], c.lo[i])
            hi[i] = max(hi[i], c.hi[i])
    return lo, hi


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def write_png(path, arr):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(arr, "RGBA").save(path, optimize=True)


# ---------------------------------------------------------------- validação

def validate(model, base, mask, anims):
    """Lista de problemas (vazia = ok). Mesmas regras que o GeoAssetsTest confere no JUnit."""
    errs = []
    n = sum(1 for _ in model.cubes())
    if n > MAX_CUBES:
        errs.append(f"{n} cubos (teto {MAX_CUBES})")
    w, h = model.tex_w, model.tex_h
    if w > MAX_TEXTURE or h > MAX_TEXTURE:
        errs.append(f"textura {w}x{h} acima de {MAX_TEXTURE}")
    if base.shape[:2] != (h, w) or mask.shape[:2] != (h, w):
        errs.append("textura/glowmask com tamanho diferente do .geo.json")
    used = np.zeros((h, w), dtype=bool)
    for _, c in model.cubes():
        for f in c.faces:
            u, v, rw, rh = c.uv[f]
            if u < 0 or v < 0 or u + rw > w or v + rh > h:
                errs.append(f"UV fora da textura: {c.name}.{f}")
                continue
            if used[v:v + rh, u:u + rw].any():
                errs.append(f"UV sobreposta: {c.name}.{f}")
            used[v:v + rh, u:u + rw] = True
            if (base[v:v + rh, u:u + rw, 3] < 255).any():
                errs.append(f"face com furo na textura base: {c.name}.{f}")
    glow_px = mask[..., 3] > 0
    if not glow_px.any():
        errs.append("glowmask vazio (o GeckoLib recusa glowmask sem nenhum pixel)")
    if (glow_px & (base[..., 3] < 255)).any():
        errs.append("pixel do glowmask fora de pixel opaco da base")
    if model.kind == "armor":
        head = model.bone("armorHead")
        if head is None or tuple(head.pivot) != (0, 24, 0):
            errs.append("armadura sem osso armorHead com pivô [0, 24, 0]")
    if "idle" not in anims:
        errs.append("falta a animação idle")
    names = {b.name for b in model.bones}
    for a in anims.values():
        for bone in a["bones"]:
            if bone not in names:
                errs.append(f"animação cita osso inexistente: {bone}")
    return errs


# ---------------------------------------------------------------- templates

# Hierarquia padrão de armadura do GeckoLib (nomes e pivôs do HumanoidModel); o GeoArmorRenderer acha os ossos
# pelo nome e copia a pose de cada parte do corpo do jogador.
ARMOR_BONES = (
    ("armorHead", (0, 24, 0)),
    ("armorBody", (0, 24, 0)),
    ("armorRightArm", (-5, 22, 0)),
    ("armorLeftArm", (5, 22, 0)),
    ("armorRightLeg", (-1.9, 12, 0)),
    ("armorLeftLeg", (1.9, 12, 0)),
    ("armorRightBoot", (-1.9, 12, 0)),
    ("armorLeftBoot", (1.9, 12, 0)),
)


def armor_model(ident, parts, extra_bones=(), density=DENSITY):
    """Template de armadura: parts = {nome_do_osso_padrão: [cubos]}; todos os 8 ossos padrão existem (vazios se
    a peça não usa), extra_bones são ossos filhos (ex.: pontas da venda) para animar."""
    bones = [Bone(name, pivot, cubes=parts.get(name, [])) for name, pivot in ARMOR_BONES]
    return Model(ident, "armor", bones + list(extra_bones), density)


def item_model(ident, cubes, extra_bones=(), density=DENSITY):
    """Template de GeoItem: osso root no pivô 0 com a peça; a pegada fica em y = 8 (centro do bloco)."""
    return Model(ident, "item", [Bone("root", (0, 0, 0), cubes=cubes)] + list(extra_bones), density)


def item_display(hand=(0, 90, 0), gui=(0, 0, -45), gui_offset=(-3.5, -3.5, 0), gui_scale=0.5, particle="minecraft:item/iron_sword",
                 fp_scale=0.7, fp_offset=(1, 2, 1), tp_scale=0.85, tp_offset=(0, 0, 1), ground_scale=0.5, ground_offset=(0, 1, 0),
                 fixed_offset=None, fixed_scale=None):
    """models/item/<id>.json de um GeoItem: builtin/entity + display de mão, GUI, chão e moldura.

    O GeckoLib desenha o modelo a partir de y = 0,51 bloco: um modelo de 16 px de altura (pegada em y = 8) fica
    centralizado no slot com gui_offset y = -8,16 * gui_scale."""
    rx, ry, rz = hand
    fo = fixed_offset if fixed_offset is not None else (gui_offset[0] + 0.5, gui_offset[1] + 0.5, 0)
    fs = fixed_scale if fixed_scale is not None else gui_scale * 1.2
    return {
        "parent": "builtin/entity",
        "gui_light": "front",
        "textures": {"particle": particle},
        "display": {
            "thirdperson_righthand": {"rotation": [rx, ry, rz], "translation": list(tp_offset), "scale": [tp_scale] * 3},
            "thirdperson_lefthand": {"rotation": [rx, -ry, -rz], "translation": list(tp_offset), "scale": [tp_scale] * 3},
            "firstperson_righthand": {"rotation": [rx, ry, rz + 20], "translation": list(fp_offset), "scale": [fp_scale] * 3},
            "firstperson_lefthand": {"rotation": [rx, -ry, -rz - 20], "translation": [-fp_offset[0], fp_offset[1], fp_offset[2]],
                                     "scale": [fp_scale] * 3},
            "ground": {"rotation": [0, 0, 0], "translation": list(ground_offset), "scale": [ground_scale] * 3},
            "gui": {"rotation": list(gui), "translation": list(gui_offset), "scale": [gui_scale] * 3},
            "fixed": {"rotation": list(gui), "translation": list(fo), "scale": [fs] * 3},
            "head": {"rotation": [0, 0, 0], "translation": [0, 8, 0], "scale": [1, 1, 1]},
        },
    }


def pulse_idle(bone, length=2.0, scale=0.04, easing="easeInOutSine"):
    """Animação base de energia pulsando: escala do osso respira em laço."""
    s0, s1 = 1.0, 1.0 + scale
    return {"length": length, "loop": True, "bones": {bone: {"scale": [
        (0.0, [s0, s0, s0], easing), (length / 2, [s1, s1, s1], easing), (length, [s0, s0, s0], easing)]}}}


def sway_idle(bone, length=2.4, rot_a=(0, 0, -7), rot_b=(3, 0, 7), easing="easeInOutSine"):
    """Animação base sutil de balanço (corrente, faixas, pontas de pano)."""
    return {"length": length, "loop": True, "bones": {bone: {"rotation": [
        (0.0, list(rot_a), easing), (length / 2, list(rot_b), easing), (length, list(rot_a), easing)]}}}
