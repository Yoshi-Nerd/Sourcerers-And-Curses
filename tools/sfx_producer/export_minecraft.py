#!/usr/bin/env python3
"""Exporta os presets de presets_jjk.py para o mod: .ogg Vorbis MONO 44100 Hz, pico a -1 dBFS, sem silêncio no início.

Uso (da raiz do projeto):
  python tools/sfx_producer/export_minecraft.py              # todos os presets
  python tools/sfx_producer/export_minecraft.py red_impact   # só os nomeados
  python tools/sfx_producer/export_minecraft.py --wav pasta  # também salva .wav para ouvir fora do jogo
  python tools/sfx_producer/export_minecraft.py --list

Por som: escreve assets/sorcerers/sounds/<grupo>/<id>.ogg (substitui o placeholder mudo), confere o arquivo
lido de volta (mono, 44100 Hz, pico), garante a linha na tabela SOUNDS de tools/gen_asset_pipeline.py (fonte única
do registro Java: AssetCatalog.SND_* + ModSounds) e roda o pipeline, que regenera AssetCatalog.java e funde o
sounds.json SEM apagar entradas. Por fim marca o item [x] no ASSETS_TODO.md.
Dependências: numpy, scipy, soundfile (libsndfile com Vorbis); ffmpeg é o plano B para gravar o .ogg.
"""
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import numpy as np  # noqa: E402

from presets_jjk import PRESETS, render  # noqa: E402
from synth_core import SR, highpass, n_of  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "sorcerers")
PIPELINE = os.path.join(ROOT, "tools", "gen_asset_pipeline.py")
TODO = os.path.join(ROOT, "ASSETS_TODO.md")
KIND_NAMES = ["UI", "LIGHT", "HEAVY", "CAST", "AMBIENT", "EXPLOSION", "BIG"]

PEAK_DBFS = -1.0
MIN_LAYERS = 3


def finalize(audio, loop):
    """Tira DC, corta silêncio do começo (não em laço), fade de 5 ms no fim e normaliza o pico a -1 dBFS."""
    x = audio - np.mean(audio)
    if not loop:
        x = highpass(x, 25.0, 2)
        thr = np.max(np.abs(x)) * 10 ** (-50 / 20)
        start = int(np.argmax(np.abs(x) > thr))
        x = x[start:]
        f = min(len(x), n_of(0.005))
        x[-f:] *= np.linspace(1, 0, f)
    peak = np.max(np.abs(x))
    return x / peak * 10 ** (PEAK_DBFS / 20) if peak > 0 else x


def write_ogg(path, x):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    data = x.astype(np.float32)
    try:
        import soundfile as sf
        sf.write(path, data, SR, format="OGG", subtype="VORBIS")
        return
    except Exception as err:  # libsndfile sem Vorbis: cai para o ffmpeg
        ffmpeg = shutil.which("ffmpeg")
        if not ffmpeg:
            raise SystemExit("Sem soundfile com Vorbis e sem ffmpeg: instale um dos dois (%s)" % err)
    import wave
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, "x.wav")
        with wave.open(wav, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes((np.clip(data, -1, 1) * 32767).astype("<i2").tobytes())
        subprocess.run([ffmpeg, "-v", "error", "-y", "-i", wav, "-ac", "1", "-ar", str(SR), "-c:a", "libvorbis",
                        "-q:a", "6", path], check=True)


def verify(path):
    """Lê o .ogg de volta: tem de ser mono 44100 Hz. Devolve (duração, pico dBFS)."""
    import soundfile as sf
    y, sr = sf.read(path, dtype="float32")
    if y.ndim != 1 or sr != SR:
        raise SystemExit("ERRO: %s saiu com %s canais / %d Hz" % (path, y.shape, sr))
    return len(y) / sr, 20 * np.log10(np.max(np.abs(y)) + 1e-12)


def write_wav(path, x):
    import soundfile as sf
    sf.write(path, x.astype(np.float32), SR, subtype="PCM_16")


# ---------------------------------------------------------------- registro (sounds.json + tabela do pipeline)

def merge_sounds_json(sound_id, group):
    """Acrescenta o evento se faltar; nunca apaga nem reescreve entradas existentes."""
    path = os.path.join(ASSETS, "sounds.json")
    data = {}
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
    if sound_id not in data:
        data[sound_id] = {"sounds": [{"name": "sorcerers:%s/%s" % (group, sound_id)}]}
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(json.dumps(data, indent=2) + "\n")
        return True
    return False


def ensure_pipeline_row(p):
    """Garante a linha do som na tabela SOUNDS do gen_asset_pipeline.py: logo depois da última linha do mesmo
    grupo (o ASSETS_TODO.md fica agrupado), ou no fim da tabela se o grupo for novo."""
    with open(PIPELINE, encoding="utf-8", newline="") as f:
        src = f.read()
    if re.search(r'^\s*\("%s",' % re.escape(p.sound_id), src, re.M):
        return False
    nl = "\r\n" if "\r\n" in src else "\n"
    start = src.index("SOUNDS = [")
    end = src.index(nl + "]", start)
    same = list(re.finditer(r'^    \("[a-z0-9_]+", "%s",.*$' % re.escape(p.group), src[start:end], re.M))
    at = start + same[-1].end() if same else end
    row = '    ("%s", "%s", %s, "%s", [%s]),' % (p.sound_id, p.group, KIND_NAMES[p.kind], p.desc,
                                            ", ".join('"%s"' % t for t in p.terms))
    src = src[:at] + nl + row + src[at:]
    with open(PIPELINE, "w", encoding="utf-8", newline="") as f:
        f.write(src)
    return True


def tick_todo(sound_ids):
    if not os.path.exists(TODO):
        return
    with open(TODO, encoding="utf-8", newline="") as f:
        text = f.read()
    for sid in sound_ids:
        text = text.replace("- [ ] `sound:%s`" % sid, "- [x] `sound:%s`" % sid)
    with open(TODO, "w", encoding="utf-8", newline="") as f:
        f.write(text)


def main(argv):
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    if "--list" in argv:
        for name, p in PRESETS.items():
            print("%-14s -> sorcerers:%s (%s, %s)" % (name, p.sound_id, p.group, KIND_NAMES[p.kind]))
        return
    wav_dir = None
    if "--wav" in argv:
        i = argv.index("--wav")
        wav_dir = argv[i + 1]
        argv = argv[:i] + argv[i + 2:]
        os.makedirs(wav_dir, exist_ok=True)
    names = [a for a in argv if not a.startswith("-")] or list(PRESETS)
    unknown = [n for n in names if n not in PRESETS]
    if unknown:
        raise SystemExit("Presets desconhecidos: %s (use --list)" % ", ".join(unknown))

    new_rows = False
    for name in names:
        p = PRESETS[name]
        audio, layers = render(name)
        if len(layers) < MIN_LAYERS:
            raise SystemExit("ERRO: %s tem %d camadas (mínimo %d)" % (name, len(layers), MIN_LAYERS))
        x = finalize(audio, p.loop)
        out = os.path.join(ASSETS, "sounds", p.group, p.sound_id + ".ogg")
        write_ogg(out, x)
        dur, peak = verify(out)
        for _ in range(3):  # o Vorbis passa um pouco do pico: corrige até ficar em -1 dBFS (±0,1)
            if abs(peak - PEAK_DBFS) <= 0.1:
                break
            x = x * 10 ** ((PEAK_DBFS - peak) / 20)
            write_ogg(out, x)
            dur, peak = verify(out)
        if wav_dir:
            write_wav(os.path.join(wav_dir, p.sound_id + ".wav"), x)
        new_rows |= ensure_pipeline_row(p)
        print("%-14s %5.2fs pico %+.1f dBFS  %d camadas: %s%s" % (name, dur, peak, len(layers),
              ", ".join(l.name for l in layers), "  [laço]" if p.loop else ""))

    # O pipeline regenera AssetCatalog.java e funde o sounds.json; placeholders só onde não há arquivo.
    subprocess.run([sys.executable, PIPELINE], check=True)
    for name in names:
        merge_sounds_json(PRESETS[name].sound_id, PRESETS[name].group)
    tick_todo([PRESETS[n].sound_id for n in names])
    if new_rows:
        print("Ids novos entraram em AssetCatalog (SND_*): rode gradlew test.")


if __name__ == "__main__":
    main(sys.argv[1:])
