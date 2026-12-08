# ASSETS_TODO: arte externa da Fase 6B

Marque `[x]` ao concluir cada item (o script `tools/gen_asset_pipeline.py` preserva as marcações). Hoje cada item tem um **placeholder funcional** (som mudo, cubo 8×8×8 girando, textura de cor sólida): o jogo não quebra, e para entregar a arte definitiva basta **substituir o arquivo no mesmo caminho**, sem mexer em Java.

## Regras de formato

- **Sons:** `.ogg` Vorbis **Mono**, 44,1 kHz, **sem silêncio no início** (corte o começo no Audacity/ffmpeg). Estéreo não é posicional no Minecraft. Volume e alcance saem do tipo do som (`SfxLogic`), não do arquivo: normalize em torno de -3 dBFS.
  - Exemplo ffmpeg: `ffmpeg -i entrada.mp3 -af silenceremove=start_periods=1:start_threshold=-50dB -ac 1 -ar 44100 -c:a libvorbis -q:a 4 saida.ogg`
- **Modelos:** exporte do Blockbench com o plugin GeckoLib (`.geo.json`). O `identifier` do arquivo pode ser qualquer um; o jogo usa o caminho do arquivo.
- **Animações:** `.animation.json` com uma animação em loop chamada exatamente `animation.<id>.idle` (é a que o jogo toca).
- **Texturas dos modelos:** PNG em `textures/fx/<id>.png` (use o tamanho que o Blockbench indicar).
- **Direitos autorais:** os SFX do anime e o conteúdo de terceiros pertencem aos detentores. Como todo o mapeamento está em `sounds.json` + `AssetCatalog`, trocar tudo por áudio royalty-free depois é só substituir os `.ogg`.

## 1. Sons (`.ogg` Mono)

Pasta base: `src/main/resources/assets/sorcerers/sounds/<grupo>/<id>.ogg`. Termos de busca em inglês e japonês para achar o SFX original.


### general

- [x] `sound:ce_activate` `src/main/resources/assets/sorcerers/sounds/general/ce_activate.ogg` (CAST) Ativação da aura de Energia Amaldiçoada. Buscar: "JJK cursed energy activate SFX" · "呪力 発動 効果音"
- [x] `sound:ce_hit_light` `src/main/resources/assets/sorcerers/sounds/general/ce_hit_light.ogg` (LIGHT) Impacto físico leve com energia. Buscar: "JJK punch impact SFX" · "呪術廻戦 打撃音 効果音"
- [x] `sound:ce_hit_heavy` `src/main/resources/assets/sorcerers/sounds/general/ce_hit_heavy.ogg` (HEAVY) Impacto físico pesado com energia. Buscar: "JJK heavy hit cursed energy impact SFX" · "呪術廻戦 重い打撃 効果音"
- [x] `sound:black_flash` `src/main/resources/assets/sorcerers/sounds/general/black_flash.ogg` (BIG) Black Flash (Kokusen), o som icônico. Buscar: "JJK Black Flash SFX" · "黒閃 効果音"
- [x] `sound:ui_unlock_node` `src/main/resources/assets/sorcerers/sounds/general/ui_unlock_node.ogg` (UI) Desbloqueio de nó na Árvore de Técnicas. Buscar: "RPG skill unlock chime SFX" · "スキル解放 効果音"
- [x] `sound:ui_select_skill` `src/main/resources/assets/sorcerers/sounds/general/ui_select_skill.ogg` (UI) Troca de slot na HUD. Buscar: "UI select click soft SFX" · "セレクト 決定音 効果音"

### speech

- [x] `sound:speech_cast_echo` `src/main/resources/assets/sorcerers/sounds/speech/speech_cast_echo.ogg` (CAST) Inumaki: eco da Fala Amaldiçoada. Buscar: "Inumaki cursed speech SFX" · "狗巻棘 呪言 効果音"
- [x] `sound:speech_impact_stun` `src/main/resources/assets/sorcerers/sounds/speech/speech_impact_stun.ogg` (HEAVY) Inumaki: impacto sônico que paralisa. Buscar: "Inumaki Don't move cursed speech impact SFX" · "呪言 動くな 効果音"
- [x] `sound:speech_throat_recoil` `src/main/resources/assets/sorcerers/sounds/speech/speech_throat_recoil.ogg` (LIGHT) Inumaki: recuo/dano na garganta do usuário. Buscar: "Inumaki coughing blood SFX" · "狗巻棘 吐血 効果音"

### projection

- [x] `sound:projection_dash` `src/main/resources/assets/sorcerers/sounds/projection/projection_dash.ogg` (CAST) Zenin: avanço em 24 quadros (filme/obturador). Buscar: "Naoya Zenin Projection Sorcery SFX" · "禪院直哉 投射呪法 効果音"
- [x] `sound:projection_freeze_glass` `src/main/resources/assets/sorcerers/sounds/projection/projection_freeze_glass.ogg` (LIGHT) Zenin: alvo preso no quadro. Buscar: "JJK Projection Sorcery freeze frame SFX" · "投射呪法 フリーズ 効果音"
- [x] `sound:projection_shatter` `src/main/resources/assets/sorcerers/sounds/projection/projection_shatter.ogg` (HEAVY) Zenin: quebra do quadro. Buscar: "glass shatter SFX JJK" · "ガラス 割れる 効果音"

### limitless

- [x] `sound:limitless_infinity_hum` `src/main/resources/assets/sorcerers/sounds/limitless/limitless_infinity_hum.ogg` (AMBIENT) Gojo: zumbido sutil do Infinito. Buscar: "Gojo Infinity SFX" · "無下限呪術 効果音"
- [x] `sound:limitless_blue_pull` `src/main/resources/assets/sorcerers/sounds/limitless/limitless_blue_pull.ogg` (CAST) Gojo: Azul (Ao), atração. Buscar: "Gojo Blue Cursed Technique Lapse SFX" · "術式順転 蒼 効果音"
- [x] `sound:limitless_red_blast` `src/main/resources/assets/sorcerers/sounds/limitless/limitless_red_blast.ogg` (EXPLOSION) Gojo: Vermelho (Aka), repulsão. Buscar: "Gojo Red Cursed Technique Reversal SFX" · "術式反転 赫 効果音"
- [x] `sound:limitless_purple_fire` `src/main/resources/assets/sorcerers/sounds/limitless/limitless_purple_fire.ogg` (EXPLOSION) Gojo: Roxo Oco (Murasaki). Buscar: "Hollow Purple sound effect" · "虚式 茈 効果音"
- [x] `sound:limitless_blue_charge` `src/main/resources/assets/sorcerers/sounds/limitless/limitless_blue_charge.ogg` (CAST) Gojo: carga/implosão do Azul (sintetizado). Buscar: "Gojo Blue charge SFX" · "蒼 溜め 効果音"
- [x] `sound:limitless_blue_loop` `src/main/resources/assets/sorcerers/sounds/limitless/limitless_blue_loop.ogg` (AMBIENT) Gojo: laço do Azul ativo (sintetizado). Buscar: "Gojo Blue loop hum SFX" · "蒼 持続 効果音"
- [x] `sound:limitless_red_charge` `src/main/resources/assets/sorcerers/sounds/limitless/limitless_red_charge.ogg` (CAST) Gojo: carga do Vermelho (sintetizado). Buscar: "Gojo Red charge SFX" · "赫 溜め 効果音"
- [x] `sound:limitless_red_impact` `src/main/resources/assets/sorcerers/sounds/limitless/limitless_red_impact.ogg` (EXPLOSION) Gojo: impacto do Vermelho (sintetizado). Buscar: "Gojo Red impact SFX" · "赫 着弾 効果音"
- [x] `sound:limitless_purple_charge` `src/main/resources/assets/sorcerers/sounds/limitless/limitless_purple_charge.ogg` (CAST) Gojo: fusão do Roxo Oco (sintetizado). Buscar: "Hollow Purple charge SFX" · "茈 溜め 効果音"

### blood

- [x] `sound:blood_condense` `src/main/resources/assets/sorcerers/sounds/blood/blood_condense.ogg` (CAST) Kamo: Convergência (sangue se condensa). Buscar: "Choso Blood Manipulation SFX" · "脹相 赤血操術 効果音"
- [x] `sound:blood_piercing_shot` `src/main/resources/assets/sorcerers/sounds/blood/blood_piercing_shot.ogg` (CAST) Kamo: disparo do Sangue Perfurante. Buscar: "Piercing Blood SFX" · "穿血 効果音"
- [x] `sound:blood_splash` `src/main/resources/assets/sorcerers/sounds/blood/blood_splash.ogg` (LIGHT) Kamo: impacto líquido denso. Buscar: "blood splash SFX" · "血 飛沫 効果音"

### nobara

- [x] `sound:nobara_hammer_hit` `src/main/resources/assets/sorcerers/sounds/nobara/nobara_hammer_hit.ogg` (HEAVY) Nobara: martelo batendo no prego. Buscar: "Nobara hammer nail SFX" · "釘崎野薔薇 芻霊呪法 効果音"
- [x] `sound:nobara_nail_fly` `src/main/resources/assets/sorcerers/sounds/nobara/nobara_nail_fly.ogg` (LIGHT) Nobara: prego projétil. Buscar: "Nobara nail projectile SFX" · "釘 飛ぶ 効果音"
- [x] `sound:nobara_hairpin_explode` `src/main/resources/assets/sorcerers/sounds/nobara/nobara_hairpin_explode.ogg` (EXPLOSION) Nobara: Hairpin (簪). Buscar: "Nobara Hairpin SFX" · "簪 釘崎 効果音"
- [x] `sound:nobara_resonance` `src/main/resources/assets/sorcerers/sounds/nobara/nobara_resonance.ogg` (CAST) Nobara: Ressonância. Buscar: "Nobara Resonance SFX" · "共鳴り 効果音"

### shrine

- [x] `sound:shrine_dismantle` `src/main/resources/assets/sorcerers/sounds/shrine/shrine_dismantle.ogg` (CAST) Sukuna: Desmantelar (解). Buscar: "Sukuna Dismantle sound effect" · "両面宿儺 解 効果音"
- [x] `sound:shrine_cleave_multi` `src/main/resources/assets/sorcerers/sounds/shrine/shrine_cleave_multi.ogg` (HEAVY) Sukuna: Rasgar (捌). Buscar: "Sukuna Cleave SFX" · "両面宿儺 捌 効果音"
- [x] `sound:shrine_fuga_ignite` `src/main/resources/assets/sorcerers/sounds/shrine/shrine_fuga_ignite.ogg` (CAST) Sukuna: ignição da Fuga. Buscar: "Sukuna Fuga SFX" · "開 フーガ 効果音"
- [x] `sound:shrine_fuga_explosion` `src/main/resources/assets/sorcerers/sounds/shrine/shrine_fuga_explosion.ogg` (EXPLOSION) Sukuna: explosão da Fuga. Buscar: "Sukuna Fuga explosion SFX" · "フーガ 爆発 効果音"

### ratio

- [x] `sound:ratio_mark_lock` `src/main/resources/assets/sorcerers/sounds/ratio/ratio_mark_lock.ogg` (LIGHT) Nanami: marcação da linha 7:3. Buscar: "Nanami Ratio Technique SFX" · "七海建人 十劫 効果音"
- [x] `sound:ratio_crit_slash` `src/main/resources/assets/sorcerers/sounds/ratio/ratio_crit_slash.ogg` (HEAVY) Nanami: corte crítico. Buscar: "Nanami critical slash SFX" · "七海建人 瓦落瓦落 効果音"

### construction

- [x] `sound:construction_materialize` `src/main/resources/assets/sorcerers/sounds/construction/construction_materialize.ogg` (CAST) Mai: criação de matéria. Buscar: "Mai Zenin Construction SFX" · "禪院真依 構築術式 効果音"
- [x] `sound:construction_gunshot` `src/main/resources/assets/sorcerers/sounds/construction/construction_gunshot.ogg` (HEAVY) Mai: disparo do revólver. Buscar: "revolver gunshot SFX Mai Zenin" · "リボルバー 発砲音 効果音"
- [x] `sound:construction_reload` `src/main/resources/assets/sorcerers/sounds/construction/construction_reload.ogg` (LIGHT) Mai: recarga do revólver. Buscar: "revolver reload SFX" · "リボルバー 装填 効果音"

### boogie

- [x] `sound:boogie_clap` `src/main/resources/assets/sorcerers/sounds/boogie/boogie_clap.ogg` (HEAVY) Todo: a palma icônica. Buscar: "Todo Boogie Woogie clap sound effect" · "東堂葵 不義遊戯 効果音"
- [x] `sound:boogie_swap_whoosh` `src/main/resources/assets/sorcerers/sounds/boogie/boogie_swap_whoosh.ogg` (CAST) Todo: troca instantânea de posição. Buscar: "Boogie Woogie swap SFX" · "不義遊戯 入れ替え 効果音"

### jogo

- [x] `sound:jogo_fire_burst` `src/main/resources/assets/sorcerers/sounds/jogo/jogo_fire_burst.ogg` (EXPLOSION) Jogo: rajada de fogo. Buscar: "Jogo fire SFX" · "漏瑚 火 効果音"
- [x] `sound:jogo_volcano_erupt` `src/main/resources/assets/sorcerers/sounds/jogo/jogo_volcano_erupt.ogg` (EXPLOSION) Jogo: mini vulcão (Coffin of the Iron Mountain). Buscar: "Jogo Coffin of the Iron Mountain SFX" · "蓋棺鉄囲山 効果音"
- [x] `sound:jogo_insect_buzz` `src/main/resources/assets/sorcerers/sounds/jogo/jogo_insect_buzz.ogg` (AMBIENT) Jogo: insetos de brasa. Buscar: "Jogo ember insects SFX" · "火礫蟲 効果音"
- [x] `sound:jogo_meteor_fall` `src/main/resources/assets/sorcerers/sounds/jogo/jogo_meteor_fall.ogg` (EXPLOSION) Jogo: Maximum: Meteor. Buscar: "Jogo Maximum Meteor SFX" · "極ノ番 隕 効果音"

### hanami

- [x] `sound:hanami_roots_emerge` `src/main/resources/assets/sorcerers/sounds/hanami/hanami_roots_emerge.ogg` (CAST) Hanami: raízes emergindo. Buscar: "Hanami roots SFX" · "花御 木 効果音"
- [x] `sound:hanami_bud_hit` `src/main/resources/assets/sorcerers/sounds/hanami/hanami_bud_hit.ogg` (LIGHT) Hanami: broto amaldiçoado acerta. Buscar: "Hanami cursed bud SFX" · "花御 蕾 効果音"
- [x] `sound:hanami_pollen_calm` `src/main/resources/assets/sorcerers/sounds/hanami/hanami_pollen_calm.ogg` (AMBIENT) Hanami: pólen calmante. Buscar: "Hanami flower field SFX" · "花御 花畑 効果音"

## 2. Modelos GeckoLib

Cada modelo precisa de 3 arquivos: `src/main/resources/assets/sorcerers/geo/<id>.geo.json`, `src/main/resources/assets/sorcerers/animations/<id>.animation.json`, `src/main/resources/assets/sorcerers/textures/fx/<id>.png`.

- [x] `model:cursed_speech_wave` speech: Inumaki: anel/onda sonora 3D expansiva (opcional; pode ser híbrido com partículas). Arquivos: `geo/cursed_speech_wave.geo.json` · `animations/cursed_speech_wave.animation.json` · `textures/fx/cursed_speech_wave.png`
- [x] `model:projection_frame` projection: Zenin: painel/quadro translúcido de 24fps onde o alvo fica congelado. Arquivos: `geo/projection_frame.geo.json` · `animations/projection_frame.animation.json` · `textures/fx/projection_frame.png`
- [x] `model:limitless_blue` limitless: Gojo: esfera/núcleo Azul, rotação e pulsação. Arquivos: `geo/limitless_blue.geo.json` · `animations/limitless_blue.animation.json` · `textures/fx/limitless_blue.png`
- [x] `model:limitless_red` limitless: Gojo: esfera/núcleo Vermelho, rotação e pulsação. Arquivos: `geo/limitless_red.geo.json` · `animations/limitless_red.animation.json` · `textures/fx/limitless_red.png`
- [x] `model:limitless_purple` limitless: Gojo: esfera/núcleo Roxo, rotação e pulsação. Arquivos: `geo/limitless_purple.geo.json` · `animations/limitless_purple.animation.json` · `textures/fx/limitless_purple.png`
- [x] `model:blood_orb` blood: Kamo: esfera de sangue convergente. Arquivos: `geo/blood_orb.geo.json` · `animations/blood_orb.animation.json` · `textures/fx/blood_orb.png`
- [x] `model:blood_piercing_beam` blood: Kamo: projétil/jato fino de Sangue Perfurante. Arquivos: `geo/blood_piercing_beam.geo.json` · `animations/blood_piercing_beam.animation.json` · `textures/fx/blood_piercing_beam.png`
- [x] `model:blood_blade` blood: Kamo: lâmina de sangue coagulado. Arquivos: `geo/blood_blade.geo.json` · `animations/blood_blade.animation.json` · `textures/fx/blood_blade.png`
- [x] `model:straw_doll_hammer` nobara: Nobara: martelo. Arquivos: `geo/straw_doll_hammer.geo.json` · `animations/straw_doll_hammer.animation.json` · `textures/fx/straw_doll_hammer.png`
- [x] `model:straw_doll_nail` nobara: Nobara: prego projétil. Arquivos: `geo/straw_doll_nail.geo.json` · `animations/straw_doll_nail.animation.json` · `textures/fx/straw_doll_nail.png`
- [x] `model:straw_doll_puppet` nobara: Nobara: boneco de palha para a Ressonância. Arquivos: `geo/straw_doll_puppet.geo.json` · `animations/straw_doll_puppet.animation.json` · `textures/fx/straw_doll_puppet.png`
- [x] `model:shrine_slash_arc` shrine: Sukuna: arco de corte visível (opcional). Arquivos: `geo/shrine_slash_arc.geo.json` · `animations/shrine_slash_arc.animation.json` · `textures/fx/shrine_slash_arc.png`
- [x] `model:fuga_flame_arrow` shrine: Sukuna: flecha de fogo (Fuga). Arquivos: `geo/fuga_flame_arrow.geo.json` · `animations/fuga_flame_arrow.animation.json` · `textures/fx/fuga_flame_arrow.png`
- [x] `model:ratio_cleaver` ratio: Nanami: cutelo envolto em faixas. Arquivos: `geo/ratio_cleaver.geo.json` · `animations/ratio_cleaver.animation.json` · `textures/fx/ratio_cleaver.png`
- [x] `model:ratio_line_marker` ratio: Nanami: marcador visual da linha 7:3 no alvo. Arquivos: `geo/ratio_line_marker.geo.json` · `animations/ratio_line_marker.animation.json` · `textures/fx/ratio_line_marker.png`
- [x] `model:construction_revolver` construction: Mai: revólver. Arquivos: `geo/construction_revolver.geo.json` · `animations/construction_revolver.animation.json` · `textures/fx/construction_revolver.png`
- [x] `model:construction_bullet` construction: Mai: projétil de energia/chumbo. Arquivos: `geo/construction_bullet.geo.json` · `animations/construction_bullet.animation.json` · `textures/fx/construction_bullet.png`
- [x] `model:construction_blade` construction: Mai: arma/item construído. Arquivos: `geo/construction_blade.geo.json` · `animations/construction_blade.animation.json` · `textures/fx/construction_blade.png`
- [x] `model:jogo_ember_insect` jogo: Jogo: inseto de brasa voador. Arquivos: `geo/jogo_ember_insect.geo.json` · `animations/jogo_ember_insect.animation.json` · `textures/fx/jogo_ember_insect.png`
- [x] `model:jogo_volcano_vent` jogo: Jogo: mini vulcão que brota no chão/parede. Arquivos: `geo/jogo_volcano_vent.geo.json` · `animations/jogo_volcano_vent.animation.json` · `textures/fx/jogo_volcano_vent.png`
- [x] `model:jogo_meteor` jogo: Jogo: meteoro máximo. Arquivos: `geo/jogo_meteor.geo.json` · `animations/jogo_meteor.animation.json` · `textures/fx/jogo_meteor.png`
- [x] `model:hanami_root_spike` hanami: Hanami: raízes/espinhos emergindo do solo. Arquivos: `geo/hanami_root_spike.geo.json` · `animations/hanami_root_spike.animation.json` · `textures/fx/hanami_root_spike.png`
- [x] `model:hanami_cursed_bud` hanami: Hanami: broto amaldiçoado projétil. Arquivos: `geo/hanami_cursed_bud.geo.json` · `animations/hanami_cursed_bud.animation.json` · `textures/fx/hanami_cursed_bud.png`
- [x] `model:hanami_flower_field` hanami: Hanami: flores de efeito visual no chão. Arquivos: `geo/hanami_flower_field.geo.json` · `animations/hanami_flower_field.animation.json` · `textures/fx/hanami_flower_field.png`

## 3. Skins dos NPCs (64×64)

Caminho final: `src/main/resources/assets/sorcerers/textures/entity/npc/<chave>.png`. Hoje cada NPC já tem uma skin original gerada por `tools/gen_npc_skins.py` (estilo uniforme), que continua como padrão enquanto você não substituir.

**Harmonia visual:** escolha todas do mesmo criador ou da mesma coleção (mesma densidade de sombreamento, paleta coerente, olhos/cabelo no mesmo estilo). Não misture skins ultradetalhadas com minimalistas. Confira a licença/crédito de cada skin e registre o autor abaixo.

**Braços:** depois de salvar a skin, se ela for **Slim (3px)** mude a flag do NPC em `NPCS` no script (`slim=True`) e rode-o; o jogo passa a usar o modelo Slim naquele NPC. Dica: numa skin Slim, a coluna mais à direita do braço (pixels x=54..55, y=20..31) é transparente.

**Páginas de skins com a tag Jujutsu Kaisen** (encontradas por pesquisa; os links de busca por personagem abaixo seguem o formato de cada site e não foram abertos um a um):

- https://www.mc-mod.net/skins/tag/jujutsu-kaisen/
- https://www.planetminecraft.com/jam/jjk/

- [x] `npc:mentor` **Satoru Gojo** → `src/main/resources/assets/sorcerers/textures/entity/npc/mentor.png` (braço: Classic). Buscar "Satoru Gojo 五条悟": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Satoru+Gojo+五条悟/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Satoru+Gojo+五条悟) · [NameMC](https://namemc.com/minecraft-skins/search?q=Satoru+Gojo+五条悟). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:principal` **Masamichi Yaga** → `src/main/resources/assets/sorcerers/textures/entity/npc/principal.png` (braço: Classic). Buscar "Masamichi Yaga 夜蛾正道": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Masamichi+Yaga+夜蛾正道/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Masamichi+Yaga+夜蛾正道) · [NameMC](https://namemc.com/minecraft-skins/search?q=Masamichi+Yaga+夜蛾正道). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:barrier_master` **Atsuya Kusakabe** → `src/main/resources/assets/sorcerers/textures/entity/npc/barrier_master.png` (braço: Classic). Buscar "Jujutsu barrier master": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Jujutsu+barrier+master/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Jujutsu+barrier+master) · [NameMC](https://namemc.com/minecraft-skins/search?q=Jujutsu+barrier+master). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:rct_master` **Shoko Ieiri** → `src/main/resources/assets/sorcerers/textures/entity/npc/rct_master.png` (braço: Slim). Buscar "Shoko Ieiri 家入硝子": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Shoko+Ieiri+家入硝子/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Shoko+Ieiri+家入硝子) · [NameMC](https://namemc.com/minecraft-skins/search?q=Shoko+Ieiri+家入硝子). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:domain_master` **Yuki Tsukumo** → `src/main/resources/assets/sorcerers/textures/entity/npc/domain_master.png` (braço: Slim). Buscar "Jujutsu sorcerer gold hair": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Jujutsu+sorcerer+gold+hair/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Jujutsu+sorcerer+gold+hair) · [NameMC](https://namemc.com/minecraft-skins/search?q=Jujutsu+sorcerer+gold+hair). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:megumi` **Megumi Fushiguro** → `src/main/resources/assets/sorcerers/textures/entity/npc/megumi.png` (braço: Classic). Buscar "Megumi Fushiguro 伏黒恵": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Megumi+Fushiguro+伏黒恵/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Megumi+Fushiguro+伏黒恵) · [NameMC](https://namemc.com/minecraft-skins/search?q=Megumi+Fushiguro+伏黒恵). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:nobara` **Nobara Kugisaki** → `src/main/resources/assets/sorcerers/textures/entity/npc/nobara.png` (braço: Slim). Buscar "Nobara Kugisaki 釘崎野薔薇": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Nobara+Kugisaki+釘崎野薔薇/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Nobara+Kugisaki+釘崎野薔薇) · [NameMC](https://namemc.com/minecraft-skins/search?q=Nobara+Kugisaki+釘崎野薔薇). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:yuji` **Yuji Itadori** → `src/main/resources/assets/sorcerers/textures/entity/npc/yuji.png` (braço: Classic). Buscar "Yuji Itadori 虎杖悠仁": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Yuji+Itadori+虎杖悠仁/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Yuji+Itadori+虎杖悠仁) · [NameMC](https://namemc.com/minecraft-skins/search?q=Yuji+Itadori+虎杖悠仁). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:maki` **Maki Zenin** → `src/main/resources/assets/sorcerers/textures/entity/npc/maki.png` (braço: Slim). Buscar "Maki Zenin 禪院真希": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Maki+Zenin+禪院真希/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Maki+Zenin+禪院真希) · [NameMC](https://namemc.com/minecraft-skins/search?q=Maki+Zenin+禪院真希). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:toge` **Toge Inumaki** → `src/main/resources/assets/sorcerers/textures/entity/npc/toge.png` (braço: Classic). Buscar "Toge Inumaki 狗巻棘": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Toge+Inumaki+狗巻棘/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Toge+Inumaki+狗巻棘) · [NameMC](https://namemc.com/minecraft-skins/search?q=Toge+Inumaki+狗巻棘). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:panda` **Panda** → `src/main/resources/assets/sorcerers/textures/entity/npc/panda.png` (braço: Classic). Buscar "Panda パンダ": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Panda+パンダ/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Panda+パンダ) · [NameMC](https://namemc.com/minecraft-skins/search?q=Panda+パンダ). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:nanami` **Kento Nanami** → `src/main/resources/assets/sorcerers/textures/entity/npc/nanami.png` (braço: Classic). Buscar "Kento Nanami 七海建人": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Kento+Nanami+七海建人/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Kento+Nanami+七海建人) · [NameMC](https://namemc.com/minecraft-skins/search?q=Kento+Nanami+七海建人). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:ijichi` **Kiyotaka Ijichi** → `src/main/resources/assets/sorcerers/textures/entity/npc/ijichi.png` (braço: Classic). Buscar "Kiyotaka Ijichi 伊地知潔高": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Kiyotaka+Ijichi+伊地知潔高/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Kiyotaka+Ijichi+伊地知潔高) · [NameMC](https://namemc.com/minecraft-skins/search?q=Kiyotaka+Ijichi+伊地知潔高). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:junpei` **Junpei Yoshino** → `src/main/resources/assets/sorcerers/textures/entity/npc/junpei.png` (braço: Classic). Buscar "Junpei Yoshino 吉野順平": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Junpei+Yoshino+吉野順平/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Junpei+Yoshino+吉野順平) · [NameMC](https://namemc.com/minecraft-skins/search?q=Junpei+Yoshino+吉野順平). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:kurogane` **Daigo Kurogane** → `src/main/resources/assets/sorcerers/textures/entity/npc/kurogane.png` (braço: Classic). Buscar "Jujutsu renegade sorcerer": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Jujutsu+renegade+sorcerer/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Jujutsu+renegade+sorcerer) · [NameMC](https://namemc.com/minecraft-skins/search?q=Jujutsu+renegade+sorcerer). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:nezumi` **Mio Nezumi** → `src/main/resources/assets/sorcerers/textures/entity/npc/nezumi.png` (braço: Slim). Buscar "Jujutsu renegade sorcerer purple hair": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Jujutsu+renegade+sorcerer+purple+hair/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Jujutsu+renegade+sorcerer+purple+hair) · [NameMC](https://namemc.com/minecraft-skins/search?q=Jujutsu+renegade+sorcerer+purple+hair). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:todo` **Aoi Todo** → `src/main/resources/assets/sorcerers/textures/entity/npc/todo.png` (braço: Classic). Buscar "Aoi Todo 東堂葵": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Aoi+Todo+東堂葵/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Aoi+Todo+東堂葵) · [NameMC](https://namemc.com/minecraft-skins/search?q=Aoi+Todo+東堂葵). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:mai` **Mai Zenin** → `src/main/resources/assets/sorcerers/textures/entity/npc/mai.png` (braço: Slim). Buscar "Mai Zenin 禪院真依": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Mai+Zenin+禪院真依/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Mai+Zenin+禪院真依) · [NameMC](https://namemc.com/minecraft-skins/search?q=Mai+Zenin+禪院真依). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:kamo` **Noritoshi Kamo** → `src/main/resources/assets/sorcerers/textures/entity/npc/kamo.png` (braço: Classic). Buscar "Noritoshi Kamo 加茂憲紀": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Noritoshi+Kamo+加茂憲紀/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Noritoshi+Kamo+加茂憲紀) · [NameMC](https://namemc.com/minecraft-skins/search?q=Noritoshi+Kamo+加茂憲紀). Skin: original, gerada por `tools/gen_npc_skins.py`
- [x] `npc:miwa` **Kasumi Miwa** → `src/main/resources/assets/sorcerers/textures/entity/npc/miwa.png` (braço: Slim). Buscar "Kasumi Miwa 三輪霞": [Minecraft Skins (Skindex)](https://www.minecraftskins.com/search/skin/Kasumi+Miwa+三輪霞/1/) · [Planet Minecraft](https://www.planetminecraft.com/skins/?keywords=Kasumi+Miwa+三輪霞) · [NameMC](https://namemc.com/minecraft-skins/search?q=Kasumi+Miwa+三輪霞). Skin: original, gerada por `tools/gen_npc_skins.py`

## 4. Ligações que ficam para as próximas etapas

- [x] Som por técnica: `logic/TechSounds` (conjuração por família e habilidade, impacto por família) tocado por `Sfx.play` em `InnateTechniques.use` e `TechIndicators.hit`; as entidades físicas (orbes do Ilimitado, Supernova, Fuga, Meteoro) tocam os próprios sons. `ui_unlock_node`/`ui_select_skill` já tocam pela UI.
- [x] Modelo em jogo: `Vfx.onFx` chama `GeoFxEntity.spawn(...)` com o `MDL_*` de `TechVisuals`; os 24 modelos saem de `tools/asset_producer/presets_fx.py` com glowmask (`AutoGlowingGeoLayer` no `GeoFxRenderer`).
- Armas seguradas na mão (martelo, revólver, cutelo, lâminas) como `GeoItem` próprio: fica para um lote futuro (hoje aparecem como efeito).

