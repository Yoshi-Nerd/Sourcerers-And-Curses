"""Presets dos SFX do Ilimitado (Azul, Vermelho, Roxo) e do Kokusen, sintetizados do zero (sem áudio de terceiros).

Cada preset devolve uma lista de Layer (mínimo 3). Regras de desenho:
  - começa no primeiro sample (sem silêncio no início: o Minecraft já atrasa o som pelo pacote);
  - impacto sempre com camada grave (sub com queda de pitch e saturação) para pesar em qualquer fone;
  - carga termina no auge, porque o disparo/impacto vem logo depois;
  - laço (blue_loop) com duração múltipla dos períodos das LFOs e cruzamento no fim (sem clique).
Sementes fixas: rodar de novo gera o mesmo arquivo.
"""
from dataclasses import dataclass
from typing import Callable

import numpy as np

from synth_core import (Layer, bandpass, bitcrush, crackle, env_adsr, env_decay, env_swell, fit, highpass, lowpass,
                        make_seamless, mix, n_of, noise, osc, place, ramp, reverb, reverse, saturate, supersaw,
                        sweep_filter, tremolo, fm)

# Tipos de som (iguais a tools/gen_asset_pipeline.py e logic/SfxLogic.java)
UI, LIGHT, HEAVY, CAST, AMBIENT, EXPLOSION, BIG = range(7)


@dataclass
class Preset:
    sound_id: str
    group: str
    kind: int
    desc: str
    terms: list
    build: Callable  # rng -> list[Layer]
    dur: float
    post: Callable = None  # (áudio mixado, rng) -> áudio final (reverb, laço)
    loop: bool = False


def sub_boom(dur, f0, f1, tau, drive=2.5):
    """Grave de impacto: seno caindo de f0 para f1 (exponencial), queda tau e saturação."""
    return saturate(osc(ramp(dur, f0, f1, "exp")) * env_decay(dur, tau, 0.001), drive)


def crack(dur, rng, hp=2500.0, tau=0.012):
    """Estalo inicial: ruído branco curtíssimo e agudo (o 'tlac' que dá o ataque)."""
    return highpass(noise(dur, rng=rng) * env_decay(dur, tau, 0.0005), hp)


# ---------------------------------------------------------------- Azul (Ao): atração, implosão

def blue_charge(rng):
    d = 0.9
    # 1) ar sendo sugado: ruído rosa invertido, banda descendo (fora para dentro)
    air = reverse(noise(d, "pink", rng) * env_decay(d, 0.35))
    air = sweep_filter(air, "band", ramp(d, 4200, 500, "exp"), q=0.8)
    # 2) núcleo grave: seno caindo 90 -> 42 Hz, crescendo até o fim
    core = saturate(osc(ramp(d, 90, 42, "exp")) * env_swell(d, 1.6, floor=0.3), 1.8)
    # 3) brilho ciano: FM vítreo subindo, com tremolo acelerando (energia girando)
    glass = fm(ramp(d, 1100, 1700, "exp"), 1.5, 2.2, d)
    glass = tremolo(glass, ramp(d, 6, 24), 0.7) * env_adsr(d, 0.05, 0.2, 0.7, 0.12)
    # 4) 'thump' de fechamento no fim (o centro colapsando)
    thump = place(sub_boom(0.25, 120, 45, 0.06), d - 0.2, d)
    return [Layer("ar sugado", air, -3), Layer("núcleo grave", core, -4), Layer("brilho ciano", glass, -12),
            Layer("colapso", thump, -5)]


def blue_loop(rng):
    loop, xf = 2.0, 0.25
    d = loop + xf
    # LFOs em múltiplos de 0,5 Hz: fecham ciclo inteiro em 2 s.
    # 1) zumbido grave: 55 Hz + harmônicos, respirando a 1 Hz
    hum = osc(55, d) + 0.45 * osc(110, d) + 0.2 * osc(165, d, "tri")
    hum = saturate(hum * 0.7, 1.5) * (0.8 + 0.2 * osc(1.0, d))
    # 2) vento em espiral: ruído rosa com banda girando (LFO 1,5 Hz)
    wind = noise(d, "pink", rng)
    wind = sweep_filter(wind, "band", 900 + 650 * osc(1.5, d), q=0.6)
    # 3) coro vítreo: 880 e 1320,5 Hz batendo (0,5 Hz), bem baixo
    glass = osc(880, d) + osc(880.5, d) + 0.6 * osc(1320, d) + 0.6 * osc(1321, d)
    glass = glass * (0.6 + 0.4 * osc(0.5, d, phase=1.0))
    return [Layer("zumbido grave", hum, -4), Layer("vento em espiral", wind, -6), Layer("coro vítreo", glass, -17)]


# ---------------------------------------------------------------- Vermelho (Aka): repulsão

def red_charge(rng):
    d = 0.8
    # 1) rosnado: supersaw subindo 70 -> 210 Hz, distorcido e passa-baixa abrindo
    growl = supersaw(ramp(d, 70, 210, "exp"), d, voices=5, detune=0.02, rng=rng)
    growl = sweep_filter(saturate(growl, 3.0), "low", ramp(d, 400, 3200, "exp"))
    growl *= env_swell(d, 1.3, floor=0.3)
    # 2) estalos elétricos ficando densos
    sparks = highpass(crackle(d, ramp(d, 15, 220, "in"), rng, 2.5), 1800) * env_swell(d, 0.8)
    # 3) riser de ruído subindo
    riser = sweep_filter(noise(d, rng=rng), "band", ramp(d, 600, 6500, "exp"), q=0.5) * env_swell(d, 2.2)
    # 4) sub crescendo (pressão)
    sub = osc(ramp(d, 40, 62, "exp")) * env_swell(d, 1.8, floor=0.25)
    return [Layer("rosnado", growl, -3), Layer("estalos", sparks, -9), Layer("riser", riser, -10),
            Layer("sub", sub, -6)]


def _verb(tail, damp, wet, dur):
    return lambda a, rng: fit(reverb(a, tail, damp, wet, rng), dur)


def red_impact(rng):
    d = 1.7
    # 1) estalo de ataque
    hit = fit(crack(0.12, rng, 2200, 0.015), d)
    # 2) boom grave: 70 -> 30 Hz, queda longa (o 'som grave de impacto')
    boom = sub_boom(d, 70, 30, 0.45, 3.0)
    # 3) corpo da explosão: ruído marrom com passa-baixa fechando
    body = noise(d, "brown", rng) * env_decay(d, 0.28, 0.002)
    body = sweep_filter(body, "low", ramp(d, 5000, 300, "exp"))
    # 4) rasgo médio vermelho: serra distorcida curtinha caindo de pitch
    tear = saturate(osc(ramp(d, 300, 90, "exp"), shape="saw") * env_decay(d, 0.09), 3.5)
    tear = lowpass(tear, 2400)
    return [Layer("estalo", hit, -1), Layer("boom grave", boom, 0), Layer("corpo", body, -4), Layer("rasgo", tear, -6)]


# ---------------------------------------------------------------- Roxo Oco (Murasaki)

def purple_charge(rng):
    d = 1.5
    # 1) azul e vermelho convergindo: agudo descendo e grave subindo até a mesma quinta
    blue = fm(ramp(d, 1400, 660, "inout"), 2.0, 1.4, d)
    red = saturate(osc(ramp(d, 110, 330, "inout"), shape="saw"), 2.0)
    red = lowpass(red, 1800)
    conv = (blue * 0.6 + red * 0.8) * env_adsr(d, 0.08, 0.3, 0.8, 0.03)
    # 2) pulso grave acelerando (2 -> 18 Hz), coração da fusão
    pulse = tremolo(osc(ramp(d, 45, 58)), ramp(d, 2, 18, "in"), 0.85) * env_swell(d, 1.0, floor=0.3)
    pulse = saturate(pulse, 2.0)
    # 3) riser de ruído com banda subindo
    riser = sweep_filter(noise(d, "pink", rng), "band", ramp(d, 300, 5000, "exp"), q=0.7) * env_swell(d, 2.5)
    # 4) brilho em anel (ring mod) roxo
    ring = osc(ramp(d, 520, 900, "exp")) * osc(ramp(d, 700, 1240, "exp")) * env_swell(d, 1.5)
    return [Layer("convergência azul+vermelho", conv, -4), Layer("pulso grave", pulse, -4),
            Layer("riser", riser, -9), Layer("anel roxo", ring, -14)]


def purple_fire(rng):
    d = 2.6
    # 1) estalo enorme
    hit = fit(crack(0.2, rng, 1500, 0.03), d)
    # 2) boom sub: 55 -> 26 Hz, queda bem longa
    boom = sub_boom(d, 55, 26, 0.8, 3.5)
    # 3) rugido do feixe: marrom + serra grave distorcida, sustentado e caindo devagar
    roar = noise(d, "brown", rng) * 0.8 + 0.5 * supersaw(ramp(d, 82, 60, "exp"), d, 4, 0.03, rng)
    roar = sweep_filter(saturate(roar, 2.5), "low", ramp(d, 2800, 350, "exp")) * env_adsr(d, 0.01, 0.4, 0.55, 1.6)
    # 4) vazio: agudo FM descendo (o espaço sendo apagado)
    void = fm(ramp(d, 2400, 300, "exp"), 1.41, 3.0, d) * env_decay(d, 0.6, 0.02)
    return [Layer("estalo", hit, -2), Layer("boom sub", boom, 0), Layer("rugido do feixe", roar, -3),
            Layer("vazio", void, -15)]


# ---------------------------------------------------------------- Kokusen (Black Flash)

def black_flash(rng):
    d = 1.3
    # 1) chicotada: estalo seco + clique agudo de 3 kHz
    whip = fit(crack(0.06, rng, 3000, 0.006), d) + fit(osc(3000, 0.01) * env_decay(0.01, 0.003), d) * 0.6
    # 2) soco: 100 -> 38 Hz, curto e saturado (o peso do golpe)
    punch = sub_boom(d, 100, 38, 0.16, 4.0)
    # 3) rasgo negro: ruído esmagado (bitcrush) com picote rápido, a 'distorção' do espaço
    tear = bitcrush(noise(d, rng=rng), 4, 6) * env_decay(d, 0.12, 0.001)
    tear = tremolo(bandpass(tear, 400, 5000), 38, 0.8, "square")
    # 4) faíscas vermelhas: estalos rarefeitos depois do golpe
    sparks = highpass(crackle(d, ramp(d, 260, 5, "out"), rng, 2.0), 2200) * env_decay(d, 0.3, 0.001)
    # 5) cauda grave (eco no chão)
    tail = sub_boom(d, 60, 32, 0.5, 1.5)
    return [Layer("chicotada", whip, 0), Layer("soco grave", punch, 0), Layer("rasgo negro", tear, -3),
            Layer("faíscas", sparks, -11), Layer("cauda grave", tail, -8)]


PRESETS = {
    "blue_charge": Preset("limitless_blue_charge", "limitless", CAST, "Gojo: carga/implosão do Azul (sintetizado)",
                          ["Gojo Blue charge SFX", "蒼 溜め 効果音"], blue_charge, 0.9),
    "blue_loop": Preset("limitless_blue_loop", "limitless", AMBIENT, "Gojo: laço do Azul ativo (sintetizado)",
                        ["Gojo Blue loop hum SFX", "蒼 持続 効果音"], blue_loop, 2.0,
                        post=lambda a, rng: make_seamless(a, 2.0, 0.25), loop=True),
    "red_charge": Preset("limitless_red_charge", "limitless", CAST, "Gojo: carga do Vermelho (sintetizado)",
                         ["Gojo Red charge SFX", "赫 溜め 効果音"], red_charge, 0.8),
    "red_impact": Preset("limitless_red_impact", "limitless", EXPLOSION, "Gojo: impacto do Vermelho (sintetizado)",
                         ["Gojo Red impact SFX", "赫 着弾 効果音"], red_impact, 1.7,
                         post=_verb(1.4, 3000, 0.22, 1.7)),
    "purple_charge": Preset("limitless_purple_charge", "limitless", CAST, "Gojo: fusão do Roxo Oco (sintetizado)",
                            ["Hollow Purple charge SFX", "茈 溜め 効果音"], purple_charge, 1.5),
    "purple_fire": Preset("limitless_purple_fire", "limitless", EXPLOSION, "Gojo: Roxo Oco (Murasaki)",
                          ["Hollow Purple sound effect", "虚式 茈 効果音"], purple_fire, 2.6,
                          post=_verb(2.0, 2500, 0.28, 2.6)),
    "black_flash": Preset("black_flash", "general", BIG, "Black Flash (Kokusen), o som icônico",
                          ["JJK Black Flash SFX", "黒閃 効果音"], black_flash, 1.3,
                          post=_verb(0.9, 3500, 0.18, 1.3)),
}


# Lote 2 (famílias): presets_families.py, um timbre por família.
from presets_families import family_presets  # noqa: E402

PRESETS.update(family_presets())


def render(name, seed=None):
    """Renderiza um preset: (áudio final, camadas). Semente fixa por nome, salvo se 'seed' for dado."""
    p = PRESETS[name]
    rng = np.random.default_rng(seed if seed is not None else sum(map(ord, name)))
    layers = p.build(rng)
    audio = mix(layers)
    if p.post:
        audio = p.post(audio, rng)
    return audio, layers
