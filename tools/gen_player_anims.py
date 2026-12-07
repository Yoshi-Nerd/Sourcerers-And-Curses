"""Gera assets/sorcerers/player_animations/sorcerers.animation.json (Fase 6B, Etapa 3).

Formato Bedrock/GeckoLib lido pelo Player Animation Library. Rotacoes em graus, mesma convencao do
ModelPart do Minecraft (X negativo ergue o braco para frente; Z positivo abre o braco direito).
O tick de impacto de cada animacao tem de bater com logic/AnimTiming.java (AnimTimingTest confere).
Uso: python tools/gen_player_anims.py
"""
import json
import os

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'sorcerers',
                   'player_animations', 'sorcerers.animation.json')
Z = [0, 0, 0]


def bone(frames):
    return {"rotation": {f"{t:g}": v for t, v in frames}}


def anim(length, bones, loop=False):
    a = {"animation_length": length}
    if loop:
        a["loop"] = True
    a["bones"] = {k: bone(v) for k, v in bones.items()}
    return a


def pose_hold(length, impact, hold_until, poses):
    """Sai do repouso, chega na pose no impacto, segura e volta."""
    return anim(length, {b: [(0, Z), (impact, p), (hold_until, p), (length, Z)] for b, p in poses.items()})


A = {}
A["cast"] = anim(0.5, {
    "right_arm": [(0, Z), (0.1, [-95, -12, 0]), (0.3, [-90, -10, 0]), (0.5, Z)],
    "body": [(0, Z), (0.1, [0, -12, 0]), (0.5, Z)]})
A["seal"] = pose_hold(0.6, 0.1, 0.45, {
    "right_arm": [-80, -36, 8], "left_arm": [-80, 36, -8], "head": [12, 0, 0]})
A["charge"] = anim(0.7, {
    "right_arm": [(0, Z), (0.15, [35, 20, 12]), (0.45, [40, 22, 14]), (0.5, [-95, 0, 0]), (0.7, Z)],
    "left_arm": [(0, Z), (0.15, [-45, 15, -10]), (0.45, [-48, 15, -10]), (0.5, [10, 0, 0]), (0.7, Z)],
    "body": [(0, Z), (0.15, [0, 18, 0]), (0.45, [0, 20, 0]), (0.5, [0, -15, 0]), (0.7, Z)]})
A["domain"] = anim(1.6, {
    "right_arm": [(0, Z), (0.2, [-112, -32, 6]), (1.3, [-114, -30, 6]), (1.6, Z)],
    "left_arm": [(0, Z), (0.2, [-112, 32, -6]), (1.3, [-114, 30, -6]), (1.6, Z)],
    "head": [(0, Z), (0.2, [-6, 0, 0]), (1.3, [-6, 0, 0]), (1.6, Z)]})
A["hit"] = anim(0.4, {
    "body": [(0, Z), (0.05, [-14, 0, 0]), (0.4, Z)],
    "head": [(0, Z), (0.05, [-18, 0, 0]), (0.4, Z)],
    "right_arm": [(0, Z), (0.05, [-30, 0, 25]), (0.4, Z)],
    "left_arm": [(0, Z), (0.05, [-30, 0, -25]), (0.4, Z)]})
A["hit_l"] = anim(0.4, {
    "body": [(0, Z), (0.05, [-6, -22, -12]), (0.4, Z)],
    "head": [(0, Z), (0.05, [-8, -25, -10]), (0.4, Z)],
    "left_arm": [(0, Z), (0.05, [-40, 0, -35]), (0.4, Z)],
    "right_arm": [(0, Z), (0.05, [-15, 0, 20]), (0.4, Z)]})
A["hit_r"] = anim(0.4, {
    "body": [(0, Z), (0.05, [-6, 22, 12]), (0.4, Z)],
    "head": [(0, Z), (0.05, [-8, 25, 10]), (0.4, Z)],
    "right_arm": [(0, Z), (0.05, [-40, 0, 35]), (0.4, Z)],
    "left_arm": [(0, Z), (0.05, [-15, 0, -20]), (0.4, Z)]})
A["dodge"] = anim(0.4, {
    "body": [(0, Z), (0.08, [10, 0, 18]), (0.4, Z)],
    "right_arm": [(0, Z), (0.08, [30, 0, 20]), (0.4, Z)],
    "left_arm": [(0, Z), (0.08, [30, 0, -20]), (0.4, Z)]})
A["victory"] = anim(1.2, {
    "right_arm": [(0, Z), (0.3, [-170, 0, -10]), (0.9, [-168, 0, -10]), (1.2, Z)],
    "left_arm": [(0, Z), (0.3, [0, 0, -15]), (0.9, [0, 0, -15]), (1.2, Z)],
    "head": [(0, Z), (0.3, [-10, 0, 0]), (0.9, [-10, 0, 0]), (1.2, Z)]})
A["jab_l"] = anim(0.3, {
    "left_arm": [(0, Z), (0.1, [-90, 10, 0]), (0.3, Z)],
    "body": [(0, Z), (0.1, [0, 12, 0]), (0.3, Z)]})
A["jab_r"] = anim(0.3, {
    "right_arm": [(0, Z), (0.1, [-90, -10, 0]), (0.3, Z)],
    "body": [(0, Z), (0.1, [0, -12, 0]), (0.3, Z)]})
A["hook"] = anim(0.4, {
    "right_arm": [(0, [-80, 40, 0]), (0.15, [-85, -40, 0]), (0.4, Z)],
    "body": [(0, [0, 20, 0]), (0.15, [0, -25, 0]), (0.4, Z)]})
A["combo_heavy"] = anim(0.45, {
    "right_arm": [(0, [20, 10, 0]), (0.2, [-110, -5, 0]), (0.45, Z)],
    "body": [(0, Z), (0.2, [8, -15, 0]), (0.45, Z)]})
A["finisher"] = anim(0.6, {
    "right_arm": [(0, [30, 0, 0]), (0.25, [-100, -8, 0]), (0.4, [-100, -8, 0]), (0.6, Z)],
    "left_arm": [(0, [30, 0, 0]), (0.25, [-100, 8, 0]), (0.4, [-100, 8, 0]), (0.6, Z)],
    "body": [(0, Z), (0.25, [10, 0, 0]), (0.6, Z)]})

# Selos por familia inata (impacto em 0,1 s, segura ate 0,45 s).
SEALS = {
    "cursed_speech": {"right_arm": [-125, -40, 10], "left_arm": [0, 0, -5], "head": [-5, 0, 0]},
    "projection": {"right_arm": [-95, -25, 20], "left_arm": [-95, 25, -20]},
    "limitless": {"right_arm": [-100, -15, 0], "left_arm": [-20, 0, -10], "head": [5, 0, 0]},
    "blood_manipulation": {"right_arm": [-75, -45, 0], "left_arm": [-75, 45, 0], "head": [15, 0, 0]},
    "straw_doll": {"right_arm": [-75, -5, 0], "left_arm": [-80, 20, 0]},
    "shrine": {"right_arm": [-110, -30, 10], "left_arm": [-60, 45, 0], "head": [10, 0, 0]},
    "ratio": {"left_arm": [-90, 15, 0], "right_arm": [10, 0, 15], "body": [0, 15, 0]},
    "construction": {"right_arm": [-70, -20, 0], "left_arm": [-70, 20, 0], "head": [20, 0, 0]},
    "boogie_woogie": {"right_arm": [-90, -22, 0], "left_arm": [-90, 22, 0]},
    "disaster_flames": {"right_arm": [-95, -5, 0], "left_arm": [15, 0, -10], "body": [10, 0, 0]},
    "disaster_plants": {"right_arm": [-35, 0, 35], "left_arm": [-35, 0, -35], "head": [25, 0, 0]},
}
for fam, poses in SEALS.items():
    a = pose_hold(0.6, 0.1, 0.45, poses)
    if fam == "straw_doll":  # martelo sobe antes de bater
        a["bones"]["right_arm"]["rotation"]["0.05"] = [-170, 0, -10]
    if fam == "boogie_woogie":  # bracos abertos antes da palma
        a["bones"]["right_arm"]["rotation"]["0.04"] = [-85, 30, 0]
        a["bones"]["left_arm"]["rotation"]["0.04"] = [-85, -30, 0]
    for b in a["bones"].values():
        b["rotation"] = dict(sorted(b["rotation"].items(), key=lambda kv: float(kv[0])))
    A["seal_" + fam] = a

# Lacos (guarda, concentracao e Tecnica Reversa).
A["block"] = anim(1.6, {
    "right_arm": [(0, [-110, -35, 16]), (0.8, [-114, -35, 16]), (1.6, [-110, -35, 16])],
    "left_arm": [(0, [-118, 35, -16]), (0.8, [-114, 35, -16]), (1.6, [-118, 35, -16])],
    "head": [(0, [14, 0, 0]), (1.6, [14, 0, 0])]}, loop=True)
A["meditate"] = anim(2.0, {
    "right_arm": [(0, [-50, -35, 0]), (1.0, [-54, -35, 0]), (2.0, [-50, -35, 0])],
    "left_arm": [(0, [-50, 35, 0]), (1.0, [-54, 35, 0]), (2.0, [-50, 35, 0])],
    "head": [(0, [20, 0, 0]), (1.0, [24, 0, 0]), (2.0, [20, 0, 0])],
    "body": [(0, [4, 0, 0]), (1.0, [6, 0, 0]), (2.0, [4, 0, 0])]}, loop=True)
A["reverse"] = anim(1.4, {
    "right_arm": [(0, [-70, -50, 0]), (0.7, [-74, -50, 0]), (1.4, [-70, -50, 0])],
    "left_arm": [(0, [-10, 0, -15]), (0.7, [-14, 0, -18]), (1.4, [-10, 0, -15])],
    "head": [(0, [10, 0, 0]), (1.4, [10, 0, 0])]}, loop=True)

with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
    json.dump({"format_version": "1.8.0", "animations": A}, f, indent='\t')
    f.write('\n')
print(len(A), 'animacoes ->', os.path.normpath(OUT))
