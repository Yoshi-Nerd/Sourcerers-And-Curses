# Sorcerers and Curses: contexto essencial
<!-- Mantenha este arquivo CURTO (< 80 linhas). Ele é carregado automaticamente em toda conversa. -->

Mod RPG inspirado em Jujutsu Kaisen (sem transformações), com progressão no estilo Dragon Mine Z: questline, modo história, técnicas, raças/clãs, classes. Responder sempre em português.

<!-- SHARED:START -->
## Stack
- Minecraft 1.21.1 | Fabric (Loom), mapeamentos Mojang | Java 21
- Mod ID: `sorcerers` | Pacote raiz: `com.sorcerersandcurses`
- Fontes separadas: `src/main` (servidor + comum) e `src/client` (só cliente)

## Mapa do código
- `logic/` — lógica PURA, sem Minecraft, com JUnit (Origins, Techniques, TechniqueTree, CrowdControlLogic, EnergyLogic, Progression, SorcererData, TechniqueDamage, ClassTree, SkillTree, BindingVows, ApexLogic, DomainLogic, Quests, MentorQuests, MissionBoard, ArsenalShop, SiteLayout, Difficulty, FortuneLogic, RecommendedLevel, EnemyStats, SpawnBoost)
- `technique/` — técnicas, Pulso, marcas, zonas, entidades, Domínios e Ápice (InnateTechniques, PlayerTechniques, SkillActiveTechniques, ApexTechniques, ActiveDomains, CursedSpiritEntity)
- `quest/` — eventos/mundo/NPCs/Sparring/Cortina das missões principais e secundárias (QuestEvents, QuestWorld, QuestNpcEntity, SparringEntity, SparringEvents, CurtainEvents, QuestBossBars)
- `world/` — Escola Jujutsu, bioma Cidade Moderna (`sorcerers:cursed_city`), Santuários Selados, `WorldSitesData` (guarda a dificuldade global) e `ExtraSpawns`
- `player/` — attachment do jogador, eventos, regras de raça/clã/classe, graus de mobs, invocações, dificuldade e Permadeath (OriginRules, MobGradeEvents, Summons, ServerEvents, DifficultyRules)
- `item/` — 10 ferramentas amaldiçoadas (CursedTools; a Lança é `GeoCursedToolItem`), Uniforme Jujutsu, Venda do Gojo e Talismã da Fortuna (`FortuneTalismanItem`) em GeckoLib, ArsenalEvents e itens de admin
- `net/` — payloads (Action C2S; Sheet/Energy/Fx/Domain/SkillTree/Banner/Curtain S2C); PROTOCOL_VERSION em ModNetworking
- `command/` — comandos `/sc` de teste
- `mixin/` — mixins de servidor (ex.: `MonsterCapMixin`, teto de hostis ×1,4); `client/mixin/` — de cliente
- `client/` — HUD (`HudAnchor` alinha a pilha da mira; `RecLevelLabel` = "Nv. rec."), telas (ficha, criação, técnicas, missões/secundárias, árvores, diálogo RPG, Arsenal), renderers (DomainRenderer, QuestNpcRenderer, CursedSpiritRenderer, SparringRenderer, MobHealthOverlay)
- `gametest/` — testes em jogo (`.\gradlew.bat runGametest`)
- `assets/sorcerers/` (lang pt_br/en_us, models, textures) e `data/sorcerers/`
- `docs/ESTADO_ATUAL.md` — checkpoint atualizado do projeto (**leia no início de conversas novas**); `docs/BALANCEAMENTO.md` — números; `docs/ROADMAP.md`, `docs/PATCH_NOTES.md` e `docs/PARALELO.md` (coordenação Antigravity + Claude Code)

## Prioridade constante: desempenho
- Nenhuma alocação no tick nem por quadro de HUD; laços indexados, arrays de tamanho fixo, textos em cache.
- Lógica por eventos (dano, morte, ataque), não por polling; passo de 5 ticks por jogador.
- Buscas de área com listas reaproveitadas; nada pesado na thread do cliente.
- Lógica de jogo no servidor; cliente só exibe. Payloads sem String.

## Convenções
- Ids de registro em snake_case; classes em PascalCase; ids de técnica/raça/clã são formato salvo: NUNCA reordene, só acrescente (e suba FORMAT_VERSION / PROTOCOL_VERSION quando mudar).
- Textos sempre via lang em `pt_br.json` e `en_us.json` (o LangTest exige as mesmas chaves).
- Números novos entram em `docs/BALANCEAMENTO.md`; todo comportamento de lógica ganha teste JUnit; o que roda no mundo ganha gametest.
- História, arcos, NPCs, 4 clãs canônicos (`Inumaki`, `Zenin`, `Gojo`, `Kamo`), 2 origens de Receptáculo (`Maldição Especial`, `Sukuna`) e 11 famílias inatas canônicas (6 ativas + 3 passivas na Árvore da Técnica) seguem Jujutsu Kaisen (skins 64×64 via `tools/gen_npc_skins.py`).
- Trabalho paralelo (Antigravity + Claude Code): leia `docs/PARALELO.md` antes de editar; trabalhe em worktree/branch própria e não altere arquivos travados pelo outro agente (`FORMAT_VERSION`, `PROTOCOL_VERSION` e `docs/ESTADO_ATUAL.md` só na integração). Ao atualizar este bloco, rode `.\tools\sync_agents.ps1`.
- Não criar PR nem commit sem o usuário pedir.

## VFX e animações (obrigatório em toda técnica nova ou refeita)
- Partícula vanilla só como detalhe (fumaça, detritos); o efeito principal é o VFX próprio do cliente, disparado por pacote S2C dedicado.
- Mínimo 3 camadas: núcleo brilhante em `VfxRenderTypes.ADDITIVE` (mistura aditiva, cull desligado, sem escrita de profundidade); aura/energia com rotação procedural ou malha 3D (esfera, cilindro, feixe, cone); impacto com anel de choque, raios com jitter por tick e partículas próprias com fade. Fumaça/tinta escura em `VfxRenderTypes.SOFT`.
- Nada de interpolação linear: escala, alfa e velocidade sempre com `logic/Easing` (outExpo, inOutQuad, outBack).
- Alto impacto: tremor de câmera pela distância, FOV dinâmico e hitstop (`VfxFeel.impact`, `ClientFx.shake`, `ClientImpact`).
- Animação do jogador via PAL; GeckoLib para entidades/efeitos 3D complexos. O VFX sai no tick exato do impacto da animação.
- Renderers sem alocação por quadro (buffers e matrizes reaproveitados) e com culling por frustum com folga.
- Quebra de blocos: `setBlock(AIR, 2)` sem drop nem partícula vanilla, um `MutableBlockPos` reaproveitado, teto por tick (ex.: `HollowPurpleLogic.MAX_CARVE_PER_TICK`), nunca força carregar chunk, respeita a Escola Jujutsu e `/gamerule sorcerersBlockBreaking`.

## Áudio (SFX)
- Formato: `.ogg` Vorbis **MONO** 44100 Hz, pico a -1 dBFS, sem silêncio no início (o `AssetCatalogTest` confere mono/44100 de todos).
- Todo SFX tem no mínimo 3 camadas; impacto sempre com camada grave (sub com queda de pitch e saturação). Carga termina no auge; laço fecha sem emenda.
- Sons sintetizados: `tools/sfx_producer/` (presets em `presets_jjk.py`; `python tools/sfx_producer/export_minecraft.py [nome] [--wav pasta]`). O export grava o `.ogg`, garante a linha em `tools/gen_asset_pipeline.py` (fonte única de `AssetCatalog.SND_*` e do registro em `ModSounds`) e funde o `sounds.json` sem apagar entradas.
- Tocar sempre pelos índices `AssetCatalog.SND_*`: `Sfx.play` no servidor (pitch variado por tipo e anti-repetição via `SfxLogic`), `VfxFeel.impact` no cliente (já soma o grave), `EntityLoopSound` para laço preso a entidade. Nunca `new SoundEvent` nem string de som no tick.
## Texturas e modelos 3D (GeckoLib)
- Produção sempre por `tools/asset_producer/` (Python, Pillow + numpy): `geckolib_builder.py` (ossos, pivôs, cubos, UV automático, templates de GeoItem e de armadura, `.animation.json` base), `pixel_art_core.py` (pintura NEAREST, hue-shift, auto-outline, metal, bandagens, tecido de uniforme, botões em espiral, glowmask, prévia) e presets em `presets_jjk.py`. Rodar `python tools/asset_producer/export_minecraft.py [nome] [--check]`; ele valida antes de gravar e salva a prévia ampliada em `tools/asset_producer/previews/<id>_preview.png` (confira antes de levar ao jogo). Todo id novo entra em `logic/GeoAssets.java` (o `GeoAssetsTest` confere todos).
- Caminhos: `geo/<tipo>/<id>.geo.json`, `animations/<tipo>/<id>.animation.json`, `textures/<tipo>/<id>.png` + `<id>_glowmask.png` na mesma pasta, com `<tipo>` = `item` | `armor`; ícone 2D de armadura em `textures/item/<id>.png`.
- **Textura (pixel art fiel ao anime):** 32×32, ou 64×64 de UV para modelo GeckoLib complexo/armadura, com densidade de texel constante (2 texels por unidade). PROIBIDO cor chapada: paleta do anime em rampas com **hue-shifting** (sombra puxa para azul/roxo, luz para amarelo/ciano), gradiente metálico em lâminas e contorno externo escuro de 1 texel, nunca preto puro `#000000`. Nenhuma face com furo.
- **Modelo:** armas icônicas e itens especiais são `GeoItem` com `.geo.json` formato `1.12.0` e `display` calibrado para mão/GUI/chão (pegada em y = 8, centro do bloco). Uniformes e acessórios são armadura GeckoLib (`ArmorItem` + `GeoItem` + `GeoArmorRenderer`; o GeckoLib 4 não tem classe `GeoArmorItem`) com os ossos padrão `armorHead`, `armorBody`, `armorRightArm`, `armorLeftArm`, `armorRightLeg`, `armorLeftLeg`, `armorRightBoot`, `armorLeftBoot` (template `armor_model`); peças de cabeça por fora da camada de chapéu (≥ 4,5). Só cubos sem rotação (curvas em degraus), rotação só de osso; UV por face; até 64 cubos e textura até 128×128. Item existente migra no mesmo registro (nunca duplicar id).
- **Camada emissiva:** arma com energia amaldiçoada, olhos (Seis Olhos) e selos usam `AutoGlowingGeoLayer` no renderer e um `<id>_glowmask.png` pareado (mesmo tamanho, fundo 100% transparente, só os pixels que brilham). O GeckoLib copia a cor da base com o alfa do glowmask e apaga o pixel da base: pinte a cor da luz na própria base, use alfa 255, nunca marque pixel transparente; glowmask vazio quebra o carregamento.
- Animação: `animation.<id>.idle` em laço (balanço sutil ou energia pulsando), só osso, sempre com easing.
- Java: o item comum pede o renderer por `GeoItemHooks` (o cliente registra em `client/geo/GeoItemRenderers`); renderer criado uma vez, `FixedGeoModel` com `ResourceLocation` resolvidos no construtor.

<!-- SHARED:END -->

## Regras de trabalho (economia de tokens)
- NÃO explore o projeto inteiro. Use o mapa acima e abra só os arquivos necessários.
- NÃO leia arquivos em `build/`, `run/`, `.gradle/`, `out/`, `bin/`, `logs/`, nem binários (`.png`, `.ogg`, `.jar`).
- Localizar código: subagente `explorador`. Compilar/testar: `verificador-build` (nunca leia o log do Gradle inteiro).
- JSON repetitivo (models, lang, recipes, tags) → `gerador-json`.
- Decisões arquiteturais difíceis ou bugs que falharam 2 vezes → `arquiteto`.
- Edite com mudanças pequenas; preserve CRLF nos arquivos que já são CRLF.
- Respostas curtas: mostre o que mudou.
- Gradle no Windows PowerShell: `.\gradlew.bat test --tests "..." -q --console=plain` (durante dev); `.\gradlew.bat build -q --console=plain 2>&1 | Select-Object -Last 60` e `.\gradlew.bat runGametest -q --console=plain 2>&1 | Select-Object -Last 60` (integração).

# Compact instructions
Ao compactar, preserve: decisões de design, arquivos alterados e erros pendentes. Descarte logs e saídas de ferramentas.
