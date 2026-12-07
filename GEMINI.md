# Sorcerers and Curses: contexto essencial
<!-- Mantenha este arquivo CURTO (< 80 linhas). Ele é carregado automaticamente em toda conversa. -->

Mod RPG inspirado em Jujutsu Kaisen (sem transformações), com progressão no estilo Dragon Mine Z: questline, modo história, técnicas, raças/clãs, classes. Responder sempre em português.

<!-- SHARED:START -->
## Stack
- Minecraft 1.21.1 | Fabric (Loom), mapeamentos Mojang | Java 21
- Mod ID: `sorcerers` | Pacote raiz: `com.sorcerersandcurses`
- Fontes separadas: `src/main` (servidor + comum) e `src/client` (só cliente)

## Mapa do código
- `logic/` — lógica PURA, sem Minecraft, com JUnit (Origins, Techniques, TechniqueTree, CrowdControlLogic, EnergyLogic, Progression, SorcererData, TechniqueDamage, ClassTree, SkillTree, BindingVows, ApexLogic, DomainLogic, Quests, MentorQuests, MissionBoard, ArsenalShop, SiteLayout)
- `technique/` — técnicas, Pulso, marcas, zonas, entidades, Domínios e Ápice (InnateTechniques, PlayerTechniques, SkillActiveTechniques, ApexTechniques, ActiveDomains, CursedSpiritEntity)
- `quest/` — eventos/mundo/NPCs/Sparring/Cortina das missões principais e secundárias (QuestEvents, QuestWorld, QuestNpcEntity, SparringEntity, SparringEvents, CurtainEvents, QuestBossBars)
- `world/` — Escola Jujutsu, bioma Cidade Moderna (`sorcerers:cursed_city`), Santuários Selados e `WorldSitesData`
- `player/` — attachment do jogador, eventos, regras de raça/clã/classe, graus de mobs, invocações (OriginRules, MobGradeEvents, Summons, ServerEvents)
- `item/` — 10 ferramentas amaldiçoadas (CursedTools), Uniforme Jujutsu, ArsenalEvents e itens de admin
- `net/` — payloads (Action C2S; Sheet/Energy/Fx/Domain/SkillTree/Banner/Curtain S2C); PROTOCOL_VERSION em ModNetworking
- `command/` — comandos `/sc` de teste
- `mixin/` — mixins de servidor; `client/mixin/` — de cliente
- `client/` — HUD, telas (ficha, criação, técnicas, missões/secundárias, árvores, diálogo RPG, Arsenal), renderers (DomainRenderer, QuestNpcRenderer, CursedSpiritRenderer, SparringRenderer, MobHealthOverlay)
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
