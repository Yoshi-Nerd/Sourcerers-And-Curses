#!/usr/bin/env python3
"""Exporta os presets de presets_jjk.py para o mod (modelos GeckoLib de itens e armaduras).

Uso (da raiz do projeto):
  python tools/asset_producer/export_minecraft.py                    # todos os presets
  python tools/asset_producer/export_minecraft.py inverted_spear     # só os nomeados
  python tools/asset_producer/export_minecraft.py --preview pasta    # prévias em outra pasta
  python tools/asset_producer/export_minecraft.py --check            # só valida, não grava nada
  python tools/asset_producer/export_minecraft.py --list

Por preset grava (tipo = item | armor):
  assets/sorcerers/geo/<tipo>/<id>.geo.json            UV por face, densidade fixa de texel
  assets/sorcerers/animations/<tipo>/<id>.animation.json   animation.<id>.idle em laço, com easing
  assets/sorcerers/textures/<tipo>/<id>.png            textura base (RGBA) do modelo
  assets/sorcerers/textures/<tipo>/<id>_glowmask.png   camada emissiva do AutoGlowingGeoLayer (fundo transparente)
  assets/sorcerers/models/item/<id>.json               builtin/entity (item 3D) ou ícone 2D (armadura)
  assets/sorcerers/textures/item/<id>.png              ícone 16x16 de inventário (só armadura; item 3D usa o modelo)
  tools/asset_producer/previews/<id>_preview.png       prévia ampliada (frente, 3/4, lateral, textura, glowmask)
Valida tudo antes de gravar (UV dentro e sem sobreposição, glowmask do mesmo tamanho e só sobre pixel opaco,
ossos de armadura, teto de cubos/textura) e confere se o id está em logic/GeoAssets.java (lista lida pelo Java).
Módulos: geckolib_builder.py (geometria, UV, animação, validação) e pixel_art_core.py (pintura com hue-shift,
contorno, materiais, glowmask e prévia). Dependências: numpy, Pillow.
"""
import argparse
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import numpy as np  # noqa: E402
from PIL import Image  # noqa: E402

import geckolib_builder as gb  # noqa: E402
import pixel_art_core as px  # noqa: E402
from presets_fx import FX_PRESETS  # noqa: E402
from presets_jjk import PRESETS  # noqa: E402

PRESETS = {**PRESETS, **FX_PRESETS}

ROOT = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "sorcerers")
GEO_ASSETS_JAVA = os.path.join(ROOT, "src", "main", "java", "com", "sorcerersandcurses", "logic", "GeoAssets.java")
ASSET_CATALOG_JAVA = os.path.join(ROOT, "src", "main", "java", "com", "sorcerersandcurses", "logic", "AssetCatalog.java")
PREVIEWS = os.path.join(HERE, "previews")


def paths(model):
    k, i = model.kind, model.id
    if k == "fx":
        # Efeitos de técnica (GeoFxEntity): caminhos de AssetCatalog.MODELS, sem item nem ícone.
        return {
            "geo": os.path.join(ASSETS, "geo", f"{i}.geo.json"),
            "anim": os.path.join(ASSETS, "animations", f"{i}.animation.json"),
            "tex": os.path.join(ASSETS, "textures", "fx", f"{i}.png"),
            "glow": os.path.join(ASSETS, "textures", "fx", f"{i}_glowmask.png"),
            "item_model": None,
            "icon": None,
        }
    return {
        "geo": os.path.join(ASSETS, "geo", k, f"{i}.geo.json"),
        "anim": os.path.join(ASSETS, "animations", k, f"{i}.animation.json"),
        "tex": os.path.join(ASSETS, "textures", k, f"{i}.png"),
        "glow": os.path.join(ASSETS, "textures", k, f"{i}_glowmask.png"),
        "item_model": os.path.join(ASSETS, "models", "item", f"{i}.json"),
        "icon": os.path.join(ASSETS, "textures", "item", f"{i}.png"),
    }


def build(name):
    p = PRESETS[name]()
    model = p["model"]
    gb.pack(model)
    base, mask = px.paint(model)
    return p, model, base, mask


def export(name, preview_dir, check_only):
    p, model, base, mask = build(name)
    errs = gb.validate(model, base, mask, p["anims"])
    cubes = sum(1 for _ in model.cubes())
    glow_px = int((mask[..., 3] > 0).sum())
    print(f"[{name}] {model.kind}: {cubes} cubos, textura {model.tex_w}x{model.tex_h}, {glow_px} texels emissivos")
    if errs:
        for e in errs:
            print(f"  ERRO: {e}")
        return False
    java_path = ASSET_CATALOG_JAVA if model.kind == "fx" else GEO_ASSETS_JAVA
    java = open(java_path, encoding="utf-8").read() if os.path.exists(java_path) else ""
    if f'"{name}"' not in java:
        print(f"  AVISO: \"{name}\" não está em logic/GeoAssets.java (o GeoAssetsTest não vai conferir este asset)")
    if p.get("icon") and model.kind == "item":
        print("  ERRO: item 3D não tem ícone 2D (textures/item/<id>.png já é a textura do modelo)")
        return False
    if check_only:
        return True
    out = paths(model)
    gb.write_json(out["geo"], gb.geo_json(model))
    gb.write_json(out["anim"], gb.animation_json(model, p["anims"]))
    gb.write_png(out["tex"], base)
    gb.write_png(out["glow"], mask)
    if out["item_model"] and p.get("item_model"):
        gb.write_json(out["item_model"], p["item_model"])
    if p.get("icon"):
        gb.write_png(out["icon"], p["icon"]())
    # Confere o que foi gravado (lido de volta do disco).
    with Image.open(out["tex"]) as t, Image.open(out["glow"]) as g:
        assert t.size == g.size == (model.tex_w, model.tex_h), "tamanho gravado diverge"
        assert np.asarray(g.convert("RGBA"))[..., 3].any(), "glowmask gravado vazio"
    extra = []
    if p.get("preview_extra"):
        dummy_model = gb.Model("preview_extra", "entity", [gb.Bone("x", (0, 0, 0), cubes=p["preview_extra"])])
        gb.pack(dummy_model)
        dt, _ = px.paint(dummy_model)
        extra = [(c, dt, None) for _, c in dummy_model.cubes()]
    prev = os.path.join(preview_dir, f"{name}_preview.png")
    px.preview_sheet(model, base, mask, prev, p["title"], extra)
    for key in ("geo", "anim", "tex", "glow", "item_model"):
        if out[key]:
            print("  " + os.path.relpath(out[key], ROOT))
    if p.get("icon"):
        print("  " + os.path.relpath(out["icon"], ROOT))
    print("  prévia: " + os.path.relpath(prev, ROOT))
    return True


def main():
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("names", nargs="*")
    ap.add_argument("--preview", default=PREVIEWS)
    ap.add_argument("--check", action="store_true")
    ap.add_argument("--list", action="store_true")
    a = ap.parse_args()
    if a.list:
        for n in PRESETS:
            print(n)
        return 0
    names = a.names or list(PRESETS)
    bad = [n for n in names if n not in PRESETS]
    if bad:
        print("preset desconhecido: " + ", ".join(bad))
        return 2
    ok = all([export(n, a.preview, a.check) for n in names])
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
