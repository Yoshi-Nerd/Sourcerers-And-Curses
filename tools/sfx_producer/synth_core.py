"""Núcleo de síntese dos SFX (numpy + scipy). Tudo em float64 mono a 44100 Hz, amplitude livre (o export normaliza).

Blocos: osciladores com varredura de frequência, ruídos (branco, rosa, marrom), filtros fixos e varridos,
envelopes com easing, saturação, crepitação, reverb sintético, laço sem emenda e mixagem por camadas.
Cada preset monta uma lista de Layer (mínimo 3) e chama mix().
"""
from dataclasses import dataclass

import numpy as np
from scipy import signal

SR = 44100


def n_of(dur):
    return max(1, int(round(dur * SR)))


def time(dur):
    return np.arange(n_of(dur)) / SR


def db(gain_db):
    return 10.0 ** (gain_db / 20.0)


# ---------------------------------------------------------------- curvas (easing, as mesmas do VFX)

def ramp(dur, a, b, curve="lin"):
    """Rampa de a até b na duração, com easing: lin, in, out, inout, exp (geométrica: a e b > 0)."""
    u = np.linspace(0.0, 1.0, n_of(dur))
    if curve == "exp":
        return a * (b / a) ** u
    if curve == "in":
        u = u * u
    elif curve == "out":
        u = 1.0 - (1.0 - u) ** 3
    elif curve == "inout":
        u = np.where(u < 0.5, 2 * u * u, 1 - (-2 * u + 2) ** 2 / 2)
    return a + (b - a) * u


def env_adsr(dur, attack, decay, sustain, release, curve=3.0):
    """ADSR com cantos exponenciais (curve > 1 deixa ataque mais seco e cauda mais natural)."""
    n = n_of(dur)
    out = np.empty(n)
    a, d, r = n_of(attack), n_of(decay), n_of(release)
    s = max(0, n - a - d - r)
    i = 0
    seg = np.linspace(0, 1, a, endpoint=False) ** (1 / curve)
    out[i:i + len(seg)] = seg[:n - i]
    i += len(seg)
    if i < n:
        seg = 1 - (1 - sustain) * (np.linspace(0, 1, d, endpoint=False) ** (1 / curve))
        out[i:i + len(seg)] = seg[:n - i]
        i += len(seg)
    if i < n:
        out[i:i + s] = sustain
        i += s
    if i < n:
        seg = sustain * (1 - np.linspace(0, 1, n - i)) ** curve
        out[i:] = seg
    return out


def env_decay(dur, tau, attack=0.002):
    """Ataque curtíssimo e queda exponencial (tau em s): o formato de todo impacto."""
    t = time(dur)
    e = np.exp(-t / tau)
    a = n_of(attack)
    e[:a] *= np.linspace(0, 1, a)
    return e


def env_swell(dur, power=2.0, cut=0.02, floor=0.0):
    """Crescendo até o fim (carga) com corte rápido no último instante, sem clique. 'floor' dá corpo já no
    primeiro quadro (resposta imediata ao botão), com 3 ms de entrada para não estalar."""
    u = np.linspace(0, 1, n_of(dur))
    e = floor + (1.0 - floor) * u ** power
    a = n_of(0.003)
    e[:a] *= np.linspace(0, 1, a)
    c = n_of(cut)
    e[-c:] *= np.linspace(1, 0, c)
    return e


# ---------------------------------------------------------------- fontes

def osc(freq, dur=None, shape="sine", phase=0.0):
    """Oscilador com frequência constante ou por amostra (array): sine, saw, square, tri."""
    if np.isscalar(freq):
        freq = np.full(n_of(dur), float(freq))
    ph = phase + 2 * np.pi * np.cumsum(freq) / SR
    if shape == "sine":
        return np.sin(ph)
    if shape == "saw":
        return 2.0 * ((ph / (2 * np.pi)) % 1.0) - 1.0
    if shape == "square":
        return np.sign(np.sin(ph))
    if shape == "tri":
        return 2.0 * np.abs(2.0 * ((ph / (2 * np.pi)) % 1.0) - 1.0) - 1.0
    raise ValueError(shape)


def supersaw(freq, dur, voices=5, detune=0.012, rng=None):
    """Várias serras desafinadas: corpo largo e agressivo."""
    rng = rng or np.random.default_rng(0)
    base = np.full(n_of(dur), float(freq)) if np.isscalar(freq) else freq
    out = np.zeros_like(base)
    for k in range(voices):
        d = 1.0 + detune * (k - (voices - 1) / 2) / max(1, (voices - 1) / 2)
        out += osc(base * d, shape="saw", phase=rng.uniform(0, 2 * np.pi))
    return out / voices


def fm(carrier, ratio, index, dur):
    """FM simples (carrier em Hz ou array; index constante ou array): brilho metálico/vítreo."""
    c = np.full(n_of(dur), float(carrier)) if np.isscalar(carrier) else carrier
    mod = osc(c * ratio) * index
    return np.sin(2 * np.pi * np.cumsum(c) / SR + mod)


def noise(dur, color="white", rng=None):
    rng = rng or np.random.default_rng(0)
    w = rng.standard_normal(n_of(dur))
    if color == "white":
        return w
    spec = np.fft.rfft(w)
    f = np.fft.rfftfreq(len(w), 1 / SR)
    f[0] = f[1]
    spec /= np.sqrt(f) if color == "pink" else f
    x = np.fft.irfft(spec, len(w))
    return x / (np.max(np.abs(x)) + 1e-12)


def crackle(dur, density, rng=None, decay_ms=3.0):
    """Estalos esparsos (eletricidade): impulsos aleatórios com cauda curta. density = estalos/s (escalar ou array)."""
    rng = rng or np.random.default_rng(0)
    n = n_of(dur)
    dens = np.full(n, float(density)) if np.isscalar(density) else density
    hits = rng.random(n) < dens / SR
    imp = hits * rng.uniform(0.3, 1.0, n) * rng.choice([-1.0, 1.0], n)
    k = env_decay(decay_ms * 6 / 1000, decay_ms / 1000, attack=0.0001) * rng.standard_normal(n_of(decay_ms * 6 / 1000))
    return signal.fftconvolve(imp, k)[:n]


# ---------------------------------------------------------------- filtros e efeitos

def _sos(kind, f, order=4):
    nyq = SR / 2
    if kind == "band":
        lo, hi = max(20.0, f[0]), min(nyq * 0.98, f[1])
        return signal.butter(order, [lo / nyq, hi / nyq], btype="band", output="sos")
    return signal.butter(order, min(nyq * 0.98, max(20.0, f)) / nyq, btype=kind, output="sos")


def lowpass(x, f, order=4):
    return signal.sosfilt(_sos("low", f, order), x)


def highpass(x, f, order=4):
    return signal.sosfilt(_sos("high", f, order), x)


def bandpass(x, lo, hi, order=2):
    return signal.sosfilt(_sos("band", (lo, hi), order), x)


def sweep_filter(x, kind, freqs, q=1.0, block=256, order=2):
    """Filtro com corte variando no tempo (freqs = array por amostra), em blocos carregando o estado.
    kind: low, high ou band (banda = centro × [1/(1+q), 1+q])."""
    out = np.empty_like(x)
    zi = None
    for i in range(0, len(x), block):
        f = float(freqs[min(i, len(freqs) - 1)])
        sos = _sos("band", (f / (1 + q), f * (1 + q)), order) if kind == "band" else _sos(kind, f, order)
        if zi is None or zi.shape[0] != sos.shape[0]:
            zi = np.zeros((sos.shape[0], 2))
        out[i:i + block], zi = signal.sosfilt(sos, x[i:i + block], zi=zi)
    return out


def saturate(x, drive=2.0):
    """tanh normalizada: engrossa e segura picos (o grave aparece em alto-falante pequeno)."""
    return np.tanh(x * drive) / np.tanh(drive)


def bitcrush(x, bits=6, hold=4):
    """Degradação digital (o 'rasgo' do Kokusen): menos bits e sample-and-hold."""
    q = 2 ** (bits - 1)
    y = np.round(x * q) / q
    if hold > 1:
        y = np.repeat(y[::hold], hold)[:len(x)]
    return y


def tremolo(x, rate, depth=0.5, shape="sine"):
    """Modulação de volume; rate escalar ou array (aceleração)."""
    m = osc(rate, dur=len(x) / SR, shape=shape) if np.isscalar(rate) else osc(rate, shape=shape)
    return x * (1 - depth * (0.5 + 0.5 * m[:len(x)]))


def reverb(x, tail=1.2, damp=4000.0, wet=0.3, rng=None, pre=0.012):
    """Reverb sintético: resposta ao impulso de ruído com queda exponencial e escurecida."""
    rng = rng or np.random.default_rng(7)
    ir = noise(tail, rng=rng) * env_decay(tail, tail / 5.0, attack=0.001)
    ir = lowpass(ir, damp, 2)
    ir = np.concatenate([np.zeros(n_of(pre)), ir])
    ir /= np.sqrt(np.sum(ir ** 2)) + 1e-12
    w = signal.fftconvolve(x, ir)[:len(x) + len(ir) - 1]
    dry = np.concatenate([x, np.zeros(len(w) - len(x))])
    return dry * (1 - wet) + w * wet


def reverse(x):
    return x[::-1].copy()


def fit(x, dur):
    """Corta ou completa com zeros até a duração."""
    n = n_of(dur)
    if len(x) >= n:
        return x[:n]
    return np.concatenate([x, np.zeros(n - len(x))])


def place(x, at, dur):
    """Coloca x começando em 'at' segundos dentro de um buffer de 'dur' segundos."""
    out = np.zeros(n_of(dur))
    i = n_of(at) if at > 0 else 0
    seg = x[:max(0, len(out) - i)]
    out[i:i + len(seg)] = seg
    return out


def make_seamless(x, loop_dur, xfade):
    """Laço sem emenda: x deve ter loop_dur + xfade; a sobra do fim é misturada (potência constante) no começo."""
    n, f = n_of(loop_dur), n_of(xfade)
    out = x[:n].copy()
    u = np.linspace(0, 1, f)
    out[:f] = x[:f] * np.sin(u * np.pi / 2) + x[n:n + f] * np.cos(u * np.pi / 2)
    return out


# ---------------------------------------------------------------- mixagem

@dataclass
class Layer:
    """Uma camada do som: nome (para o relatório), sinal e ganho em dB."""
    name: str
    audio: np.ndarray
    gain_db: float = 0.0


def mix(layers, dur=None):
    """Soma as camadas (cada uma normalizada pelo pico antes do ganho, para o ganho ser legível)."""
    n = n_of(dur) if dur else max(len(l.audio) for l in layers)
    out = np.zeros(n)
    for l in layers:
        a = fit(l.audio, n / SR)
        peak = np.max(np.abs(a))
        if peak > 0:
            out += a / peak * db(l.gain_db)
    return out


# ---------------------------------------------------------------- API nomeada (blocos de alto nível dos presets)

def sub_bass_drop(start_hz, end_hz, duration, drive=2.5, tau=None):
    """Grave de impacto: seno caindo start_hz -> end_hz (exponencial) com queda e soft-clip tanh."""
    tau = tau or duration * 0.3
    return saturate(osc(ramp(duration, start_hz, end_hz, "exp")) * env_decay(duration, tau, 0.001), drive)


def reverse_swell(duration, cutoff_hz, rng=None, color="pink"):
    """Sucção antes do impacto: ruído com cauda invertida (cresce até o fim), passa-baixa em cutoff_hz."""
    x = reverse(noise(duration, color, rng) * env_decay(duration, duration * 0.35))
    return lowpass(x, cutoff_hz, 2)


def cursed_hum(base_hz, duration, voices=4, detune=0.006, lfo_hz=1.0, cutoff_hz=900.0, rng=None):
    """Zumbido de energia: osciladores desafinados (serra), LFO de volume e passa-baixa."""
    x = supersaw(base_hz, duration, voices, detune, rng) + 0.5 * osc(base_hz / 2, duration)
    x = lowpass(saturate(x, 1.5), cutoff_hz, 4)
    return x * (0.75 + 0.25 * osc(lfo_hz, duration))


def electric_crackle(duration, density, rng=None, hp_hz=1800.0):
    """Estalos elétricos de energia amaldiçoada (density estalos/s, escalar ou array)."""
    return highpass(crackle(duration, density, rng, 2.5), hp_hz)


def fm_metallic_hit(carrier_hz, mod_hz, mod_index, duration, tau=None):
    """Impacto metálico/cristalino: FM com índice caindo junto do volume."""
    tau = tau or duration * 0.25
    e = env_decay(duration, tau, 0.0005)
    t = time(duration)
    return np.sin(2 * np.pi * carrier_hz * t + mod_index * e * np.sin(2 * np.pi * mod_hz * t)) * e


def shockwave_whoosh(duration, start_cutoff, end_cutoff, rng=None):
    """Onda de choque: ruído com passa-baixa varrendo start -> end e envelope de ataque rápido."""
    x = noise(duration, "pink", rng) * env_adsr(duration, 0.01, duration * 0.3, 0.4, duration * 0.6)
    return sweep_filter(x, "low", ramp(duration, start_cutoff, end_cutoff, "exp"))


def apply_distortion(x, drive=2.0):
    return saturate(x, drive)


def apply_reverb(x, tail=1.2, wet=0.3, damp=4000.0, rng=None):
    return reverb(x, tail, damp, wet, rng)


def normalize(x, peak_dbfs=-1.0):
    p = np.max(np.abs(x))
    return x / p * db(peak_dbfs) if p > 0 else x


def fade_in_out(x, fade_in=0.003, fade_out=0.01):
    y = x.copy()
    a, b = min(len(y), n_of(fade_in)), min(len(y), n_of(fade_out))
    y[:a] *= np.linspace(0, 1, a)
    y[-b:] *= np.linspace(1, 0, b)
    return y
