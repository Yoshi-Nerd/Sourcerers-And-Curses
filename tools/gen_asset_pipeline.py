#!/usr/bin/env python3
"""Pipeline de assets externos da Fase 6B (fonte única da verdade: as tabelas SOUNDS / MODELS / NPCS abaixo).

Gera, a partir delas:
  - src/main/java/.../logic/AssetCatalog.java      (ids de som, de modelo e flags de braço dos NPCs)
  - assets/sorcerers/sounds.json                    (um evento por som; arquivo em sounds/<grupo>/<id>.ogg)
  - placeholders que SÓ são criados se o arquivo ainda não existir (nunca sobrescreve arte definitiva):
      sounds/<grupo>/<id>.ogg   (silêncio mono, via ffmpeg)
      geo/<id>.geo.json, animations/<id>.animation.json, textures/fx/<id>.png
  - ASSETS_TODO.md na raiz (preserva os [x] já marcados)

Para trocar um som ou modelo por arte definitiva: apenas substitua o arquivo, sem mexer em Java.
Para acrescentar um item: edite a tabela, rode `python tools/gen_asset_pipeline.py` e `gradlew test`.
Opção --force-todo recria o ASSETS_TODO.md do zero.
"""
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "sorcerers")
JAVA_OUT = os.path.join(ROOT, "src", "main", "java", "com", "sorcerersandcurses", "logic", "AssetCatalog.java")
TODO = os.path.join(ROOT, "ASSETS_TODO.md")
LANG_EN = os.path.join(ASSETS, "lang", "en_us.json")

# Tipos de som (perfil de volume/pitch em logic/SfxLogic.java)
UI, LIGHT, HEAVY, CAST, AMBIENT, EXPLOSION, BIG = range(7)
KIND_NAMES = ["UI", "LIGHT", "HEAVY", "CAST", "AMBIENT", "EXPLOSION", "BIG"]

# (id, grupo, tipo, descrição, termos de busca do SFX original)
SOUNDS = [
    ("ce_activate", "general", CAST, "Ativação da aura de Energia Amaldiçoada", ["JJK cursed energy activate SFX", "呪力 発動 効果音"]),
    ("ce_hit_light", "general", LIGHT, "Impacto físico leve com energia", ["JJK punch impact SFX", "呪術廻戦 打撃音 効果音"]),
    ("ce_hit_heavy", "general", HEAVY, "Impacto físico pesado com energia", ["JJK heavy hit cursed energy impact SFX", "呪術廻戦 重い打撃 効果音"]),
    ("black_flash", "general", BIG, "Black Flash (Kokusen), o som icônico", ["JJK Black Flash SFX", "黒閃 効果音"]),
    ("ui_unlock_node", "general", UI, "Desbloqueio de nó na Árvore de Técnicas", ["RPG skill unlock chime SFX", "スキル解放 効果音"]),
    ("ui_select_skill", "general", UI, "Troca de slot na HUD", ["UI select click soft SFX", "セレクト 決定音 効果音"]),
    ("speech_cast_echo", "speech", CAST, "Inumaki: eco da Fala Amaldiçoada", ["Inumaki cursed speech SFX", "狗巻棘 呪言 効果音"]),
    ("speech_impact_stun", "speech", HEAVY, "Inumaki: impacto sônico que paralisa", ["Inumaki Don't move cursed speech impact SFX", "呪言 動くな 効果音"]),
    ("speech_throat_recoil", "speech", LIGHT, "Inumaki: recuo/dano na garganta do usuário", ["Inumaki coughing blood SFX", "狗巻棘 吐血 効果音"]),
    ("projection_dash", "projection", CAST, "Zenin: avanço em 24 quadros (filme/obturador)", ["Naoya Zenin Projection Sorcery SFX", "禪院直哉 投射呪法 効果音"]),
    ("projection_freeze_glass", "projection", LIGHT, "Zenin: alvo preso no quadro", ["JJK Projection Sorcery freeze frame SFX", "投射呪法 フリーズ 効果音"]),
    ("projection_shatter", "projection", HEAVY, "Zenin: quebra do quadro", ["glass shatter SFX JJK", "ガラス 割れる 効果音"]),
    ("limitless_infinity_hum", "limitless", AMBIENT, "Gojo: zumbido sutil do Infinito", ["Gojo Infinity SFX", "無下限呪術 効果音"]),
    ("limitless_blue_pull", "limitless", CAST, "Gojo: Azul (Ao), atração", ["Gojo Blue Cursed Technique Lapse SFX", "術式順転 蒼 効果音"]),
    ("limitless_red_blast", "limitless", EXPLOSION, "Gojo: Vermelho (Aka), repulsão", ["Gojo Red Cursed Technique Reversal SFX", "術式反転 赫 効果音"]),
    ("limitless_purple_fire", "limitless", EXPLOSION, "Gojo: Roxo Oco (Murasaki)", ["Hollow Purple sound effect", "虚式 茈 効果音"]),
    ("limitless_blue_charge", "limitless", CAST, "Gojo: carga/implosão do Azul (sintetizado)", ["Gojo Blue charge SFX", "蒼 溜め 効果音"]),
    ("limitless_blue_loop", "limitless", AMBIENT, "Gojo: laço do Azul ativo (sintetizado)", ["Gojo Blue loop hum SFX", "蒼 持続 効果音"]),
    ("limitless_red_charge", "limitless", CAST, "Gojo: carga do Vermelho (sintetizado)", ["Gojo Red charge SFX", "赫 溜め 効果音"]),
    ("limitless_red_impact", "limitless", EXPLOSION, "Gojo: impacto do Vermelho (sintetizado)", ["Gojo Red impact SFX", "赫 着弾 効果音"]),
    ("limitless_purple_charge", "limitless", CAST, "Gojo: fusão do Roxo Oco (sintetizado)", ["Hollow Purple charge SFX", "茈 溜め 効果音"]),
    ("blood_condense", "blood", CAST, "Kamo: Convergência (sangue se condensa)", ["Choso Blood Manipulation SFX", "脹相 赤血操術 効果音"]),
    ("blood_piercing_shot", "blood", CAST, "Kamo: disparo do Sangue Perfurante", ["Piercing Blood SFX", "穿血 効果音"]),
    ("blood_splash", "blood", LIGHT, "Kamo: impacto líquido denso", ["blood splash SFX", "血 飛沫 効果音"]),
    ("nobara_hammer_hit", "nobara", HEAVY, "Nobara: martelo batendo no prego", ["Nobara hammer nail SFX", "釘崎野薔薇 芻霊呪法 効果音"]),
    ("nobara_nail_fly", "nobara", LIGHT, "Nobara: prego projétil", ["Nobara nail projectile SFX", "釘 飛ぶ 効果音"]),
    ("nobara_hairpin_explode", "nobara", EXPLOSION, "Nobara: Hairpin (簪)", ["Nobara Hairpin SFX", "簪 釘崎 効果音"]),
    ("nobara_resonance", "nobara", CAST, "Nobara: Ressonância", ["Nobara Resonance SFX", "共鳴り 効果音"]),
    ("shrine_dismantle", "shrine", CAST, "Sukuna: Desmantelar (解)", ["Sukuna Dismantle sound effect", "両面宿儺 解 効果音"]),
    ("shrine_cleave_multi", "shrine", HEAVY, "Sukuna: Rasgar (捌)", ["Sukuna Cleave SFX", "両面宿儺 捌 効果音"]),
    ("shrine_fuga_ignite", "shrine", CAST, "Sukuna: ignição da Fuga", ["Sukuna Fuga SFX", "開 フーガ 効果音"]),
    ("shrine_fuga_explosion", "shrine", EXPLOSION, "Sukuna: explosão da Fuga", ["Sukuna Fuga explosion SFX", "フーガ 爆発 効果音"]),
    ("ratio_mark_lock", "ratio", LIGHT, "Nanami: marcação da linha 7:3", ["Nanami Ratio Technique SFX", "七海建人 十劫 効果音"]),
    ("ratio_crit_slash", "ratio", HEAVY, "Nanami: corte crítico", ["Nanami critical slash SFX", "七海建人 瓦落瓦落 効果音"]),
    ("construction_materialize", "construction", CAST, "Mai: criação de matéria", ["Mai Zenin Construction SFX", "禪院真依 構築術式 効果音"]),
    ("construction_gunshot", "construction", HEAVY, "Mai: disparo do revólver", ["revolver gunshot SFX Mai Zenin", "リボルバー 発砲音 効果音"]),
    ("construction_reload", "construction", LIGHT, "Mai: recarga do revólver", ["revolver reload SFX", "リボルバー 装填 効果音"]),
    ("boogie_clap", "boogie", HEAVY, "Todo: a palma icônica", ["Todo Boogie Woogie clap sound effect", "東堂葵 不義遊戯 効果音"]),
    ("boogie_swap_whoosh", "boogie", CAST, "Todo: troca instantânea de posição", ["Boogie Woogie swap SFX", "不義遊戯 入れ替え 効果音"]),
    ("jogo_fire_burst", "jogo", EXPLOSION, "Jogo: rajada de fogo", ["Jogo fire SFX", "漏瑚 火 効果音"]),
    ("jogo_volcano_erupt", "jogo", EXPLOSION, "Jogo: mini vulcão (Coffin of the Iron Mountain)", ["Jogo Coffin of the Iron Mountain SFX", "蓋棺鉄囲山 効果音"]),
    ("jogo_insect_buzz", "jogo", AMBIENT, "Jogo: insetos de brasa", ["Jogo ember insects SFX", "火礫蟲 効果音"]),
    ("jogo_meteor_fall", "jogo", EXPLOSION, "Jogo: Maximum: Meteor", ["Jogo Maximum Meteor SFX", "極ノ番 隕 効果音"]),
    ("hanami_roots_emerge", "hanami", CAST, "Hanami: raízes emergindo", ["Hanami roots SFX", "花御 木 効果音"]),
    ("hanami_bud_hit", "hanami", LIGHT, "Hanami: broto amaldiçoado acerta", ["Hanami cursed bud SFX", "花御 蕾 効果音"]),
    ("hanami_pollen_calm", "hanami", AMBIENT, "Hanami: pólen calmante", ["Hanami flower field SFX", "花御 花畑 効果音"]),
]

# (id, grupo, cor RGB do placeholder, o que modelar)
MODELS = [
    ("cursed_speech_wave", "speech", (150, 120, 220), "Inumaki: anel/onda sonora 3D expansiva (opcional; pode ser híbrido com partículas)"),
    ("projection_frame", "projection", (210, 210, 235), "Zenin: painel/quadro translúcido de 24fps onde o alvo fica congelado"),
    ("limitless_blue", "limitless", (70, 140, 255), "Gojo: esfera/núcleo Azul, rotação e pulsação"),
    ("limitless_red", "limitless", (230, 50, 60), "Gojo: esfera/núcleo Vermelho, rotação e pulsação"),
    ("limitless_purple", "limitless", (170, 80, 240), "Gojo: esfera/núcleo Roxo, rotação e pulsação"),
    ("blood_orb", "blood", (150, 10, 30), "Kamo: esfera de sangue convergente"),
    ("blood_piercing_beam", "blood", (190, 20, 40), "Kamo: projétil/jato fino de Sangue Perfurante"),
    ("blood_blade", "blood", (120, 8, 24), "Kamo: lâmina de sangue coagulado"),
    ("straw_doll_hammer", "nobara", (120, 90, 60), "Nobara: martelo"),
    ("straw_doll_nail", "nobara", (170, 170, 180), "Nobara: prego projétil"),
    ("straw_doll_puppet", "nobara", (200, 170, 90), "Nobara: boneco de palha para a Ressonância"),
    ("shrine_slash_arc", "shrine", (240, 240, 250), "Sukuna: arco de corte visível (opcional)"),
    ("fuga_flame_arrow", "shrine", (255, 130, 30), "Sukuna: flecha de fogo (Fuga)"),
    ("ratio_cleaver", "ratio", (210, 200, 170), "Nanami: cutelo envolto em faixas"),
    ("ratio_line_marker", "ratio", (240, 220, 120), "Nanami: marcador visual da linha 7:3 no alvo"),
    ("construction_revolver", "construction", (80, 80, 90), "Mai: revólver"),
    ("construction_bullet", "construction", (200, 170, 80), "Mai: projétil de energia/chumbo"),
    ("construction_blade", "construction", (60, 160, 120), "Mai: arma/item construído"),
    ("jogo_ember_insect", "jogo", (255, 110, 20), "Jogo: inseto de brasa voador"),
    ("jogo_volcano_vent", "jogo", (190, 60, 20), "Jogo: mini vulcão que brota no chão/parede"),
    ("jogo_meteor", "jogo", (255, 80, 10), "Jogo: meteoro máximo"),
    ("hanami_root_spike", "hanami", (90, 60, 30), "Hanami: raízes/espinhos emergindo do solo"),
    ("hanami_cursed_bud", "hanami", (110, 190, 90), "Hanami: broto amaldiçoado projétil"),
    ("hanami_flower_field", "hanami", (230, 130, 190), "Hanami: flores de efeito visual no chão"),
]

# Ordem idêntica a Quests.NPC_KEYS. slim=True se a skin escolhida usa braços Slim (3px); False = Classic (4px).
# Ao trocar a skin de um NPC por uma Slim, mude a flag aqui e rode o script.
NPCS = [
    ("mentor", False), ("principal", False), ("barrier_master", False), ("rct_master", True), ("domain_master", True),
    ("megumi", False), ("nobara", True), ("yuji", False), ("maki", True), ("toge", False), ("panda", False),
    ("nanami", False), ("ijichi", False), ("junpei", False), ("kurogane", False), ("nezumi", True),
    ("todo", False), ("mai", True), ("kamo", False), ("miwa", True),
]
# Termos de busca por NPC (nome do personagem em inglês/japonês).
NPC_SEARCH = {
    "mentor": "Satoru Gojo 五条悟", "principal": "Masamichi Yaga 夜蛾正道", "barrier_master": "Jujutsu barrier master",
    "rct_master": "Shoko Ieiri 家入硝子", "domain_master": "Jujutsu sorcerer gold hair",
    "megumi": "Megumi Fushiguro 伏黒恵", "nobara": "Nobara Kugisaki 釘崎野薔薇", "yuji": "Yuji Itadori 虎杖悠仁",
    "maki": "Maki Zenin 禪院真希", "toge": "Toge Inumaki 狗巻棘", "panda": "Panda パンダ",
    "nanami": "Kento Nanami 七海建人", "ijichi": "Kiyotaka Ijichi 伊地知潔高", "junpei": "Junpei Yoshino 吉野順平",
    "kurogane": "Jujutsu renegade sorcerer", "nezumi": "Jujutsu renegade sorcerer purple hair",
    "todo": "Aoi Todo 東堂葵", "mai": "Mai Zenin 禪院真依", "kamo": "Noritoshi Kamo 加茂憲紀", "miwa": "Kasumi Miwa 三輪霞",
}
SKIN_SITES = [
    ("Minecraft Skins (Skindex)", "https://www.minecraftskins.com/search/skin/{q}/1/"),
    ("Planet Minecraft", "https://www.planetminecraft.com/skins/?keywords={q}"),
    ("NameMC", "https://namemc.com/minecraft-skins/search?q={q}"),
]
SKIN_TAG_PAGES = [
    "https://www.mc-mod.net/skins/tag/jujutsu-kaisen/",
    "https://www.planetminecraft.com/jam/jjk/",
]


# ---------------------------------------------------------------------------------------------
def write_text(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)


def write_png_solid(path, rgb):
    w = h = 16
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            edge = x in (0, w - 1) or y in (0, h - 1)
            k = 0.65 if edge else 1.0
            raw.extend((int(rgb[0] * k), int(rgb[1] * k), int(rgb[2] * k), 255))

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


def gen_java():
    sounds = ",\n".join('\t\t"%s"' % s[0] for s in SOUNDS)
    groups = ",\n".join('\t\t"%s"' % s[1] for s in SOUNDS)
    kinds = ", ".join(str(s[2]) for s in SOUNDS)
    models = ",\n".join('\t\t"%s"' % m[0] for m in MODELS)
    slim = ", ".join("true" if n[1] else "false" for n in NPCS)
    snd_consts = "\n".join("\tpublic static final int SND_%s = %d;" % (s[0].upper(), i) for i, s in enumerate(SOUNDS))
    mdl_consts = "\n".join("\tpublic static final int MDL_%s = %d;" % (m[0].upper(), i) for i, m in enumerate(MODELS))
    kind_consts = "\n".join("\tpublic static final byte K_%s = %d;" % (n, i) for i, n in enumerate(KIND_NAMES))
    text = f"""package com.sorcerersandcurses.logic;

/**
 * GERADO por tools/gen_asset_pipeline.py: NÃO edite à mão (edite as tabelas do script e rode-o de novo).
 * Catálogo dos sons e modelos GeckoLib externos. Os índices são apenas locais (não vão para o disco nem para a rede).
 */
public final class AssetCatalog {{
{kind_consts}

	/** Id de cada SoundEvent (registrado como sorcerers:id; arquivo em sounds/GRUPO/id.ogg). */
	public static final String[] SOUNDS = {{
{sounds}
	}};
	/** Pasta dentro de sounds/ de cada som. */
	public static final String[] SOUND_GROUP = {{
{groups}
	}};
	/** Tipo (K_*) de cada som: define volume, alcance e variação de pitch em SfxLogic. */
	public static final byte[] SOUND_KIND = {{{kinds}}};
	/** Ids dos modelos GeckoLib (geo/id.geo.json, animations/id.animation.json, textures/fx/id.png). */
	public static final String[] MODELS = {{
{models}
	}};
	/** Por NPC (mesma ordem de Quests.NPC_KEYS): true = skin com braços Slim (3px). */
	public static final boolean[] NPC_SLIM = {{{slim}}};

{snd_consts}

{mdl_consts}

	private AssetCatalog() {{}}
}}
"""
    write_text(JAVA_OUT, text)


def gen_sounds_json():
    """Funde com o sounds.json existente: acrescenta os eventos da tabela, nunca apaga entradas feitas à mão."""
    path = os.path.join(ASSETS, "sounds.json")
    data = {}
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
    for sid, group, _kind, _desc, _terms in SOUNDS:
        data.setdefault(sid, {"sounds": [{"name": "sorcerers:%s/%s" % (group, sid)}]})
    write_text(path, json.dumps(data, indent=2) + "\n")


def gen_placeholder_ogg(path):
    if os.path.exists(path):
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        print("AVISO: ffmpeg não encontrado; sem placeholder .ogg em", path)
        return False
    subprocess.run([ffmpeg, "-v", "error", "-y", "-f", "lavfi", "-i", "anullsrc=r=44100:cl=mono", "-t", "0.2",
                    "-c:a", "libvorbis", "-ac", "1", path], check=True)
    return True


def gen_geo(mid):
    path = os.path.join(ASSETS, "geo", mid + ".geo.json")
    if os.path.exists(path):
        return
    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.sorcerers." + mid,
                "texture_width": 16, "texture_height": 16,
                "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 0.5, 0],
            },
            "bones": [{"name": "root", "pivot": [0, 0, 0],
                       "cubes": [{"origin": [-4, 0, -4], "size": [8, 8, 8], "uv": [0, 0]}]}],
        }],
    }
    write_text(path, json.dumps(geo, indent=2) + "\n")


def gen_anim(mid):
    path = os.path.join(ASSETS, "animations", mid + ".animation.json")
    if os.path.exists(path):
        return
    anim = {
        "format_version": "1.8.0",
        "animations": {"animation.%s.idle" % mid: {
            "loop": True, "animation_length": 2.0,
            "bones": {"root": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 360, 0]}}},
        }},
    }
    write_text(path, json.dumps(anim, indent=2) + "\n")


def gen_texture(mid, rgb):
    path = os.path.join(ASSETS, "textures", "fx", mid + ".png")
    if not os.path.exists(path):
        write_png_solid(path, rgb)


def read_ticked():
    ticked = set()
    if os.path.exists(TODO):
        with open(TODO, encoding="utf-8") as f:
            for line in f:
                m = re.match(r"- \[x\] `([^`]+)`", line)
                if m:
                    ticked.add(m.group(1))
    return ticked


def npc_names():
    try:
        with open(LANG_EN, encoding="utf-8") as f:
            lang = json.load(f)
    except OSError:
        lang = {}
    return {k: lang.get("entity.sorcerers.npc_" + k, k) for k, _ in NPCS}


def box(ticked, key, text):
    return "- [%s] `%s` %s" % ("x" if key in ticked else " ", key, text)


def gen_todo(force):
    ticked = set() if force else read_ticked()
    names = npc_names()
    sp = "src/main/resources/assets/sorcerers"
    out = []
    out.append("# ASSETS_TODO: arte externa da Fase 6B\n")
    out.append("Marque `[x]` ao concluir cada item (o script `tools/gen_asset_pipeline.py` preserva as marcações). "
               "Hoje cada item tem um **placeholder funcional** (som mudo, cubo 8×8×8 girando, textura de cor sólida): "
               "o jogo não quebra, e para entregar a arte definitiva basta **substituir o arquivo no mesmo caminho**, sem mexer em Java.\n")
    out.append("## Regras de formato\n")
    out.append("- **Sons:** `.ogg` Vorbis **Mono**, 44,1 kHz, **sem silêncio no início** (corte o começo no Audacity/ffmpeg). "
               "Estéreo não é posicional no Minecraft. Volume e alcance saem do tipo do som (`SfxLogic`), não do arquivo: normalize em torno de -3 dBFS.\n"
               "  - Exemplo ffmpeg: `ffmpeg -i entrada.mp3 -af silenceremove=start_periods=1:start_threshold=-50dB -ac 1 -ar 44100 -c:a libvorbis -q:a 4 saida.ogg`\n"
               "- **Modelos:** exporte do Blockbench com o plugin GeckoLib (`.geo.json`). O `identifier` do arquivo pode ser qualquer um; o jogo usa o caminho do arquivo.\n"
               "- **Animações:** `.animation.json` com uma animação em loop chamada exatamente `animation.<id>.idle` (é a que o jogo toca).\n"
               "- **Texturas dos modelos:** PNG em `textures/fx/<id>.png` (use o tamanho que o Blockbench indicar).\n"
               "- **Direitos autorais:** os SFX do anime e o conteúdo de terceiros pertencem aos detentores. Como todo o mapeamento está em `sounds.json` + `AssetCatalog`, "
               "trocar tudo por áudio royalty-free depois é só substituir os `.ogg`.\n")
    out.append("## 1. Sons (`.ogg` Mono)\n")
    out.append("Pasta base: `%s/sounds/<grupo>/<id>.ogg`. Termos de busca em inglês e japonês para achar o SFX original.\n" % sp)
    cur = None
    for sid, group, kind, desc, terms in SOUNDS:
        if group != cur:
            cur = group
            out.append("\n### %s\n" % group)
        out.append(box(ticked, "sound:" + sid, "`%s/sounds/%s/%s.ogg` (%s) %s. Buscar: %s" % (
            sp, group, sid, KIND_NAMES[kind], desc, " · ".join('"%s"' % t for t in terms))).replace("`sound:%s`" % sid, "`sound:%s`" % sid))
    out.append("\n## 2. Modelos GeckoLib\n")
    out.append("Cada modelo precisa de 3 arquivos: `%s/geo/<id>.geo.json`, `%s/animations/<id>.animation.json`, `%s/textures/fx/<id>.png`.\n" % (sp, sp, sp))
    for mid, group, _rgb, desc in MODELS:
        out.append(box(ticked, "model:" + mid, "%s: %s. Arquivos: `geo/%s.geo.json` · `animations/%s.animation.json` · `textures/fx/%s.png`" % (group, desc, mid, mid, mid)))
    out.append("\n## 3. Skins dos NPCs (64×64)\n")
    out.append("Caminho final: `%s/textures/entity/npc/<chave>.png`. Hoje cada NPC já tem uma skin original gerada por `tools/gen_npc_skins.py` (estilo uniforme), "
               "que continua como padrão enquanto você não substituir.\n" % sp)
    out.append("**Harmonia visual:** escolha todas do mesmo criador ou da mesma coleção (mesma densidade de sombreamento, paleta coerente, olhos/cabelo no mesmo estilo). "
               "Não misture skins ultradetalhadas com minimalistas. Confira a licença/crédito de cada skin e registre o autor abaixo.\n")
    out.append("**Braços:** depois de salvar a skin, se ela for **Slim (3px)** mude a flag do NPC em `NPCS` no script (`slim=True`) e rode-o; o jogo passa a usar o modelo Slim naquele NPC. "
               "Dica: numa skin Slim, a coluna mais à direita do braço (pixels x=54..55, y=20..31) é transparente.\n")
    out.append("**Páginas de skins com a tag Jujutsu Kaisen** (encontradas por pesquisa; os links de busca por personagem abaixo seguem o formato de cada site e não foram abertos um a um):\n")
    for u in SKIN_TAG_PAGES:
        out.append("- %s" % u)
    out.append("")
    for key, slim in NPCS:
        q = NPC_SEARCH[key]
        enc = q.replace(" ", "+")
        links = " · ".join("[%s](%s)" % (n, u.format(q=enc)) for n, u in SKIN_SITES)
        out.append(box(ticked, "npc:" + key, "**%s** → `%s/textures/entity/npc/%s.png` (braço: %s). Buscar \"%s\": %s. Skin escolhida/autor: _preencher_" % (
            names[key], sp, key, "Slim" if slim else "Classic", q, links)))
    out.append("\n## 4. Ligações que ficam para as próximas etapas\n")
    out.append("- Disparar cada som na técnica correspondente: `Sfx.play(...)` (servidor) e `UiSfx` (cliente, sons de UI) já existem; a ligação por técnica entra nos lotes da Etapa 4, "
               "e `ui_unlock_node`/`ui_select_skill` na Etapa 2.\n"
               "- Gerar cada modelo em jogo: `GeoFxEntity.spawn(...)` com o `MDL_*` correspondente. Armas seguradas na mão (martelo, revólver, cutelo, lâminas) "
               "viram `GeoItem` no lote da respectiva técnica.\n")
    write_text(TODO, "\n".join(out) + "\n")


def main():
    force = "--force-todo" in sys.argv
    gen_java()
    gen_sounds_json()
    made = 0
    for sid, group, *_ in SOUNDS:
        made += gen_placeholder_ogg(os.path.join(ASSETS, "sounds", group, sid + ".ogg"))
    for mid, _group, rgb, _desc in MODELS:
        gen_geo(mid)
        gen_anim(mid)
        gen_texture(mid, rgb)
    gen_todo(force)
    print("OK: %d sons, %d modelos, %d placeholders .ogg novos" % (len(SOUNDS), len(MODELS), made))


if __name__ == "__main__":
    main()
