"""Presets dos SFX das famílias (Fase 6B, lote 2): sons gerais, Fala, Projeção, Ilimitado (Infinito, Azul,
Vermelho), Sangue, Boneco de Palha, Santuário, Proporção, Construção, Boogie Woogie, Chamas e Plantas.

Tudo sintetizado do zero (osciladores, ruído, filtros e envelopes de synth_core); nenhum áudio de terceiros.
Um timbre por família, para o ouvido reconhecer a técnica sem ver:
  Fala      = formantes vocais com eco         Projeção  = obturador e vidro
  Ilimitado = FM vítreo e zumbido grave        Sangue    = líquido grave (bolhas, respingo)
  Boneco    = madeira e metal (martelo/prego)  Santuário = lâminas agudas e fogo
  Proporção = corte seco e preciso             Construção = metal mecânico (revólver)
  Boogie    = palma e deslocamento de ar       Chamas    = fogo, rocha e lava
  Plantas   = madeira rangendo, folhas e vento
Mesmas regras de presets_jjk.py: >= 3 camadas, sem silêncio inicial, impacto com sub grave, carga termina no
auge, laço fechando sem emenda. Sementes fixas pelo nome do preset.
"""
import numpy as np

from synth_core import (Layer, bandpass, bitcrush, crackle, n_of, env_adsr, env_decay, env_swell, fit, fm, highpass,
                        lowpass, make_seamless, noise, osc, place, ramp, reverb, reverse, saturate, supersaw,
                        sweep_filter, tremolo)

UI, LIGHT, HEAVY, CAST, AMBIENT, EXPLOSION, BIG = range(7)


def sub_boom(dur, f0, f1, tau, drive=2.5):
    return saturate(osc(ramp(dur, f0, f1, "exp")) * env_decay(dur, tau, 0.001), drive)


def crack(dur, rng, hp=2500.0, tau=0.012):
    return highpass(noise(dur, rng=rng) * env_decay(dur, tau, 0.0005), hp)


def whoosh(dur, rng, f0, f1, q=0.7, color="pink"):
    """Deslocamento de ar: ruído com banda varrendo e envelope em sino."""
    x = sweep_filter(noise(dur, color, rng), "band", ramp(dur, f0, f1, "exp"), q=q)
    return x * env_adsr(dur, dur * 0.35, dur * 0.2, 0.6, dur * 0.4)


def formant(dur, f0, formants, rng, vib=5.0):
    """Voz sintética: pulso glotal (serra) passando por bandas de formante."""
    pitch = f0 * (1 + 0.015 * osc(vib, dur))
    src = osc(pitch, shape="saw") + 0.05 * noise(dur, rng=rng)
    out = np.zeros_like(src)
    for lo, hi, g in formants:
        out += bandpass(src, lo, hi) * g
    return out


def echo(x, delay, fb, taps=4):
    """Eco simples: cópias atrasadas e mais baixas (a voz amaldiçoada que ressoa)."""
    n = int(delay * 44100)
    out = np.concatenate([x, np.zeros(n * taps)])
    for k in range(1, taps + 1):
        out[n * k:n * k + len(x)] += x * (fb ** k)
    return out


def metal(dur, f, tau, rng, partials=(1.0, 2.76, 5.40, 8.93)):
    """Batida metálica: parciais inarmônicos com queda (prego, revólver, lâmina)."""
    out = np.zeros(n_of(dur))
    for k, p in enumerate(partials):
        out += osc(f * p, dur, phase=rng.uniform(0, 6.28)) * env_decay(dur, tau / (1 + 0.6 * k), 0.0005) / (1 + k)
    return out


def wood(dur, f, tau, rng):
    """Batida de madeira: ruído em banda estreita e seno curto."""
    knock = bandpass(noise(dur, rng=rng), f * 0.8, f * 1.6) * env_decay(dur, tau, 0.0005)
    body = osc(ramp(dur, f * 0.6, f * 0.45, "exp")) * env_decay(dur, tau * 1.5, 0.0005)
    return knock + body * 0.6


def fire(dur, rng, density=60.0, cutoff=3500.0):
    """Fogo: ruído marrom com crepitação."""
    roar = lowpass(noise(dur, "brown", rng), cutoff) * (0.75 + 0.25 * osc(3.3, dur))
    pops = highpass(crackle(dur, density, rng, 2.0), 1500)
    return roar + pops * 0.5


def bubbles(dur, rng, rate=18.0, f_lo=180.0, f_hi=700.0):
    """Bolhas de líquido: senos curtos com pitch subindo, em instantes aleatórios."""
    out = np.zeros(n_of(dur))
    count = max(1, int(dur * rate))
    for _ in range(count):
        at = rng.uniform(0, max(0.0, dur - 0.06))
        f = rng.uniform(f_lo, f_hi)
        b = osc(ramp(0.05, f, f * 1.8, "exp")) * env_decay(0.05, 0.012, 0.001)
        out += place(b, at, dur) * rng.uniform(0.4, 1.0)
    return out


def _verb(tail, damp, wet, dur):
    return lambda a, rng: fit(reverb(a, tail, damp, wet, rng), dur)


def _loop(loop, xf):
    return lambda a, rng: make_seamless(a, loop, xf)


# ================================================================ gerais

def ce_activate(rng):
    d = 0.7
    swell = sweep_filter(noise(d, "pink", rng), "band", ramp(d, 400, 2600, "exp"), q=0.6) * env_swell(d, 1.6, floor=0.2)
    hum = saturate(supersaw(ramp(d, 82, 110, "exp"), d, 5, 0.015, rng), 1.6)
    hum = lowpass(hum, 1400) * env_adsr(d, 0.05, 0.2, 0.8, 0.15)
    glint = fm(ramp(d, 900, 1500, "exp"), 2.0, 1.6, d) * env_adsr(d, 0.2, 0.2, 0.5, 0.2)
    sub = osc(ramp(d, 45, 60)) * env_swell(d, 1.2, floor=0.3)
    return [Layer("ar subindo", swell, -4), Layer("zumbido azul", hum, -5), Layer("brilho", glint, -15),
            Layer("sub", sub, -7)]


def ce_hit_light(rng):
    d = 0.35
    hit = fit(crack(0.05, rng, 2000, 0.008), d)
    thud = sub_boom(d, 140, 60, 0.05, 2.0)
    zap = bandpass(noise(d, rng=rng), 900, 4000) * env_decay(d, 0.04)
    return [Layer("estalo", hit, -3), Layer("baque grave", thud, 0), Layer("faísca", zap, -9)]


def ce_hit_heavy(rng):
    d = 0.8
    hit = fit(crack(0.09, rng, 1800, 0.014), d)
    boom = sub_boom(d, 95, 34, 0.22, 3.2)
    body = sweep_filter(noise(d, "brown", rng) * env_decay(d, 0.16), "low", ramp(d, 4200, 300, "exp"))
    ring = fm(ramp(d, 700, 420, "exp"), 1.5, 2.0, d) * env_decay(d, 0.12)
    return [Layer("estalo", hit, -2), Layer("boom grave", boom, 0), Layer("corpo", body, -5),
            Layer("anel de energia", ring, -13)]


def ui_unlock_node(rng):
    d = 0.55
    notes = np.zeros(n_of(d))
    for k, f in enumerate((659.25, 987.77, 1318.5)):
        notes += place(fm(f, 1.0, 0.8, 0.35) * env_decay(0.35, 0.14, 0.002), k * 0.06, d)
    shimmer = highpass(noise(d, rng=rng), 6000) * env_adsr(d, 0.08, 0.1, 0.3, 0.3)
    low = osc(329.6, d, "tri") * env_decay(d, 0.18, 0.003)
    return [Layer("arpejo", notes, -2), Layer("brilho", shimmer, -20), Layer("base", low, -10)]


def ui_select_skill(rng):
    d = 0.12
    click = fit(crack(0.02, rng, 3000, 0.003), d)
    tone = osc(ramp(d, 1200, 900, "exp"), shape="tri") * env_decay(d, 0.03, 0.001)
    thump = osc(ramp(d, 220, 160)) * env_decay(d, 0.025, 0.001)
    return [Layer("clique", click, -6), Layer("tom", tone, -3), Layer("corpo", thump, -8)]


# ================================================================ Fala Amaldiçoada

VOICE_A = [(600, 1100, 1.0), (1000, 1500, 0.6), (2300, 2900, 0.3)]


def speech_cast_echo(rng):
    d = 0.9
    voice = formant(0.35, 110, VOICE_A, rng) * env_adsr(0.35, 0.02, 0.08, 0.7, 0.15)
    voice = fit(echo(voice, 0.11, 0.55, 4), d)
    low = fit(echo(formant(0.35, 55, VOICE_A, rng) * env_decay(0.35, 0.15), 0.11, 0.5, 4), d)
    air = sweep_filter(noise(d, "pink", rng), "band", ramp(d, 2500, 700, "exp"), q=0.8) * env_decay(d, 0.3)
    return [Layer("voz", voice, -2), Layer("oitava grave", low, -7), Layer("sopro", air, -12)]


def speech_impact_stun(rng):
    d = 1.0
    shock = saturate(formant(0.5, 82, VOICE_A, rng) * env_decay(0.5, 0.18), 3.0)
    shock = fit(echo(shock, 0.09, 0.45, 3), d)
    boom = sub_boom(d, 90, 32, 0.3, 3.0)
    ring = tremolo(fm(ramp(d, 520, 380, "exp"), 1.01, 3.0, d), 22, 0.6) * env_decay(d, 0.4)
    hit = fit(crack(0.07, rng, 1600, 0.012), d)
    return [Layer("onda sonora", shock, -1), Layer("boom grave", boom, 0), Layer("zumbido", ring, -12),
            Layer("estalo", hit, -6)]


def speech_throat_recoil(rng):
    d = 0.45
    cough = bandpass(noise(d, rng=rng), 300, 2400) * (env_decay(d, 0.05) + place(env_decay(0.2, 0.05), 0.16, d))
    rasp = saturate(formant(d, 95, VOICE_A, rng), 4.0) * env_decay(d, 0.12)
    gurgle = bubbles(d, rng, 25, 120, 360) * env_decay(d, 0.2)
    return [Layer("tosse", cough, -2), Layer("voz rouca", rasp, -6), Layer("sangue na garganta", gurgle, -12)]


# ================================================================ Projeção

def projection_dash(rng):
    d = 0.5
    shutter = np.zeros(n_of(d))
    for k in range(8):  # obturador de câmera: 24 qps (um clique a cada ~42 ms)
        shutter += place(crack(0.02, rng, 3500, 0.003), k * 0.042, d) * (1 - k * 0.07)
    air = whoosh(d, rng, 400, 4000, 0.6)
    film = tremolo(bandpass(noise(d, rng=rng), 800, 3000), 24, 0.9, "square") * env_decay(d, 0.25)
    return [Layer("obturador", shutter, -3), Layer("ar cortado", air, -4), Layer("rolo de filme", film, -10)]


def projection_freeze_glass(rng):
    d = 0.6
    glass = metal(d, 1900, 0.25, rng, (1.0, 2.32, 4.25, 6.63)) * 1.0
    snap = fit(crack(0.03, rng, 4000, 0.004), d)
    hum = fm(1200, 3.0, 0.5, d) * env_adsr(d, 0.01, 0.1, 0.4, 0.3)
    return [Layer("vidro", glass, -2), Layer("estalo", snap, -5), Layer("quadro preso", hum, -16)]


def projection_shatter(rng):
    d = 0.9
    shards = np.zeros(n_of(d))
    for _ in range(24):
        at = rng.uniform(0.0, 0.35)
        shards += place(metal(0.2, rng.uniform(2500, 6000), 0.05, rng, (1.0, 2.4, 3.9)), at, d) * rng.uniform(0.3, 1)
    burst = highpass(noise(d, rng=rng), 2500) * env_decay(d, 0.09)
    boom = sub_boom(d, 120, 45, 0.12, 2.5)
    return [Layer("cacos", shards, -3), Layer("estouro", burst, -4), Layer("sub", boom, -2)]


# ================================================================ Ilimitado

def limitless_infinity_hum(rng):
    loop, xf = 2.0, 0.25
    d = loop + xf
    hum = osc(73.4, d) + 0.4 * osc(146.8, d) + 0.15 * osc(220.2, d, "tri")
    hum = hum * (0.85 + 0.15 * osc(0.5, d))
    glass = (osc(1174.7, d) + osc(1175.2, d)) * (0.5 + 0.5 * osc(1.0, d, phase=0.5))
    air = sweep_filter(noise(d, "pink", rng), "band", 1400 + 500 * osc(0.5, d), q=0.9)
    return [Layer("zumbido grave", hum, -3), Layer("vidro batendo", glass, -18), Layer("ar parado", air, -14)]


def limitless_blue_pull(rng):
    d = 0.8
    suck = reverse(sweep_filter(noise(d, "pink", rng), "band", ramp(d, 600, 5000, "exp"), q=0.7) * env_decay(d, 0.3))
    core = osc(ramp(d, 110, 48, "exp")) * env_swell(d, 1.4, floor=0.35)
    glass = fm(ramp(d, 1600, 900, "exp"), 1.5, 2.0, d) * env_adsr(d, 0.04, 0.2, 0.6, 0.2)
    return [Layer("ar sugado", suck, -3), Layer("núcleo", saturate(core, 1.8), -4), Layer("vidro", glass, -13)]


def limitless_red_blast(rng):
    d = 1.4
    hit = fit(crack(0.1, rng, 2000, 0.015), d)
    boom = sub_boom(d, 80, 32, 0.35, 3.2)
    push = sweep_filter(noise(d, "brown", rng) * env_decay(d, 0.25), "low", ramp(d, 6000, 400, "exp"))
    growl = lowpass(saturate(supersaw(ramp(d, 160, 70, "exp"), d, 5, 0.02, rng), 3.0), 2000) * env_decay(d, 0.15)
    return [Layer("estalo", hit, -2), Layer("boom grave", boom, 0), Layer("empurrão de ar", push, -4),
            Layer("rosnado vermelho", growl, -8)]


# ================================================================ Sangue

def blood_condense(rng):
    d = 0.8
    pull = reverse(bandpass(noise(d, "brown", rng), 120, 900) * env_decay(d, 0.3))
    gurgle = bubbles(d, rng, 30, 150, 500) * env_swell(d, 1.2, floor=0.3)
    heart = np.zeros(n_of(d))
    for at in (0.0, 0.18, 0.5, 0.66):
        heart += place(sub_boom(0.15, 70, 40, 0.04, 2.0), at, d)
    press = osc(ramp(d, 55, 75)) * env_swell(d, 2.0, floor=0.2)
    return [Layer("sangue puxado", pull, -3), Layer("bolhas", gurgle, -6), Layer("batimento", heart, -2),
            Layer("pressão", press, -10)]


def blood_piercing_shot(rng):
    d = 0.6
    jet = sweep_filter(noise(d, rng=rng), "band", ramp(d, 6000, 1500, "exp"), q=1.5) * env_decay(d, 0.15, 0.001)
    snap = fit(crack(0.03, rng, 3000, 0.004), d)
    liquid = bubbles(d, rng, 40, 400, 1200) * env_decay(d, 0.12)
    sub = sub_boom(d, 120, 50, 0.07, 2.2)
    return [Layer("jato", jet, -1), Layer("estalo", snap, -4), Layer("líquido", liquid, -10), Layer("sub", sub, -6)]


def blood_splash(rng):
    d = 0.5
    splat = lowpass(noise(d, rng=rng), 2500) * env_decay(d, 0.06, 0.001)
    drops = bubbles(d, rng, 50, 250, 900) * env_decay(d, 0.2)
    thud = sub_boom(d, 100, 45, 0.06, 2.0)
    return [Layer("respingo", splat, -1), Layer("gotas", drops, -7), Layer("baque", thud, -4)]


# ================================================================ Boneco de Palha

def nobara_hammer_hit(rng):
    d = 0.7
    clang = metal(d, 860, 0.2, rng)
    knock = wood(d, 420, 0.05, rng)
    boom = sub_boom(d, 110, 40, 0.12, 2.8)
    curse = fm(ramp(d, 300, 250), 1.41, 2.0, d) * env_decay(d, 0.25)
    return [Layer("metal", clang, -2), Layer("cabo de madeira", knock, -6), Layer("sub", boom, 0),
            Layer("ressonância amaldiçoada", curse, -14)]


def nobara_nail_fly(rng):
    d = 0.4
    zip_ = sweep_filter(noise(d, rng=rng), "band", ramp(d, 3000, 7000, "exp"), q=2.0) * env_adsr(d, 0.01, 0.1, 0.5, 0.2)
    whistle = osc(ramp(d, 2400, 1700, "exp")) * env_adsr(d, 0.01, 0.1, 0.4, 0.2)
    flick = fit(metal(0.15, 2200, 0.03, rng), d)
    return [Layer("zunido", zip_, -3), Layer("assobio", whistle, -12), Layer("disparo do prego", flick, -5)]


def nobara_hairpin_explode(rng):
    d = 1.2
    hit = fit(crack(0.1, rng, 1800, 0.02), d)
    boom = sub_boom(d, 90, 30, 0.3, 3.5)
    debris = sweep_filter(noise(d, "brown", rng) * env_decay(d, 0.3), "low", ramp(d, 5000, 400, "exp"))
    pins = np.zeros(n_of(d))
    for k in range(5):
        pins += place(metal(0.2, 2100 + 300 * k, 0.04, rng), 0.03 * k, d)
    return [Layer("estalo", hit, -2), Layer("boom grave", boom, 0), Layer("detritos", debris, -5),
            Layer("pregos estourando", pins, -8)]


def nobara_resonance(rng):
    d = 1.1
    gong = metal(d, 180, 0.6, rng, (1.0, 1.52, 2.44, 3.6))
    pulse = tremolo(osc(ramp(d, 60, 48)), 7, 0.8) * env_adsr(d, 0.02, 0.2, 0.7, 0.4)
    straw = bandpass(noise(d, rng=rng), 1500, 5000) * tremolo(env_decay(d, 0.4), 30, 0.7)
    knock = wood(d, 300, 0.06, rng)
    return [Layer("gongo", gong, -2), Layer("pulso", saturate(pulse, 2.0), -5), Layer("palha", straw, -14),
            Layer("batida", knock, -6)]


# ================================================================ Santuário

def shrine_dismantle(rng):
    d = 0.5
    slice_ = sweep_filter(noise(d, rng=rng), "band", ramp(d, 9000, 2500, "exp"), q=3.0) * env_decay(d, 0.08, 0.0005)
    ring = metal(d, 3200, 0.1, rng, (1.0, 1.9, 3.1))
    air = whoosh(d, rng, 800, 3000, 0.8)
    sub = sub_boom(d, 150, 60, 0.05, 2.0)
    return [Layer("corte", slice_, -1), Layer("lâmina", ring, -8), Layer("ar", air, -8), Layer("sub", sub, -9)]


def shrine_cleave_multi(rng):
    d = 0.9
    cuts = np.zeros(n_of(d))
    for k in range(6):
        c = sweep_filter(noise(0.18, rng=rng), "band", ramp(0.18, 8000, 2000, "exp"), q=3.0) * env_decay(0.18, 0.04)
        cuts += place(c, 0.06 * k + rng.uniform(0, 0.02), d) * (1 - 0.08 * k)
    boom = sub_boom(d, 100, 36, 0.25, 3.0)
    tear = lowpass(saturate(osc(ramp(d, 400, 120, "exp"), shape="saw"), 3.0), 2500) * env_decay(d, 0.12)
    return [Layer("cortes", cuts, -1), Layer("boom grave", boom, 0), Layer("carne rasgando", tear, -8)]


def shrine_fuga_ignite(rng):
    d = 0.75
    flame = fire(d, rng, 80, 4000) * env_swell(d, 1.3, floor=0.3)
    whoosh_ = sweep_filter(noise(d, "pink", rng), "band", ramp(d, 300, 3000, "exp"), q=0.6) * env_swell(d, 1.8)
    bow = osc(ramp(d, 90, 140, "exp"), shape="saw")
    bow = lowpass(saturate(bow, 2.0), 1200) * env_swell(d, 1.2, floor=0.3)
    return [Layer("chama", flame, -3), Layer("sopro de fogo", whoosh_, -6), Layer("arco tenso", bow, -8)]


def shrine_fuga_explosion(rng):
    d = 2.0
    hit = fit(crack(0.15, rng, 1500, 0.025), d)
    boom = sub_boom(d, 70, 26, 0.6, 3.5)
    blaze = fire(d, rng, 120, 5000) * env_adsr(d, 0.01, 0.3, 0.6, 1.2)
    roar = lowpass(noise(d, "brown", rng), 900) * env_decay(d, 0.5)
    return [Layer("estalo", hit, -2), Layer("boom grave", boom, 0), Layer("coluna de fogo", blaze, -4),
            Layer("rugido", roar, -6)]


# ================================================================ Proporção

def ratio_mark_lock(rng):
    d = 0.35
    tick = metal(d, 1500, 0.05, rng, (1.0, 3.0, 5.0))
    tone = osc(ramp(d, 880, 1320), shape="tri") * env_decay(d, 0.08)
    line = highpass(noise(d, rng=rng), 4000) * env_decay(d, 0.03)
    return [Layer("trava", tick, -2), Layer("tom", tone, -8), Layer("linha", line, -14)]


def ratio_crit_slash(rng):
    d = 0.8
    slash = sweep_filter(noise(d, rng=rng), "band", ramp(d, 7000, 1500, "exp"), q=2.5) * env_decay(d, 0.09, 0.0005)
    boom = sub_boom(d, 110, 38, 0.2, 3.0)
    blade = metal(d, 1100, 0.2, rng, (1.0, 2.1, 3.3, 4.7))
    snap = fit(crack(0.04, rng, 2500, 0.005), d)
    return [Layer("corte", slash, -1), Layer("boom grave", boom, 0), Layer("cutelo", blade, -8),
            Layer("estalo", snap, -6)]


# ================================================================ Construção

def construction_materialize(rng):
    d = 0.7
    grains = highpass(crackle(d, ramp(d, 40, 300, "in"), rng, 1.5), 2000) * env_swell(d, 1.2, floor=0.2)
    form = fm(ramp(d, 300, 600, "exp"), 2.5, ramp(d, 4.0, 1.0), d) * env_adsr(d, 0.05, 0.2, 0.7, 0.1)
    clank = place(metal(0.3, 700, 0.08, rng), d - 0.3, d)
    return [Layer("matéria juntando", grains, -6), Layer("forma", form, -6), Layer("objeto pronto", clank, -2)]


def construction_gunshot(rng):
    d = 1.0
    blast = fit(crack(0.06, rng, 1200, 0.02), d)
    boom = sub_boom(d, 130, 40, 0.15, 4.0)
    body = sweep_filter(noise(d, "brown", rng) * env_decay(d, 0.12), "low", ramp(d, 7000, 600, "exp"))
    mech = fit(metal(0.1, 1800, 0.02, rng), d)
    tail = fit(reverb(np.concatenate([blast[:4410], np.zeros(100)]), 0.8, 2500, 1.0, rng), d) * 0.6
    return [Layer("disparo", blast, 0), Layer("boom grave", boom, 0), Layer("corpo", body, -4),
            Layer("mecanismo", mech, -10), Layer("eco", tail, -12)]


def construction_reload(rng):
    d = 0.6
    clicks = np.zeros(n_of(d))
    for at, f in ((0.0, 1600), (0.12, 1300), (0.2, 1450), (0.42, 900)):
        clicks += place(metal(0.08, f, 0.015, rng), at, d)
    spin = tremolo(bandpass(noise(d, rng=rng), 2000, 6000), 40, 0.9, "square") * env_adsr(d, 0.1, 0.1, 0.5, 0.2)
    thunk = place(wood(0.15, 300, 0.03, rng), 0.42, d)
    return [Layer("cliques", clicks, -2), Layer("tambor girando", spin, -12), Layer("trava", thunk, -6)]


# ================================================================ Boogie Woogie

def boogie_clap(rng):
    d = 0.6
    clap = np.zeros(n_of(d))
    for k in range(3):  # palma: rajadas curtíssimas em sequência
        clap += place(bandpass(noise(0.05, rng=rng), 900, 4500) * env_decay(0.05, 0.008, 0.0005), 0.008 * k, d)
    room = fit(reverb(clap[:8000], 0.5, 4000, 1.0, rng), d)
    boom = sub_boom(d, 120, 50, 0.08, 2.5)
    return [Layer("palma", clap, 0), Layer("sala", room, -10), Layer("sub", boom, -3)]


def boogie_swap_whoosh(rng):
    d = 0.45
    out = whoosh(d, rng, 3500, 600, 0.9)
    back = reverse(whoosh(d, rng, 600, 3500, 0.9))
    pop = fit(osc(ramp(0.05, 900, 300, "exp")) * env_decay(0.05, 0.012), d)
    return [Layer("ar saindo", out, -2), Layer("ar voltando", back, -4), Layer("estalo da troca", pop, -6)]


# ================================================================ Chamas

def jogo_fire_burst(rng):
    d = 1.0
    hit = fit(crack(0.08, rng, 1500, 0.015), d)
    boom = sub_boom(d, 85, 32, 0.25, 3.0)
    blaze = fire(d, rng, 150, 5000) * env_decay(d, 0.35)
    gush = sweep_filter(noise(d, "pink", rng), "band", ramp(d, 2000, 500, "exp"), q=0.6) * env_decay(d, 0.3)
    return [Layer("estalo", hit, -3), Layer("boom grave", boom, 0), Layer("labareda", blaze, -3),
            Layer("sopro", gush, -7)]


def jogo_volcano_erupt(rng):
    d = 2.2
    rumble = lowpass(noise(d, "brown", rng), 200) * env_adsr(d, 0.01, 0.4, 0.7, 1.2)
    boom = sub_boom(d, 60, 24, 0.7, 3.5)
    lava = fire(d, rng, 60, 2500) * env_adsr(d, 0.05, 0.5, 0.6, 1.0)
    rocks = np.zeros(n_of(d))
    for _ in range(14):
        rocks += place(wood(0.12, rng.uniform(150, 400), 0.03, rng), rng.uniform(0.1, 1.6), d) * rng.uniform(0.3, 0.9)
    return [Layer("tremor", rumble, -2), Layer("boom grave", boom, 0), Layer("lava", lava, -5),
            Layer("rochas caindo", rocks, -8)]


def jogo_insect_buzz(rng):
    loop, xf = 1.5, 0.25
    d = loop + xf
    buzz = osc(220 + 8 * osc(2.0, d), shape="saw") + 0.7 * osc(226 + 8 * osc(2.0, d, phase=1.3), shape="saw")
    buzz = bandpass(buzz, 300, 2500) * (0.7 + 0.3 * osc(4.0, d))
    wings = tremolo(highpass(noise(d, rng=rng), 3000), 60, 0.8)
    embers = highpass(crackle(d, 25, rng, 2.0), 1500)
    return [Layer("zumbido", buzz, -3), Layer("asas", wings, -14), Layer("brasas", embers, -12)]


def jogo_meteor_fall(rng):
    d = 2.6
    fall = sweep_filter(noise(d, "pink", rng), "band", ramp(d, 300, 2500, "exp"), q=0.5) * env_swell(d, 1.6, floor=0.2)
    burn = fire(d, rng, 90, 3000) * env_swell(d, 1.2, floor=0.3)
    drone = lowpass(supersaw(ramp(d, 50, 90, "exp"), d, 5, 0.02, rng), 600) * env_swell(d, 1.5, floor=0.2)
    impact = place(sub_boom(0.6, 60, 25, 0.25, 3.5), d - 0.6, d)
    return [Layer("queda", fall, -3), Layer("rocha em chamas", burn, -5), Layer("pressão", drone, -6),
            Layer("chegada", impact, -1)]


# ================================================================ Plantas

def hanami_roots_emerge(rng):
    d = 0.9
    creak = np.zeros(n_of(d))
    for _ in range(10):
        creak += place(wood(0.1, rng.uniform(180, 500), 0.025, rng), rng.uniform(0, 0.7), d) * rng.uniform(0.4, 1)
    soil = lowpass(noise(d, "brown", rng), 800) * env_adsr(d, 0.05, 0.3, 0.6, 0.3)
    groan = lowpass(saturate(osc(ramp(d, 70, 110, "exp"), shape="saw"), 2.0), 700) * env_swell(d, 1.0, floor=0.3)
    return [Layer("madeira rangendo", creak, -2), Layer("terra", soil, -5), Layer("gemido da raiz", groan, -9)]


def hanami_bud_hit(rng):
    d = 0.4
    pop = osc(ramp(0.08, 500, 180, "exp")) * env_decay(0.08, 0.02)
    pop = fit(pop, d)
    leaf = bandpass(noise(d, rng=rng), 2000, 7000) * env_decay(d, 0.06)
    thud = sub_boom(d, 120, 55, 0.05, 2.0)
    return [Layer("estouro do broto", pop, -2), Layer("folhas", leaf, -8), Layer("baque", thud, -5)]


def hanami_pollen_calm(rng):
    loop, xf = 3.0, 0.4
    d = loop + xf
    breeze = sweep_filter(noise(d, "pink", rng), "band", 900 + 400 * osc(1 / 3, d), q=0.5)
    chime = (osc(783.99, d) + osc(784.4, d)) * (0.5 + 0.5 * osc(2 / 3, d)) * 0.5
    pad = osc(196, d, "tri") + 0.5 * osc(293.7, d, "tri")
    return [Layer("brisa", breeze, -6), Layer("sininho", chime, -16), Layer("tom calmo", pad, -10)]


def _p(sound_id, group, kind, desc, terms, build, dur, post=None, loop=False):
    from presets_jjk import Preset
    return Preset(sound_id, group, kind, desc, terms, build, dur, post, loop)


def family_presets():
    """Os 39 presets do lote 2, com o nome do preset igual ao id do som."""
    v = _verb
    items = [
        _p("ce_activate", "general", CAST, "Ativação da aura de Energia Amaldiçoada", [], ce_activate, 0.7),
        _p("ce_hit_light", "general", LIGHT, "Impacto físico leve com energia", [], ce_hit_light, 0.35),
        _p("ce_hit_heavy", "general", HEAVY, "Impacto físico pesado com energia", [], ce_hit_heavy, 0.8, v(0.6, 3000, 0.15, 0.8)),
        _p("ui_unlock_node", "general", UI, "Desbloqueio de nó na Árvore de Técnicas", [], ui_unlock_node, 0.55),
        _p("ui_select_skill", "general", UI, "Troca de slot na HUD", [], ui_select_skill, 0.12),
        _p("speech_cast_echo", "speech", CAST, "Inumaki: eco da Fala Amaldiçoada", [], speech_cast_echo, 0.9),
        _p("speech_impact_stun", "speech", HEAVY, "Inumaki: impacto sônico que paralisa", [], speech_impact_stun, 1.0),
        _p("speech_throat_recoil", "speech", LIGHT, "Inumaki: recuo/dano na garganta do usuário", [], speech_throat_recoil, 0.45),
        _p("projection_dash", "projection", CAST, "Zenin: avanço em 24 quadros", [], projection_dash, 0.5),
        _p("projection_freeze_glass", "projection", LIGHT, "Zenin: alvo preso no quadro", [], projection_freeze_glass, 0.6),
        _p("projection_shatter", "projection", HEAVY, "Zenin: quebra do quadro", [], projection_shatter, 0.9, v(0.7, 4000, 0.15, 0.9)),
        _p("limitless_infinity_hum", "limitless", AMBIENT, "Gojo: zumbido sutil do Infinito", [], limitless_infinity_hum, 2.0,
           _loop(2.0, 0.25), True),
        _p("limitless_blue_pull", "limitless", CAST, "Gojo: Azul (Ao), atração", [], limitless_blue_pull, 0.8),
        _p("limitless_red_blast", "limitless", EXPLOSION, "Gojo: Vermelho (Aka), repulsão", [], limitless_red_blast, 1.4,
           v(1.2, 3000, 0.2, 1.4)),
        _p("blood_condense", "blood", CAST, "Kamo: Convergência (sangue se condensa)", [], blood_condense, 0.8),
        _p("blood_piercing_shot", "blood", CAST, "Kamo: disparo do Sangue Perfurante", [], blood_piercing_shot, 0.6),
        _p("blood_splash", "blood", LIGHT, "Kamo: impacto líquido denso", [], blood_splash, 0.5),
        _p("nobara_hammer_hit", "nobara", HEAVY, "Nobara: martelo batendo no prego", [], nobara_hammer_hit, 0.7),
        _p("nobara_nail_fly", "nobara", LIGHT, "Nobara: prego projétil", [], nobara_nail_fly, 0.4),
        _p("nobara_hairpin_explode", "nobara", EXPLOSION, "Nobara: Hairpin", [], nobara_hairpin_explode, 1.2,
           v(1.0, 3000, 0.2, 1.2)),
        _p("nobara_resonance", "nobara", CAST, "Nobara: Ressonância", [], nobara_resonance, 1.1),
        _p("shrine_dismantle", "shrine", CAST, "Sukuna: Desmantelar", [], shrine_dismantle, 0.5),
        _p("shrine_cleave_multi", "shrine", HEAVY, "Sukuna: Rasgar", [], shrine_cleave_multi, 0.9),
        _p("shrine_fuga_ignite", "shrine", CAST, "Sukuna: ignição da Fuga", [], shrine_fuga_ignite, 0.75),
        _p("shrine_fuga_explosion", "shrine", EXPLOSION, "Sukuna: explosão da Fuga", [], shrine_fuga_explosion, 2.0,
           v(1.6, 2500, 0.25, 2.0)),
        _p("ratio_mark_lock", "ratio", LIGHT, "Nanami: marcação da linha 7:3", [], ratio_mark_lock, 0.35),
        _p("ratio_crit_slash", "ratio", HEAVY, "Nanami: corte crítico", [], ratio_crit_slash, 0.8),
        _p("construction_materialize", "construction", CAST, "Mai: criação de matéria", [], construction_materialize, 0.7),
        _p("construction_gunshot", "construction", HEAVY, "Mai: disparo do revólver", [], construction_gunshot, 1.0),
        _p("construction_reload", "construction", LIGHT, "Mai: recarga do revólver", [], construction_reload, 0.6),
        _p("boogie_clap", "boogie", HEAVY, "Todo: a palma icônica", [], boogie_clap, 0.6),
        _p("boogie_swap_whoosh", "boogie", CAST, "Todo: troca instantânea de posição", [], boogie_swap_whoosh, 0.45),
        _p("jogo_fire_burst", "jogo", EXPLOSION, "Jogo: rajada de fogo", [], jogo_fire_burst, 1.0, v(0.9, 3000, 0.2, 1.0)),
        _p("jogo_volcano_erupt", "jogo", EXPLOSION, "Jogo: mini vulcão", [], jogo_volcano_erupt, 2.2, v(1.8, 2200, 0.25, 2.2)),
        _p("jogo_insect_buzz", "jogo", AMBIENT, "Jogo: insetos de brasa", [], jogo_insect_buzz, 1.5, _loop(1.5, 0.25), True),
        _p("jogo_meteor_fall", "jogo", EXPLOSION, "Jogo: Maximum: Meteor", [], jogo_meteor_fall, 2.6),
        _p("hanami_roots_emerge", "hanami", CAST, "Hanami: raízes emergindo", [], hanami_roots_emerge, 0.9),
        _p("hanami_bud_hit", "hanami", LIGHT, "Hanami: broto amaldiçoado acerta", [], hanami_bud_hit, 0.4),
        _p("hanami_pollen_calm", "hanami", AMBIENT, "Hanami: pólen calmante", [], hanami_pollen_calm, 3.0,
           _loop(3.0, 0.4), True),
    ]
    return {p.sound_id: p for p in items}
