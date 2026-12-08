# Patch Notes

Histórico por fase. Números detalhados em [BALANCEAMENTO.md](BALANCEAMENTO.md); próximos passos em [ROADMAP.md](ROADMAP.md).

## Fase 0: base

- Projeto Fabric 1.21.1 com fontes separadas (`src/main` servidor + comum, `src/client` só cliente).
- Attachment `SorcererData`: nível, XP, pontos, TP, 6 atributos, raça, clã, classe, grau, flags de história (bits de um `long`), energia e Ímpeto. Persistente e copiado na morte.
- Payloads `ActionPayload` (C2S), `SheetPayload` e `EnergyPayload` (S2C) com versão de protocolo.
- Comandos de debug `/sc` (operador).

## Fase 1: energia e atributos

- Energia amaldiçoada em ponto fixo, regeneração dentro/fora de combate, Concentração (G), Reforço corporal (R).
- Ímpeto 0–100 e Sobrecarga (gastar mais de 80% da reserva em 10 s).
- Atributos com retorno decrescente aplicados como modificadores vanilla; curva de XP, 3 pontos por nível, +2 por promoção, compra com TP.
- Ficha do Feiticeiro (K) e HUD básico (barra de EA, anel de Ímpeto, nível e grau).
- Onde: `logic/EnergyLogic`, `logic/Progression`, `logic/AttrFormulas`, `player/PlayerSorcerer`, `client/SorcererHud`.

## Fase 2: fundamentos e combate

- Slots de técnica (Z X C V), Pulso, Esquiva Amaldiçoada, Impacto Ressonante, Punho Divergente e Maestria I–V.
- Ajustes dos testes: bloqueio (botão direito), aparada, estamina e guarda quebrada, ataque forte (botão do meio), combos, lock-on (Tab), investida, números de dano, aura do reforço.
- Onde: `logic/Techniques`, `logic/Stamina`, `logic/Combos`, `technique/PlayerTechniques`, `technique/HeavyAttacks`, `client/SorcererKeys`, `client/LockOn`.

## Fase 3: origens, classes e técnicas inatas

- Criação do personagem (raça + clã, permanente), 4 raças, 4 clãs, técnica inata descoberta pela maestria.
- 6 classes (nível 10) com 2 especializações (nível 40) e árvore de classe de 8 nós.
- Invocador (doma maldições), 5 ferramentas amaldiçoadas, itens de admin (Pergaminho das Técnicas, Selo do Renascimento).
- Onde: `logic/Origins`, `logic/ClassTree`, `technique/InnateTechniques`, `player/OriginRules`, `player/Summons`, `item/`, `client/OriginScreen`, `client/PathScreen`.

## Feedback v3: maldições, famílias novas e passivos

- Maldições sem fome, imunes a veneno e wither, reforço grátis a 60% da força.
- 7 famílias novas (13 no total), passivo fixo por família, Forma Mutável (Braço-Lâmina) e Troca.
- Barra de XP ao lado da hotbar.

## Feedback v4: tipos de maldição, XP por abate e Boneco de Treino

- 3 tipos de maldição (Desastre Natural, Doença, Sem tipo) e 2 famílias de doença (15 no total).
- XP de personagem por abate de mob hostil, com a fumaça do exorcismo; barra de XP animada.
- Boneco de Treino; morte não reseta o personagem; escolha de origem permanente.
- Maldição Desperta nasce com a energia liberada e ainda não faz a história (`Origins.canDoStory`).

## Fase 4: missões do modo história (Capítulo 1)

**O que entrou**
- **Sistema de missões:** registro estático com até 3 objetivos em sequência (matar, conversar com NPC, usar item, usar técnica, bloquear, golpe reforçado, chegar a uma área, atingir nível, atingir grau), pré-requisito e recompensas (XP, flag de história, grau, técnica, item inicial).
- Progresso salvo no attachment (missão ativa, contador por objetivo, concluídas em bits de um `long`, área marcada). `FORMAT_VERSION` 7.
- Avanço por eventos (abate, conversa, uso de item, técnica, bloqueio, golpe reforçado); área, nível e grau checados a cada 20 ticks dentro do passo de 5 ticks do jogador, sem alocar.
- `QuestPayload` (S2C, sem String) enviado só quando algo muda. `PROTOCOL_VERSION` 11.
- Só começa/avança com `Origins.canDoStory(d)` e o personagem criado; a Maldição Desperta fica de fora.
- **Capítulo 1 "O Despertar"** (textos originais):
  1. *O Despertar*: consumir o **Dedo Amaldiçoado** (item novo) libera a energia (`ce_unlocked`).
  2. *Fundamentos com a Mentora*: falar com a Mentora Kaede, bloquear 5 golpes e acertar 10 com o reforço. Ensina o Punho Divergente.
  3. *A Avaliação do Diretor*: falar com o Diretor Hasegawa e usar 5 técnicas.
  4. *Missão em Dupla*: ir ao prédio marcado e exorcizar 5 Maldições Menores.
  5. *O Centro de Detenção*: ir à área marcada e derrotar o Carcereiro Pútrido (maldição de alto grau).
  6. *Promoção*: chegar ao nível 5 e falar com o diretor: Grau 4 → Grau 3 e flag `chapter_1_completed`.
- **NPCs simples** (mentora, diretor): parados, olham para o jogador, invulneráveis; aparecem perto do jogador quando o objetivo pede.
- **Interface:** Diário de Missões (tecla **N**) e objetivo atual no canto superior direito do HUD, com textos em cache.
- **Comandos:** `/sc quest start <id>`, `/sc quest skip`, `/sc quest reset`, `/sc quest npc <mentor|principal>`.
- **Testes:** `QuestsTest` (JUnit) e `QuestGameTests` (gametest do fluxo).

**Arquivos**
- Lógica pura: `logic/Quests.java`; dados em `logic/SorcererData.java`; NBT em `player/SorcererDataNbt.java`.
- Mundo: `quest/QuestEvents.java` (ponte de eventos), `quest/QuestWorld.java` (NPCs, área, maldições), `quest/QuestNpcEntity.java`.
- Item: `item/CursedFingerItem.java` (registro em `item/SorcererItems.java`); entidade em `technique/SorcererEntities.java`.
- Rede: `net/QuestPayload.java`, `net/ModNetworking.java`; envio em `player/PlayerSorcerer.flush`.
- Ganchos: `player/KillRewards` (abate), `technique/PlayerTechniques` (técnica, bloqueio), `player/ServerEvents` (golpe reforçado).
- Cliente: `client/ClientQuestState.java`, `client/QuestHud.java`, `client/QuestJournalScreen.java`, `client/QuestNpcRenderer.java`, tecla em `client/SorcererKeys.java`.
- Comandos: `command/SorcererCommands.java`. Textos em `lang/pt_br.json` e `lang/en_us.json`.

**Pendências**
- Prédio e Centro de Detenção são áreas marcadas no terreno, sem estrutura construída.
- Quadro de Missões fica para a Fase 4.5.

## Fase 4 — hotfix 1

- **NPCs de missão não respondiam ao clique direito:** com a mão vazia o botão direito vira bloqueio, e o cliente engolia o clique antes de ele chegar ao NPC. Os NPCs de missão agora contam como entidade interativa, igual a aldeões (`client/SorcererKeys.interactiveEntity`). Gametest passa a usar a interação real (`Mob.interact`).
- **Diário de Missões integrado à tela do personagem:** virou a aba **Missões** (talismã violeta na lateral), ao lado de Ficha, Técnicas e Classe. A tecla `N` abre direto nela e, dentro das abas, alterna. Onde: `client/SorcererTabs` (aba `TAB_QUESTS`) e `client/QuestJournalScreen`.

## Fase 4 — hotfix 2

- **Dano das técnicas escala mais com CTL:** mágico 1 + CTL × 0,03 → **0,045**; físico CTL × 0,004 → **0,006**; Pulso 0,2 × CTL → **0,3**; Punho Divergente CTL × 0,01 → **0,015**. Onde: `logic/TechniqueDamage`.
- **Custo de EA acompanha o dano:** custo × mín(2, 1 + (escala de dano − 1) × 0,5). Antes o custo não dependia do dano. HUD e aba Técnicas mostram o custo novo. Onde: `TechniqueDamage.costScale`, `Techniques.cost(d, tech)`, `client/SorcererHud`.
- **XP por abate maior:** máx(2, vida ÷ 4), teto 40 → **máx(3, vida ÷ 2,5), teto 60**; chefes teto 200 → **300**. Zumbi 5 → 8 XP. Onde: `logic/Progression.killXp`.
- **Rastro da barra de vida:** branco (`0xFFF2E6C9`) → **vermelho escuro** (`0xFF8B0000`), constante única `HP_TRAIL` em `client/SorcererHud`.
- **3 missões novas no Capítulo 1** (entre o Centro de Detenção e a Promoção): *Rumores no Mercado Velho* (investigar e exorcizar 6 restos da maldição), *Vigília no Instituto* (defender: abater 12 hostis), *Técnica Refinada* (15 técnicas e 20 golpes reforçados). Ids `ch1_q07..q09` acrescentados no fim (saves antigos seguem válidos); `Quests.STORY_ORDER` define a ordem no diário. Promoção agora pede **nível 6** (era 5). Onde: `logic/Quests`, `client/QuestJournalScreen`, lang.

## Fase 4.5: Quadro de Missões (Mission Board)

- **Sub-aba "Mission Board"** dentro da aba Missões (`N`), com 3 missões diárias renovadas ao amanhecer (`dayTime / 24000`, adiada se houver missão ativa), liberada para todas as origens criadas (inclusive Maldição Desperta).
- **4 tipos de missão** (Exorcismo, Caçada com elite e modificadores Veloz/Blindada/Vampírica/Explosiva, Purificação de restos e Treino exclusivo de Grau 4), escalando com o grau do jogador e garantindo ao menos 1 oferta no grau atual.
- **Recompensas:** XP, TP (×0,6 em missões abaixo do grau), bônus diário de TP ao concluir 3/3 e itens data-driven em `data/sorcerers/loot_table/board/grade_0..5.json`.
- **Regras:** 1 ativa por vez em slot separado da história, desistir gasta o cartão até o próximo dia, 1ª troca grátis e as seguintes custam TP.
- **Rede e NBT:** `FORMAT_VERSION` 8, `PROTOCOL_VERSION` 12, `BoardPayload` S2C (sem String) e ações `BOARD_ACCEPT`/`ABANDON`/`REROLL`. HUD superior direito exibe a missão ativa do quadro junto à história.
- **Comandos:** `/sc board reroll [slot]`, `/sc board day`, `/sc board grade <0-5>`, `/sc board complete`.
- **Testes:** `MissionBoardTest` (JUnit) e `BoardGameTests` (gametest). Onde: `logic/MissionBoard`, `quest/BoardEvents`, `quest/BoardLoot`, `net/BoardPayload`, `client/ClientBoardState`, `client/MissionBoardScreen`.

## Fase 4.5 — Feedback v1 (Timer, Diamantes, Capítulos, Karma e Fama)

- **Timer no Mission Board:** contagem regressiva (`MM:SS`) até o amanhecer atualizada 1×/s sem alocar por quadro.
- **Reinício com diamantes:** botão no rodapé do Mission Board gasta **2 diamantes** para sortear 3 novas missões diárias imediatamente (`ActionPayload.BOARD_RESET_DIAMOND`).
- **Diário separado por capítulos + fix de título:** título da tela encurtado (sem sobrepor as sub-abas), seletor de capítulos na entrada do Diário (Capítulo 1 clicável + espaço do Capítulo 2) com botão `← Capítulos` dentro do capítulo.
- **Sistema de Karma (0–100):** 5 faixas para feiticeiros (**Maligno**, **Delinquente**, **Neutro**, **Íntegro**, **Herói**) com benefícios leves, ganho por hostis/chefes/história e perda por aldeões/Iron Golems/aliados; barra gradiente vermelho→verde com marcador cinza e tooltip na Ficha do Feiticeiro.
- **Sistema de Reconhecimento (Fama):** ganho ao concluir missões do Mission Board (+ bônus 3/3), com 6 ranques exibidos na Ficha.
- **NBT / Rede / Comandos:** `FORMAT_VERSION` 9, `PROTOCOL_VERSION` 13 (`SheetPayload` leva `karma` e `fame`), comandos `/sc karma set|add` e `/sc fame set|add`. Onde: `logic/Karma`, `logic/Fame`, `client/SorcererSheetScreen`, `client/QuestJournalScreen`, `client/MissionBoardScreen`.

## Fase 4.5 — Feedback v2 (Grau em Hostis, Custo de Controle e Distância no HUD)

- **Grau em criaturas hostis:** todo mob hostil nasce com grau (50% Grau 4, 32% Grau 3, 13% Grau 2, 5% Grau 1; Especial reservado para boss battles) salvo no attachment persistente `MOB_GRADE`, recebendo mais vida/dano/armadura e concedendo mais XP de personagem ao ser abatido. O grau aparece abaixo da barra de vida ao dar **Lock-on** (`MobGradePayload`, `PROTOCOL_VERSION` 14).
- **Custo de técnicas com Controle aumentado e desconto de CTL removido:** removido o desconto antigo de até 45% do Controle (agora a redução de custo vem apenas da árvore de classe e da maestria III). Nova escala de custo: `COST_PER_SCALE` 0,5 → **0,85**, `COST_SCALE_CAP` 2,0 → **3,5**, mais acréscimo direto de `+2% × CTL efetivo` (exceto Reforço e Esquiva). Atualizados `EnergyLogic`, `TechniqueDamage`, `SorcererSheetScreen`, `EnergyLogicTest` e descrições de CTL em `pt_br`/`en_us`.
- **Distância até o objetivo no HUD:** mostra `Distância: N blocos` abaixo da missão ativa (história e Mission Board) sempre que houver área marcada, com cache por distância inteira.
- **Onde:** `logic/MobGrades`, `logic/EnergyLogic`, `logic/TechniqueDamage`, `player/MobGradeEvents`, `net/MobGradePayload`, `client/SorcererHud`, `client/QuestHud`, `client/SorcererSheetScreen`.

## Fase 4.5 (parte 2) — Instituto dos Feiticeiros e Bioma Cidade Moderna (`sorcerers:cursed_city`)

- **Instituto dos Feiticeiros (`88×88`):** construído automaticamente em uma planície ao iniciar um mundo novo, definindo o spawn do Overworld no pátio central (`StoryFlags.INITIAL_SPAWN_DONE` protege saves antigos). Inclui muros brancos/telhas escuras, Portão Torii, Salão Principal do Diretor, Pagode de 3 andares, Grande Pavilhão Elevado de Madeira, Dojo + pátio de treino com Boneco de Treino, lago ornamental com ponte arqueada e pista de treino.
- **NPCs de história fixos:** Mentora Kaede (pátio de treino) e Diretor Hasegawa (Salão Principal) ficam em posições fixas salvas por UUID em `WorldSitesData`; `QuestWorld.ensureNpc` não duplica mais NPCs perto do jogador quando o Instituto existe.
- **Bioma Cidade Moderna (`sorcerers:cursed_city`, `104×104` ≈ 7×7 chunks):** bioma real registrado em `data/sorcerers/worldgen/biome/cursed_city.json`, injetado só no Overworld via `MultiNoiseBiomeSourceMixin` + `SiteBiomePainter` (compatível com `level.getBiome(pos).is(SorcererBiomes.CURSED_CITY)` e F3). Construído em lotes (1 chunk/tick em `SiteBuildQueue` ao se aproximar a ≤160 blocos) sem travar o servidor: avenidas asfaltadas em cruz com faixas de pedestre, 4 semáforos, postes, árvores em canteiros, Edifício Clássico do Relógio (NE) e arranha-céus modernos.
- **Comandos:** `/sc tp institute`, `/sc tp city` e `/sc site info`.
- **Testes:** `SiteLayoutTest` (JUnit) e `WorldSitesGameTests` (gametest). Onde: `logic/SiteLayout`, `world/*`, `mixin/MultiNoiseBiomeSourceMixin`.

## Fase 4.5 — Polimento Final

- **Zona segura do Instituto:** bloqueia spawn natural de mobs hostis dentro dos muros (`88×88`) e protege os blocos contra explosões (`InstituteExplosionMixin`).
- **Talismã de Retorno (`sorcerers:return_talisman`):** ganho ao concluir *O Despertar* (e na aba criativa); segurar 3 s fora de combate teletransporta ao pátio do Instituto (recarga 60 s).
- **Mural físico do Mission Board (`sorcerers:mission_board`):** quiosque no pátio do Instituto (clique direito abre o Mission Board; disponível também no criativo).
- **Avisos de região:** título estilo RPG ao entrar no Instituto dos Feiticeiros ou na Metrópole Amaldiçoada.
- **Navegação e Capítulo 1 integrado:** HUD mostra `Distância: N blocos (N/NE/L/...)` também para objetivos `TALK` (apontando ao NPC fixo no Instituto); *Missão em Dupla* e *Rumores no Mercado Velho* marcam áreas reais dentro da Metrópole Amaldiçoada.
- **Cidade enriquecida:** carros estacionados, máquinas de venda japonesas, bancos, entrada de metrô coberta e janelas acesas à noite nos prédios.
- **Aura de mobs raros, feedback de Karma e bônus de Fama:** partículas sutis em criaturas Grau 2 (verde), Grau 1 (dourada) e Especial (vermelha) no cliente (`ClientFx.tickRareMobAuras`); aviso `+N/−N Karma` na barra de ação (`KillRewards.applyKarma`); Fama em *Conhecido* (200) dá 2 trocas grátis/dia no Board e em *Renomado* (1500) dá +10% TP nos contratos (`Fame`, `MissionBoard`, `SorcererSheetScreen`).
- **Testes e cobertura:** 53 gametests passando (`BoardGameTests`, `WorldSitesGameTests` e suíte anterior com zumbis de teste fixados em Grau 4 para manter determinismo) + JUnit (`MissionBoardTest`, `KarmaFameTest`, `MobGradesTest`, `SiteLayoutTest`, `EnergyLogicTest`, `TechniqueDamageTest`).
- **Onde:** `item/ReturnTalismanItem`, `world/MissionBoardBlock`, `world/SorcererBlocks`, `mixin/InstituteExplosionMixin`, `world/WorldSites`, `world/CityBuilder`, `quest/QuestEvents`, `quest/QuestWorld`, `client/ClientFx`, `client/QuestHud`, `logic/Fame`, `logic/SiteLayout`.

## Fase 4.5 — Hotfix de Spawn + Polimento Pré-Fase 5

- **Correção de spawn nos prédios da Cidade:** criaturas de missão e do Mission Board não sobem mais para o telhado dos prédios. `QuestWorld.findNearbySpawnY` procura chão caminhável perto da altura da âncora (com recuo para o centro do saguão se o anel bater em parede), âncoras urbanas do Capítulo 1 (`CH1_BUILDING` e `CH1_RUMORS`) centralizadas nos saguões térreos dos prédios SW (`-21, +21`) e SE (`+21, +21`) com luminárias embutidas no teto do térreo, e `markBoardArea` evita telhados dentro da Metrópole Amaldiçoada.
- **Economia no Survival (receitas e Ferramentas Amaldiçoadas no Board):** 6 receitas de crafting em `data/sorcerers/recipe/` (`training_dummy_spawn_egg`, `return_talisman`, `mission_board`, `destiny_die`, `cursed_katana` e `cursed_chain`), mais pool opcional de **Ferramentas Amaldiçoadas** nas loot tables `grade_1..grade_5` do Mission Board (15% no Grau 3 até 55% no Especial, incluindo Leque de Guerra, Cajado, Lança Invertida e Dado do Destino nos graus mais altos).
- **Skins originais dos NPCs + Boss Bars:** texturas 64×64 próprias para a Mentora Kaede (`npc_mentor.png`) e o Diretor Hasegawa (`npc_principal.png`) em `QuestNpcRenderer` (geradas via `tools/gen_npc_skins.py`), e **Boss Bars** nativas (`QuestBossBars`: roxa para o Chefe do Centro de Detenção e vermelha para elites de Caçada do Mission Board, com atualização por evento de dano e custo zero sem chefes vivos).
- **Avisos de progressão e tooltips:** notificações automáticas ao atingir nível 10 (Classe liberada), nível 40 (Especialização liberada) e ao ganhar pontos da Árvore de Classe (`ProgressionAlerts`), mais tooltips descritivos no Talismã de Retorno, Mural do Mission Board e Ovo do Boneco de Treino.
- **Anti-farm de Mob Spawner:** `MobSpawnerTagMixin` marca criaturas nascidas de `MobSpawnType.SPAWNER` (`sorcerers_from_spawner`); abates concedem **25% do XP** normal (mínimo 1) e **0 de Karma**.
- **Árvore de Conquistas (Advancements):** 10 conquistas na aba *Feiticeiros e Maldições* (`data/sorcerers/advancement/`: `root`, `awakened`, `cursed_city`, `chapter1_done`, `choose_class`, `choose_spec`, `board_first`, `board_daily_clear`, `high_grade_slayer`, `karma_extreme`), disparadas por evento (`SorcererAdvancements`).
- **Testes:** `BUILD OK` e **55/55 gametests** passando (novos testes de spawn no térreo sob telhado, Boss Bar e tag de spawner em `WorldSitesGameTests`, além de `ProgressionTest` e `SiteLayoutTest`). Onde: `quest/QuestWorld`, `quest/QuestBossBars`, `world/CityBuilder`, `logic/SiteLayout`, `logic/Progression`, `mixin/MobSpawnerTagMixin`, `player/KillRewards`, `player/ProgressionAlerts`, `player/SorcererAdvancements`, `client/QuestNpcRenderer`.

## Fase 4.5 — Polimento de UX e Diálogo de NPCs

- **Interface de diálogo com NPCs (`NpcDialogScreen`, `PROTOCOL_VERSION` 15):** clicar com o botão direito nos NPCs de história abre uma tela de diálogo RPG em vez de jogar as falas no chat (sem o blur do 1.21.1 sobre o painel). À esquerda exibe o **modelo 3D ao vivo do NPC** reto, sem nameplate dentro do quadro e levemente voltado para o texto, com seu **nome e cargo logo abaixo**; à direita traz a caixa de fala com cabeçalho da missão, efeito de digitação suave (clique/`Espaço`/`Enter` completa ou fecha) e botão **Continuar**. Payload S2C `NpcDialogPayload` sem `String`.
- **Mural físico do Mission Board clicável com mão vazia/arma:** `MissionBoardBlock` (e `TrainingDummyEntity`) adicionados às listas interativas de `SorcererKeys` para que o bloqueio no botão direito não engula a interação; `MissionBoardBlock.useItemOn` também abre o quadro ao clicar segurando itens (sem agachar).
- **Marcador `!` dourado nos NPCs e feixe nas âncoras:** `QuestNpcRenderer` desenha um `!` dourado flutuante acima da cabeça do NPC quando a missão atual pede conversa com ele; `ClientFx.tickAnchorBeacons` gera um feixe vertical sutil de partículas (dourado na história, ciano no Mission Board) nas áreas marcadas até 64 blocos.
- **Seta relativa no HUD de missões:** `QuestHud` agora exibe seta relativa ao olhar do jogador junto à distância e direção cardeal (ex.: `↑ 38 blocos (NE)`), com cache sem alocação por quadro (`SiteLayout.relativeArrowIndex`).
- **Modificadores visíveis nas Boss Bars:** elites de Caçada do Mission Board agora exibem seus modificadores no nome e na Boss Bar (ex.: `Maldição Marcada [Veloz · Explosiva]`).
- **Recompensa real por abates Grau 2 e Grau 1:** abater criaturas raras fora de spawner concede TP extra (`+5 TP` no Grau 2, `+15 TP` no Grau 1, `+30` Semi-Especial, `+60` Especial) e chance de drop de recurso (ametista/ouro no Grau 2; ouro/diamante no Grau 1+).
- **Canalização do Talismã de Retorno:** espiral crescente de partículas violetas + som progressivo de carregamento ao segurar por 3 s, e interrupção imediata com aviso caso entre em combate durante o uso.
- **Instituto como Hub de recuperação:** regeneração de vida e EA **×2** fora de combate dentro da zona segura do Instituto (`EnergyLogic.INSTITUTE_REGEN_MULT`) + 2 camas no alojamento do Dojo para marcar ponto de renascimento.
- **Onde:** `net/NpcDialogPayload`, `client/NpcDialogScreen`, `client/QuestNpcRenderer`, `client/ClientFx`, `client/QuestHud`, `logic/SiteLayout`, `logic/MobGrades`, `logic/EnergyLogic`, `player/KillRewards`, `player/PlayerSorcerer`, `item/ReturnTalismanItem`, `world/InstituteBuilder`, `quest/QuestWorld`.

## Fase 10 + 6 (Parte 1) — Expansão Completa das Árvores de Habilidades (5 Árvores, 80 Nós, 7 Ativas e Leitura Vital)

- **5 grandes árvores com 16 nós cada (80 nós no total, 15 galhos de build):**
  - **Controle e Leitura (nova 5ª árvore):** galhos *Leitura* (**Leitura Vital**, **Pulso Sensorial** ativa), *Corpo* (velocidade, alcance corpo a corpo, velocidade de ataque, vida máxima) e *Fluxo* (reserva de EA, redução de custo de técnicas, regen fora de combate, eficiência de estamina).
  - **Foco:** galhos *Ressonância*, *Precisão* (**Passo Fantasma** e **Rajada de Golpes** ativas) e *Mente Serena* (**Postura de Contra-Golpe** ativa).
  - **Auras:** galhos *Vanguarda* (**Punho Divergente** movido para a árvore, **Impacto Sísmico** e **Avanço Rompedor** ativas), *Bastião* (**Punho Vampírico** ativa cross-tree) e *Presença* (Aura Passiva de Grupo).
  - **Energia Reversa** (*Vitalidade, Purificação, Energia Positiva*) e **Domínio & Barreiras** (*Domínio Simples, Supremacia, Sustentação*) mantidas e expandidas com galhos secundários e requisitos de maestria/Professor NPC.
- **Leitura Vital (`NODE_VITAL_SIGHT`) controlando informações de inimigos:** a barra de vida e o grau do inimigo no **Lock-on** (`SorcererHud`) agora só aparecem após aprender **Leitura Vital** em *Controle e Leitura*; além disso, ao comprar a habilidade, o mod passa a renderizar naturalmente a **barra de vida 3D e o grau colorido acima da cabeça** das criaturas hostis próximas (≤20 blocos, `MobHealthOverlay`, custo zero antes de desbloquear).
- **7 novas habilidades ativas equipáveis nos slots (`Z X C V`) + Punho Divergente na árvore:**
  - *Impacto Sísmico* (`aura_slam`), *Avanço Rompedor* (`crimson_rush`), *Punho Vampírico* (`siphon_strike`), *Passo Fantasma* (`phantom_step`), *Rajada de Golpes* (`keen_barrage`), *Postura de Contra-Golpe* (`focused_counter`) e *Pulso Sensorial* (`sense_wave`), além de `SIMPLE_DOMAIN`, `REVERSE_TECHNIQUE` e `DOMAIN_EXPANSION` (`Techniques.COUNT = 89`, 7 novos ícones 16×16).
  - **Lutadores puros / Corpo Restringido:** as habilidades físicas e sensoriais usam **Estamina** no lugar de EA para Corpo Restringido.
  - **Punho Divergente** deixou de ser recompensa automática da missão *Fundamentos com a Mentora* (`Quests.CH1_MENTOR`) e passou a ser aprendido na árvore **Auras**.
- **11 pré-requisitos cruzados entre árvores (cross-tree):** nós avançados de uma árvore podem exigir nós específicos de outra (ex.: *Punho Vampírico* em **Auras** exige *Despertar Positivo* em **Energia Reversa**; *Postura de Contra-Golpe* em **Foco** exige *Tempo de Aparada* em **Auras**; *Pulso Sensorial* exige *Foco*/*Controle*).
- **Interfaces redesenhadas com rolagem e navegação livre:**
  - **Aba Técnicas (`PathScreen`):** lista lateral com **scroll** (`mouseScrolled` + barra de rolagem), 3 categorias (*Fundamentos*, *Combate & Árvores* e *Técnica Inata*) e exibição de custo em **Estamina (amarelo)** para lutadores de Corpo Restringido (também nos slots `Z X C V` do HUD).
  - **Aba Árvores (`SkillTreeScreen`):** estilo constelação com 5 abas no topo (mostrando pontos gastos por árvore), canvas escuro com **arrastar (pan)**, **scroll**, **zoom (`+`/`−`/Ctrl+roda)**, títulos dos 3 galhos, rótulo flutuante no hover, pulso dourado ao aprender, botão **pulo direto cross-tree** (`→ Ir: <Árvore>`), auto-equipar ativas no primeiro slot vazio, quebra de linha no painel lateral com custo/recarga reais das ativas e **Resetar Árvores no Survival (250 TP)** com confirmação dupla (`ActionPayload.RESPEC_SKILL_TREE`).
- **Leitura Vital polida e FX dedicados:** barra 3D acima de hostis (`MobHealthOverlay`) respeita **linha de visão**, aplica **fade suave entre 14 e 20 blocos**, muda de cor conforme a vida (verde/amarela/vermelha) e exibe **HP numérico** com cache zero-alocação; Lock-on antes de comprar exibe dica `??? · Leitura Vital`. Efeitos/sons dedicados em `InnateFx` para *Impacto Sísmico*, marca contínua do *Punho Vampírico*, anel da *Postura de Contra-Golpe* e onda do *Pulso Sensorial*.
- **Persistência, Rede e Comandos:** `FORMAT_VERSION` 11 (`bonusSkillPts`, `skillRanks[80]`), `PROTOCOL_VERSION` 18 (`SkillTreePayload` S2C sem `String`, `ActionPayload.SPEND_SKILL_NODE` e `RESPEC_SKILL_TREE` C2S) e `/sc tree info|points|reset|unlock_mentors`.
- **Testes:** `BUILD OK` (JUnit incluindo `SkillTreeTest`, `QuestsTest`, `InnateTechniquesTest` e `LangTest` 1:1 `pt_br`/`en_us`) e **57/57 gametests** passando (incluindo persistência NBT da árvore e execução das habilidades ativas físicas/sensoriais/vampíricas). Onde: `logic/SkillTree`, `logic/Techniques`, `logic/TechniqueDamage`, `logic/Quests`, `logic/EnergyLogic`, `logic/Stamina`, `technique/SkillActiveTechniques`, `technique/PlayerTechniques`, `player/PlayerSorcerer`, `player/ServerEvents`, `player/KillRewards`, `client/SkillTreeScreen`, `client/PathScreen`, `client/SorcererHud`, `client/MobHealthOverlay`, `client/TechMarkers`.

## Fase 6.5 (Bloco A) — Barreira Simples, Técnica Reversa (`F`) e Votos Vinculantes

- **Barreira Simples (nos slots `Z X C V`):** cria um anel defensivo ciano (raio `3,5–4,25`, duração `6 s` + maestria + `SIMPLE_DOMAIN_DURATION`) que reduz dano de técnicas/magia em `20%–55%` (preparada para anular acertos garantidos de Domínios no Bloco B). Desfaz ao sair do anel, exceto com o nó *Barreira Móvel*, que acompanha o jogador.
- **Técnica Reversa na tecla dedicada `F` (`SorcererKeys.REVERSE`, sem conflitar com troca de mão quando aprendida):**
  - **Segurar `F`:** canaliza Energia Positiva convertendo EA em vida (`2 EA → 1 HP`, reduzida por `RCT_COST` e Maestria III), curando `3 HP/s` base + `RCT_HEAL_RATE` + `RCT_LOW_HP_BONUS` (<40% vida), purificando Veneno/Wither/Lentidão/Fraqueza (`RCT_CLEANSE`) e projetando cura/purificação em aliados próximos (`RCT_ALLY_RANGE`).
  - **Fluxo Constante (`NODE_RCT_CONSTANT_FLOW`):** novo nó na árvore *Energia Reversa* que transforma a tecla `F` em **liga/desliga por toque único** (permanece ativa sem gastar EA com vida cheia e cura/purifica automaticamente ao sofrer dano/debuff, além de `−8%` custo de EA).
  - **Corpo Imortal (`RCT_AUTO_HEAL`):** dispara cura automática de emergência (+25% HP máx.) ao cair abaixo de 25% de vida (recarga 45 s).
  - **Restauração Plena (`RCT_OVERLOAD_CUT`):** corta a duração de Sobrecarga em 35% (`EnergyLogic.triggerOverload`).
  - **Pulso Positivo (`Shift + F`):** onda expansiva anti-maldição (raio `3,5–9,5`) com dano bônus contra mortos-vivos/maldições e atordoamento no ápice *Aniquilação Positiva* (`RCT_CURSE_STUN`).
  - **HUD dedicado:** talismã próprio da tecla `F` à esquerda de `R` (aparece somente após aprender *Despertar Positivo*), pulsando verde-dourado durante a canalização com barra de Maestria I–V.
- **Hotfix de alocação das ativas das árvores:** corrigido `ClientSorcererState.knows()` para delegar a `Techniques.knows(mirror(), tech)` (resolvendo técnicas das árvores exibidas como "Não aprendida" na aba *Técnicas* e liberando alocação em `Z X C V`), e liberado `PlayerTechniques.useSlot` para Corpo Restringido usar todas as habilidades físicas/sensoriais das árvores.
- **Votos Vinculantes (Grau 2+, máx. 2 ativos):**
  - **Revelar a Técnica:** anuncia a técnica inata em área (≤24 blocos) ao iniciar combate em troca de `+15%` de dano inato.
  - **Juramento de Distância:** `+20%` de dano acima de 8 blocos e `−20%` corpo a corpo (<4 blocos).
  - **Pacto do Último Fôlego:** abaixo de 30% de vida concede `+30%` de dano e `−25%` de custo de EA.
  - Todos escalam com `VOW_POWER` da árvore *Domínio & Barreiras*; desativar qualquer voto **em combate** quebra o pacto e dispara **Sobrecarga imediata** (`FxPayload.VOW_BREAK`). Gerenciáveis no botão **Votos** dentro da aba **Árvores** (`SkillTreeScreen`) e via `/sc vow list|toggle <reveal|distance|last_breath>`.
- **Persistência, Rede e Testes:** `FORMAT_VERSION` 12 (`activeVows`), `PROTOCOL_VERSION` 19 (`SheetPayload` + `ActionPayload.RCT_START/STOP/PULSE`, `TOGGLE_VOW`), 4 novos efeitos dedicados em `InnateFx` (`SIMPLE_DOMAIN`, `RCT_HEAL`, `RCT_PULSE`, `VOW_BREAK`), testes JUnit (`BindingVowsTest`, `ApexLogicTest`) e **58/58 gametests** passando. Onde: `logic/BindingVows`, `logic/ApexLogic`, `technique/ApexTechniques`, `mixin/PlayerDamageMixin`, `client/SorcererKeys`, `client/SorcererHud`, `client/SkillTreeScreen`, `client/InnateFx`.

## Fase 6.5 (Bloco B) — Expansão de Domínio (`B`), 3 Professores NPC e Polimento do HUD

- **Polimentos do Bloco A integrados:** tags `REVERSA`, `BARREIRA` e `DOMÍNIO` no HUD (`SorcererHud.drawTags`) e na seção **CONDIÇÕES** da Ficha (`SorcererSheetScreen`), varredura radial de recarga do *Pulso Positivo* no talismã `F`, fiapos verde-dourados sutis em primeira pessoa durante a Técnica Reversa (`ClientFx`) e anel ciano 3D nítido no chão marcando o limite exato da Barreira Simples (`DomainRenderer`).
- **Expansão de Domínio na tecla dedicada `B` (`DomainLogic`, `ActiveDomains`, `DomainRenderer`):**
  - **100% visual no cliente (zero blocos alterados):** esfera/cúpula translúcida temática + anel luminoso na base na cor de cada uma das **15 famílias inatas**, escurecimento atmosférico interno, barra de duração/Choque no topo, banner dramático com o nome original do domínio e talismã dedicado da tecla `B` no HUD (só aparece após aprender *Expansão de Domínio*).
  - **15 acertos garantidos originais** (1 por família inata, pulsando a cada 20 ticks), escalando com Maestria I–V e os nós de *Domínio & Barreiras* (`DOMAIN_RADIUS` até 18–20 blocos, `DOMAIN_DURATION`, `DOMAIN_COOLDOWN`, `DOMAIN_OVERLOAD_CUT` −50% Sobrecarga pós-domínio).
  - **Choque de Domínios:** domínios sobrepostos comparam `Refinamento` (`Maestria + CTL/25 + DOMAIN_CLASH × 4 + Ímpeto/1000`); diferença ≥10% esmaga o rival com Sobrecarga imediata; diferença <10% entra em Choque anulando os acertos garantidos.
  - **Imunidade e contra-jogo:** **Corpo Restringido** é naturalmente imune ao acerto garantido de Domínios inimigos, e **Barreira Simples** ativa também anula o acerto garantido (gerando XP de Maestria). `ActiveDomains` suporta tanto jogadores quanto chefes/testes (`/sc domain test <família>` e `/sc domain clear`).
- **3 Professores NPC fixos no Instituto com Side-Quests independentes (`MentorQuests`, `WorldSitesData` v2):**
  - **Mestra Ayane Tachibana** (*Barreiras*, frente ao Pagode): pede Nível 25 + RSV 20 → bloquear/aparar 10 golpes → libera `SIMPLE_DOMAIN_LEARNED`.
  - **Curandeiro Renji Morita** (*Energia Positiva*, frente ao Pavilhão Elevado): pede Nível 35 + CTL 30 (humanos/receptáculos) → exorcizar 10 hostis Grau 3+ → libera `RCT_LEARNED`.
  - **Grão-Mestre Kuroda Genji** (*Domínios*, Pátio Norte): pede Nível 50 + RSV 20 + Maestria IV na inata → derrotar 3 hostis Grau 1+ → libera `DOMAIN_LEARNED`.
  - Skins 64×64 originais (`tools/gen_npc_skins.py`), diálogos RPG com retrato 3D (`NpcDialogScreen`), `!` dourado flutuante (`QuestNpcRenderer`) e progresso salvo em slot próprio sem interferir na história nem no Mission Board (`FORMAT_VERSION` 13, `PROTOCOL_VERSION` 20, `DomainPayload` sem `String`).
- **Testes:** `BUILD OK` (JUnit incluindo `DomainLogicTest` e `MentorQuestsTest` + `LangTest` 1:1) e **59/59 gametests** passando. Onde: `logic/DomainLogic`, `logic/MentorQuests`, `technique/ActiveDomains`, `net/DomainPayload`, `client/ClientDomainState`, `client/DomainRenderer`, `client/QuestNpcRenderer`, `client/NpcDialogScreen`, `world/WorldSites`, `world/WorldSitesData`.

## Fase 6.5 — Ajustes de Feedback (Contenção do Domínio, Fluxo Constante Avançado e UX)

- **Posição do Curandeiro Renji corrigida:** movido da base de pedra do Pavilhão Elevado (`+14, -18`) para o pátio livre em `(+16, +1, -9)` (`SiteLayout`), com reposicionamento automático em saves antigos ao entrar no Instituto (`WorldSites.ensureInstituteNpc`).
- **Interface das Árvores mais limpa (`SkillTreeScreen`):** removidos os números entre parênteses `(N)` das 5 abas superiores, encurtado o título para *Árvores* e realinhado o botão **Votos 0/2** à direita do título sem sobreposição.
- **Fluxo Constante redesenhado (late-game em *Energia Reversa*):** movido para o ápice secundário após *Reserva de Emergência* (**Nível 65, Maestria IV em Reversa, 280 TP**). Enquanto ligado: **desativa a regeneração de EA**, cura muito mais forte (`×1,75` até `×2,35` na Maestria V), gasta naturalmente mais EA por HP (`×1,70` caindo até `×1,22` na Maestria V + dreno leve de manutenção) e, durante a **exaustão pós-Domínio**, acelera a recuperação da sobrecarga (**3×**) e da recarga do Domínio (**4×**) consumindo alto custo de EA.
- **Barreira de contenção da Expansão de Domínio:** ninguém que esteja dentro da esfera (nem o dono, jogadores ou mobs) consegue sair do Domínio até ele terminar ou ser quebrado (`ActiveDomains.containEntities` a cada 2 ticks somente quando há domínios ativos).

## Fase 6.5 (Polimento) + Arco 1 Canônico, Diálogo Avançado e Aba Secundárias

- **Polimento de Domínio, Fluxo Constante e 2 novos Votos Vinculantes (total 5, máx. 2 ativos):**
  - **Impacto visual/sonoro na parede do Domínio (`FxPayload.DOMAIN_WALL`):** ao bater na borda interna de um Domínio fechado, surge uma onda de impacto com partículas e som (com throttle de 8 ticks).
  - **Tag visual do Fluxo Constante em exaustão (`STATE_RCT_BURNOUT`):** tag dourada `RECUP. DOMÍNIO` no HUD e entrada dedicada em **CONDIÇÕES** na Ficha enquanto o *Fluxo Constante* acelera a recuperação da sobrecarga/recarga pós-Domínio.
  - **Voto do Silêncio (`SILENT_VOW`, Grau 2+):** sela técnicas inatas durante o voto em troca de `+22%` de dano físico/fundamental e `−25%` de custo de estamina corpo a corpo.
  - **Pacto da Barreira Aberta (`OPEN_BARRIER`, Grau 2+ com Domínio aprendido):** remove a contenção do Domínio, mas concede `+6` blocos de raio (teto elevado para `26`) e `+20%` de dano de acerto garantido.
- **Capítulo 1 refeito fiel ao 1º Arco de Jujutsu Kaisen + 11 NPCs canônicos com skins 64×64 na Escola Jujutsu:**
  - Todas as 9 missões (`ch1_q01..q09`, IDs salvos intactos) reescritas acompanhando o arco inicial: *O Dedo de Sukuna*, *O Feiticeiro Mais Forte* (Satoru Gojo), *A Entrevista do Diretor Yaga* (Masamichi Yaga), *Teste em Roppongi* (Nobara Kugisaki), *O Útero Amaldiçoado* (Megumi Fushiguro + chefe **Portador de Dedo**), *Sombras na Cidade* (Yuji Itadori), *Preparação para o Intercâmbio* (Maki Zenin), *Treinamento Secreto de Gojo* e *Feiticeiro de Tóquio* (promoção Grau 3).
  - **11 NPCs fixos na Escola Jujutsu** com skins 64×64 geradas por `tools/gen_npc_skins.py` e posições livres validadas no pátio/dojo (`SiteLayout`): **Satoru Gojo**, **Masamichi Yaga**, **Atsuya Kusakabe** (Barreira Simples), **Shoko Ieiri** (Técnica Reversa), **Yuki Tsukumo** (Expansão de Domínio), **Megumi Fushiguro**, **Nobara Kugisaki**, **Yuji Itadori**, **Maki Zenin**, **Toge Inumaki** e **Panda**.
- **Diálogo RPG avançado + Marcador `!` Azul + Sub-aba `Secundárias` em Missões (`N`):**
  - Ao falar com qualquer NPC sem objetivo principal pendente, abre `NpcDialogScreen` interativo com botões **Aceitar / Ver Progresso / Entregar Side-Quest** (`ActionPayload.NPC_SIDE_QUEST`), **Conversar** (cicla falas de lore) e **Fechar**, além de borda azul quando há side-quest disponível ou pronta.
  - Acima da cabeça dos NPCs (`QuestNpcRenderer`): **`!` dourado** para missão principal e **`!` azul (`0xFF4CC9FF`)** para missões secundárias desbloqueadas ou prontas para entregar.
  - **7 novas side-quests pós-Capítulo 1** (total **10 side-quests** em `MentorQuests`: 3 Mestres + Gojo, Megumi, Nobara, Yuji, Maki, Toge e Panda), todas visíveis na nova 3ª sub-aba **Secundárias** (`SideQuestsScreen`) dentro de Missões (`N`), com status, barra de progresso, requisitos e recompensas (XP, TP, Fama e técnicas desbloqueadas).
- **Persistência, Rede e Testes:** `FORMAT_VERSION` 14 (`mentorStage`/`mentorProgress` expandidos para 10 slots mantendo migração limpa de saves antigos), `PROTOCOL_VERSION` 21 (`ActionPayload.NPC_SIDE_QUEST`), `LangTest` 1:1 (1.378 chaves `pt_br`/`en_us`), 140 testes JUnit e **60/60 gametests** passando. Onde: `logic/BindingVows`, `logic/MentorQuests`, `logic/Quests`, `logic/SiteLayout`, `quest/QuestEvents`, `client/NpcDialogScreen`, `client/QuestNpcRenderer`, `client/SideQuestsScreen`, `client/SorcererTabs`, `tools/gen_npc_skins.py`.

## Fase 5 — Bloco 1: Capítulo 2, Rebalanceamento Global e Arsenal Expandido

- **Capítulo 2 "Sombra na Cidade" (`ch2_q01..ch2_q12`):** 12 missões após a Promoção a Grau 3, com 3 duelos canônicos (Nanami, Maki, Megumi via `SPARRING_WIN`), 4 incursões na Metrópole Amaldiçoada, chefe **Mahito** com Expansão de Domínio inimiga e **Promoção a Grau 2** no nível 20 (`+¥ 2.000` e *Cutelo da Proporção 7:3*).
- **Kento Nanami** (12º NPC, praça central da Escola) com Sparring *7:3 Ratio* e 2 side-quests novas (26 no total).
- **Rebalanceamento global:** ganhos maiores por ponto em `AttrFormulas`, `EnergyLogic` e `Stamina`; `MobGrades` mais fortes, sorteio natural pelo grau do jogador e escala dinâmica acima do nível 10.
- **Arsenal:** +5 Ferramentas Amaldiçoadas (10 no total) e loja da Maki com 17 itens, abas de categoria e scroll.

## Fase 5 — Bloco 1.1: Pontos de Atributo por Missão e Posto Avançado na Cidade

- **Pontos de atributo livres no modo história:** toda missão principal concluída dá `XP da missão ÷ 600` pontos (mínimo 1, máximo 3). Capítulo 1 = 9 pontos; Capítulo 2 = 15 (Mahito e a Promoção a Grau 2 dão 3 e 2). A mensagem de conclusão mostra os pontos ganhos.
  - Os pontos derivam das missões concluídas (`Quests.storyPointsEarned`), sem campo novo no NBT, e o **Selo do Renascimento** os devolve junto com os do nível e os comprados com TP.
  - Total da história até o fim do Capítulo 2: 24 pontos, contra 57 por nível + 4 por promoção no mesmo trecho. Nível e TP continuam a fonte principal.
- **Posto avançado na Cidade Amaldiçoada:** **Nanami** (calçada leste), **Yuji** e **Nobara** (calçada oeste) ficam na avenida sul, ao lado do ponto de teleporte da Cidade. São cópias fixas dos NPCs da Escola: aceitam falas de missão, duelos (Nanami no `ch2_q03`), side-quests e diálogo normal, sem precisar voltar à Escola.
  - Colocados ao terminar de construir a Cidade, no `/sc tp city` e, em saves antigos, no login (uma vez, se faltarem). UUIDs salvos em `WorldSitesData` (`FORMAT_VERSION` 3), sem duplicar.
  - A seta do HUD de side-quest aponta para o posto da Cidade quando o jogador já está nela.
- **Testes:** 147 JUnit (+2) e 65/65 GameTests (+1: posto da Cidade sem duplicar).
- Onde: `logic/Quests`, `logic/Origins`, `logic/SiteLayout`, `world/WorldSites`, `world/WorldSitesData`, `world/SiteBuildQueue`, `quest/QuestEvents`, `client/QuestHud`.

## Fase 5 — Bloco 1.2: Polimentos antes do Bloco 2

- **Kiyotaka Ijichi (13º NPC, `NPC_IJICHI = 12`, sem side-quests):** gerente auxiliar com skin 64×64 (`npc_ijichi.png`), na Escola (perto do caminho do Portão Sul, `-4, +22`) e no posto da Cidade (`+8, +16`). O diálogo ganha dois botões:
  - **Ir à Cidade / Voltar à Escola:** transporte instantâneo entre os dois locais.
  - **Renascer aqui / Renascer na Escola:** marca o renascimento no posto da Cidade (posição forçada, sem cama) ou devolve para o spawn da Escola.
  - O servidor confere se o jogador está a até 8 blocos de um Ijichi (`ActionPayload.IJICHI_SERVICE = 31`, `PROTOCOL_VERSION` 25).
- **HUD da missão principal:** objetivos de falar/duelar com NPC agora mostram seta e distância até o NPC **mais próximo** (Escola ou posto da Cidade), calculado no cliente sem alocação.
- **Ficha:** a linha de pontos disponíveis mostra quantos vieram da história (`história: +N`).
- **Domínios:** NPCs fixos (Escola e Cidade) não são mais presos, empurrados ou atingidos por acertos garantidos, inclusive o Domínio de Mahito perto do posto.
- **Aba Secundárias:** a grade continua com os 12 personagens que têm side-quests (`Quests.SIDE_QUEST_NPCS`); o Ijichi fica fora dela.
- **Testes:** 147 JUnit e 66/66 GameTests (+1: renascimento pelo Ijichi).

## Fase 5 — Bloco 2 (etapa 1): Cidade 256×256, Metrô e Centro de Detenção

- **Cidade ampliada para 256×256** (`CITY_HALF` 52 → 128) numa grade de ruas: avenidas em cruz, ruas secundárias e anel externo. A planta fica em `logic/CityLayout` (pura, com JUnit): tabela estática de lotes (tipo, área, altura, paleta por hash da posição e fachada).
- **`CityBuilder` reescrito por lotes:** cada chunk visita só os lotes que o cruzam (índice pré-calculado uma vez por obra), com `MutableBlockPos` estático e obra de 1 chunk por tick (`SiteBuildQueue`). Prédios antigos mantidos (Relógio, torres, corporativo, galeria) e novos: casas, lojas com toldo e letreiro neon, konbinis, apartamentos com sacadas, estacionamentos, parque com fonte e cerejeiras, estação de trem elevada, hospital com heliponto e delegacia.
- **Metrô subterrâneo:** 3 bocas com escadas, túnel com trilhos, plataformas iluminadas com bancos e placas, e um trecho largo reservado para a arena do Túnel do Metrô (etapa 2). Escavação por coluna com casca sólida (sem infiltração de água ou cavernas).
- **Centro de Detenção Juvenil** num lote próprio: muro, guaritas, portão, pátio, bloco de celas de 2 andares e arena do chefe. O `ch1_q05` (Megumi + Portador de Dedo) agora marca a área na arena e o chefe nasce nela.
- **Lotes reservados:** Escola Abandonada (arco do Junpei, etapa 2; só terreno nivelado e muro simples) e 3 lotes `RESERVED`.
- **Santuários Selados** movidos para lotes próprios na periferia; NPCs do posto, spawn de teleporte e âncoras das missões continuam em chão livre (verificado em JUnit).
- **Mundos antigos:** `WorldSitesData.FORMAT_VERSION` 4 com `cityLayoutVersion`; cidade antiga é marcada para reconstrução (limpa e reconstrói em lotes ao se aproximar) e os NPCs do posto são reaproveitados pelo UUID, sem duplicar. Novo comando **`/sc rebuild city`**.
- **`SiteLocator`:** busca da Cidade amostra 5×5 pontos cobrindo os 256 blocos.
- **Testes:** 153 JUnit (+6 em `CityLayoutTest`) e 67/67 GameTests (+1: obra completa, reconstrução sem duplicar NPCs e chefe na arena do Centro de Detenção).

## Fase 5 — Bloco 2 (feedback + etapas 2 e 3): correções, Escola Abandonada, Metrô e Facção Renegada

- **Correção — NPCs se multiplicando ao entrar na Cidade/Escola:** as entidades de um chunk carregam depois dos blocos, então a busca pelo UUID falhava e um NPC novo era criado. Agora, se o NPC salvo não é achado e as entidades do chunk ainda não carregaram, nada é criado (tenta de novo ao entrar). A conferência roda uma vez por sessão ao entrar na Escola/Cidade (não mais em todo login) e remove duplicatas antigas, deixando 1 por papel.
- **Ijichi:** botão próprio **“Ir para a Cidade”** / **“Voltar à Escola”**, separado de Conversar. Se a Cidade ainda não foi construída, o Ijichi enfileira a obra e leva o jogador automaticamente quando ela termina (sem travar o servidor).
- **Mais pontos de atributo por missão:** missão comum 2–4 pontos (`XP / 400`); chefes, promoções e duelos canônicos dão **6**. Capítulo 1: 26 pontos, Capítulo 2: 44 (antes 9 e 15). Continuam devolvidos pelo Selo do Renascimento.
- **Escola Abandonada (arco do Junpei):** prédio de 3 andares degradado (janelas quebradas, buracos no piso e telhado, teias, mesas caídas, escada de mão), corredor central com salas, ginásio com marcas de maldição na quadra e pátio de terra com portões.
- **Cenários de combate:** entrar no térreo da escola desperta 5 maldições; o ginásio desperta a **Maldição do Ginásio Abandonado** (chefe); a arena do Túnel do Metrô desperta o **Devorador do Túnel** (chefe) com 3 Sombras dos Trilhos. Recarga de 5 min por cenário; gatilho por AABB no passo periódico do jogador (sem varredura por tick).
- **Facção Renegada:** **Junpei Yoshino** (Escola Abandonada) e dois renegados originais, **Daigo Kurogane** (posto da Cidade) e **Mio Nezumi** (plataforma do Metrô), com skins próprias e `!` roxo. Só oferecem trabalho com **Karma 40 ou menos**; com Karma alto recusam com fala própria. **8 missões secundárias** com recompensa total igual à do caminho heroico (sem Fama) e −8 Karma por entrega.
- **Aba Secundárias:** novas sub-abas **Escola Jujutsu** e **Renegados**; missões renegadas mostram a categoria em roxo e o custo de Karma.
- **Técnico:** `PROTOCOL_VERSION` 26 (34 side-quests na ficha); ids de NPC 13..15 e de side-quest 26..33 acrescentados no fim; máscaras de progresso das side-quests agora em `long`.
- **Testes (etapas 2–3):** 160 JUnit (+7: `CityEncountersTest`, `RenegadeQuestsTest`) e 69/69 GameTests (+2: NPCs não se multiplicam em 5 entradas/chunk sem entidades; renegados só contratam com Karma baixo; o teste da Cidade inteira agora cobre Ijichi ida e volta, Escola Abandonada, gatilhos e posições dos renegados).

## Fase 5 — Bloco 2 (etapa 5): NPCs reagem ao Karma e à Fama — Bloco 2 concluído

- **Falas por alinhamento:** os 13 NPCs da Escola têm saudação própria para Karma Maligno e para Herói (Gojo e Yaga fazem um aviso sério aos Malignos); fora dos extremos, as falas antigas continuam.
- **Shoko Ieiri:** novo botão **Tratamento** (cura total e remove veneno, wither e fraqueza). Com Karma Maligno ela recusa o tratamento e as missões dela.
- **Arsenal da Maki:** o preço agora depende do Karma (Maligno +25%, Herói −10%) e da Fama (até −10%), com teto de −20% a +25%. A loja e a reforja mostram e cobram o preço final.
- **Contratos de elite:** com Fama **Renomado**, o Diretor Yaga (caminho heroico) e o Kurogane (caminho renegado) oferecem 1 contrato cada: 4 maldições de Grau 1+ por 1.800 XP, 300 TP e 3.000 ¥.
- **Renegados e Fama:** com Karma baixo e Fama Renomado, Junpei, Kurogane e Mio comentam que "a Escola conhece você".
- **Técnico:** `NpcReactions` (lógica pura, chaves em cache), `ActionPayload.SHOKO_TREATMENT = 32`, side-quests 34..35, `PROTOCOL_VERSION` 27.
- **Testes:** 165 JUnit (+5 em `NpcReactionsTest`) e 70/70 GameTests (+1: preço muda com o Karma e Shoko recusa o Maligno).

## Fase 5 — Sugestões aplicadas (revisão da fase inteira)

- **Pontos de atributo revistos:** missão comum agora dá **1 a 3** pontos (`XP / 400`); chefes, promoções e duelos canônicos continuam com **6**. Capítulo 1: 19 pontos, Capítulo 2: 40, Interlúdio do Junpei: 16. Total da história: **75** (era 70 só nos 2 capítulos).
- **Escolhas de diálogo com Karma:** 5 momentos com 2 respostas (lado da Escola sobe o Karma, lado renegado desce). Megumi antes do Centro de Detenção, Nanami antes de Mahito, o primeiro encontro e o desfecho com Junpei, e uma oferta do Kurogane (livre, depois do Cap. 1). As da história seguram a conversa até você responder.
- **Interlúdio — Arco do Junpei (6 missões):** começa depois da Promoção a Grau 2. Nanami manda investigar a Escola Abandonada; você conhece Junpei, limpa o corredor do térreo (8 maldições), treina com ele, derrota a **Maldição do Ginásio** (Grau 1, 320 HP) e decide o destino dele: voltar para a luz (+12 Karma) ou seguir a vingança (−12 Karma). O Diário ganhou a entrada **Interlúdio — Arco do Junpei**.
- **Navegação na Cidade:** placa de direção nos 9 cruzamentos internos (Escola Abandonada, Centro de Detenção, Metrô mais próximo e Posto) e **Mapa da Cidade na tecla M**, com ruas, lotes por tipo, pontos de referência e a sua posição.
- **Maldições de cenário somem:** depois de 3 min sem jogador a 48 blocos, as maldições despertadas pela Escola Abandonada e pela arena do Metrô somem e liberam o cenário (vale também quando o chunk recarrega depois).
- **Desempenho:**
  - NPCs fixos: só os NPCs ainda pendentes são conferidos de novo (antes, um NPC num chunk descarregado fazia repetir a conferência dos 7 da Cidade a cada segundo).
  - Construção da Cidade: os blocos vão direto ao chunk (sem o rastreio por bloco do `Level.setBlock`); os chunks são reenviados inteiros no fim da obra.
  - O `!` sobre os NPCs e a borda azul do diálogo usam um cache recalculado só quando a Ficha muda (antes percorriam as 36 side-quests a cada quadro).
- **Testes isolados:** cada `runGametest` apaga `build/gametest/world` antes de começar; os testes que mexem por vários ticks no `WorldSitesData` global rodam em lote (batch) próprio.
- **Técnico:** `SorcererDataNbt.FORMAT_VERSION` 18 (`dialogChoices`), `PROTOCOL_VERSION` 28 (`NpcDialogPayload` com a escolha pendente, `ActionPayload.DIALOG_CHOICE = 33`), missões de história 21..26, flags `junpei_arc_completed`, `junpei_redeemed` e `junpei_fallen`.
- **Testes:** 174 JUnit (+9: `DialogChoicesTest`, `CityNavTest`, despawn e âncoras do Arco em `CityEncountersTest`) e 72/72 GameTests (+2: maldição abandonada some; escolha de Karma segura a conversa e avança o Arco do Junpei; o teste da Cidade inteira confere as 9 placas).

## Fase 5 — Bloco 3 (Capítulo 3: Intercâmbio de Kyoto + Pista de Corrida + Hotfix Ijichi)

- **Hotfix — Botões invisíveis no Diálogo RPG (`NpcDialogScreen`):** corrigido o bug em que `render()` desenhava apenas 5 botões fixos; agora todos os botões criados na tela (transporte e respawn do **Ijichi**, tratamento da **Shoko** e opção A das escolhas de Karma) são renderizados corretamente sem alocação por quadro.
- **Nova área na Escola Jujutsu — Pista de Corrida (Campo Atlético):** acoplada ao lado Leste da Escola (`68×68` blocos, ligada por passagem no muro leste), com muro tradicional japonês, talude gramado com escadas de pedra, pista oval em terracota vermelha com faixas brancas e gramado interno com áreas de treino. Saves antigos recebem a expansão automaticamente ao entrar na Escola (`WorldSitesData.instituteLayoutVersion = 2`).
- **4 novos NPCs canônicos de Kyoto (na Pista de Corrida):** **Aoi Todo**, **Mai Zenin**, **Noritoshi Kamo** e **Kasumi Miwa**, com skins 64×64 e Sparring com golpes assinatura (incluindo *Boogie Woogie* do Todo).
- **Capítulo 3 — "Evento de Intercâmbio de Kyoto" (`ch3_q01..ch3_q10`, 10 missões):** entrada 4 do Diário após o Interlúdio do Junpei, com 2 novas escolhas de Karma (`todo_question` e `zenin_pride`), consequências narrativas e mecânicas do desfecho do Junpei (`junpei_redeemed` vs `junpei_fallen`), invasão com o chefe **Hanami [Grau Especial]** (`620 HP`, Raízes Amaldiçoadas, Feixe Floral e Expansão de Domínio Inimiga) e **Promoção a Grau 1** no nível 30 (`+¥ 3.500` e `+120 Fama`).
- **Técnico:** `SorcererDataNbt.FORMAT_VERSION` 19, `PROTOCOL_VERSION` 29, `WorldSitesData.FORMAT_VERSION` 5, missões 27..36, flag `chapter_3_completed`, `CursedSpiritEntity.VARIANT_HANAMI`.
- **Testes:** 177 JUnit (+3) · LangTest 1:1 (+105 chaves) · 73/73 GameTests (+1: duelo com Todo, chefe Hanami + Domínio e Promoção a Grau 1).

## Fase 6A — Etapas 1 e 2 (+ Polimento): Clãs Canônicos, Árvore da Técnica, 2 Barras e Base PvP

- **Clãs e Técnicas Canônicas:** substituídos os clãs originais pelos 4 canônicos (**Inumaki** → *Fala Amaldiçoada*, **Zenin** → *Projeção*, **Gojo** → *Ilimitado*, **Kamo** → *Manipulação de Sangue*) e consolidadas **11 famílias canônicas** (com *Boneco de Palha*, *Santuário*, *Proporção*, *Construção*, *Boogie Woogie*, *Chamas da Calamidade* e *Plantas da Calamidade*), cada uma com **6 ativas + 3 passivas** e ícones próprios; técnicas autorais antigas removidas (`ElementTechniques` / `DiseaseTechniques`) com migração automática de saves.
- **Árvore da Técnica (`logic/TechniqueTree`):** substitui Ranks I–V nas inatas por Níveis `1..16` (1 Ponto de Técnica por nível, 9 nós: `A1..A6` + `P1..P3`, Suprema no Grau 2+, respec por 100 TP), com tela em árvore integrada na aba **Técnicas** (`PathScreen`), preservação de desbloqueios por família (`techTreeMasks`) e `/sc techtree`.
- **2 Barras × 4 Slots (`H`):** alternância entre Barra 1 e Barra 2 (`SorcererKeys`), flash de 350 ms + som de clique e **4 pontos de recarga da barra inativa** no HUD (`SorcererHud`).
- **Origens de Receptáculo:** Receptáculo deixa de usar clãs e passa a escolher entre **Maldição Especial** (`POOL_HUMAN`, sem *Santuário*) e **Sukuna** (exclusivo de *Santuário*, selo `×1,22`, custo `×1,05`, `+10%` melee no Reforço); `POOL_CURSE` ampliada para 70% comuns e 30% raras (Calamidades sem passiva de Desastre).
- **Base PvP e Polimentos:** `InnateTechniques.hostile()` e `PulseEntity` seguem `canHarmPlayer` (ignorando Criativo/Espectador), **Diminishing Returns** em CC contra jogadores (`CrowdControlLogic`: `100% → 50% → 25% → imune`), **Passiva I** real nas 11 famílias condicionada ao Nó 6, **XP ×1,5** em PvP/Sparring e exibição das técnicas/passivas de origem em `OriginScreen`.
- **Técnico:** `SorcererDataNbt.FORMAT_VERSION = 20`, `PROTOCOL_VERSION = 30`, `Techniques.COUNT = 80`, `Origins.INNATE_COUNT = 11`.
- **Testes:** **182 JUnit** (`TechniqueTreeTest`, `CrowdControlLogicTest`) · **LangTest 1:1** · **72/72 GameTests** (`OriginGameTests.innateExtensions` validando PvP, CC DR e Passiva I).

## Fase 6A — Etapa 3: identidade PvP das 4 famílias reaproveitadas

- **Fala Amaldiçoada (controle com custo):** a voz exige linha de visão (paredes bloqueiam); marca **Eco** (até 3) que *Torça!* (agora alvo único) e *Morra!* consomem (+20%/Eco); *Pare!* atordoa; *Exploda!* empurra; *Despenque!* crava quem está no ar (×1,5); *Durma!* é sono de 3 s que **quebra ao receber dano**; *Morra!* tem recuo por jogador atingido e deixa a voz rouca por 2 s.
- **Boogie Woogie (jogo mental de posição):** **Ritmo** (até 3) por troca/pedra/finta; *Troca Cruzada* deixa o jogador atingido de costas; *Combo* lança o alvo; *Palma Finta* faz palma falsa audível; *Vibraslap* encadeia trocas em até 1 + Ritmo inimigos (+25%/Ritmo).
- **Chamas da Calamidade (dano alto e telegrafado):** marca **Calor** (até 5, apaga na água/chuva); *Erupção* (0,75 s) e *Meteoro* (1,5 s) avisam no chão antes de explodir (×1,25); *Gêiser* vira fuga vertical; *Muralha* vai ao ponto mirado; *Pira* detona o Calor.
- **Plantas da Calamidade (sustento e controle):** *Raízes* brotam após 0,5 s de aviso; **Semente Parasita** floresce em 3 s e cura o dono; *Campo de Flores* cura o dono e deixa inimigos lentos; *Esfera* ×1,3 em alvos presos; *Muralha de Madeira* rompe controles com lentidão própria; *Feixe Solar* em linha, mais forte de dia.
- Onde: `logic/InnateKits` (números puros + `InnateKitsTest`), `technique/InnateTechniques` (kits + `sleep`/`wake`), `Zones` (`ERUPTION`/`METEOR`/`SPROUT` agem no fim), `Marks` (Calor apaga na água), `OriginRules.afterDamage` (acorda do sono), 3 campos só em memória em `SorcererData` (`sleepUntil`, `bwRhythm`, `bwRhythmUntil`). Sem mudança de `FORMAT_VERSION`/`PROTOCOL_VERSION`.
- Desempenho: tudo por evento (cast, fim de zona, vencimento de marca); listas de rascunho reaproveitadas, seleção parcial sem alocação no Vibraslap, Feixe Solar com uma busca de caixa + distância ao segmento.
- Testes: `InnateKitsTest` (6 JUnit) e GameTest `OriginGameTests.innatePvpKits`; testes antigos de Raízes/Meteoro ajustados para o aviso.

### Fase 6A — Etapa 3: polimento (feedback, aviso e passivas)

- **Feedback das marcas:** o rótulo sobre o alvo mostra `xN` para Eco, Calor e Semente (`TechIndicators.mark` → `TechHitPayload.ticks` = acúmulos, sem mudar o formato do pacote); o Ritmo aparece como selo com tempo restante no HUD.
- **Aviso no chão:** Erupção (0,75 s), Meteoro (1,5 s) e Raízes (0,5 s) mostram borda fixa e anel que se fecha (`FxPayload.WARN_FIRE/WARN_METEOR/WARN_ROOTS`, pool de 8 em `InnateFx`, 1 tick de cliente, sem alocação).
- **Sinergias da Passiva I:** Eco Implacável (Eco ×2 de duração), Núcleo Vulcânico (1º Calor entra com 2), Fotossíntese (Semente floresce em 2 s sob o sol), Fuga Instintiva (+1 Ritmo). Descrições atualizadas no lang.
- **Contra-jogo:** ao acordar do *Durma!* o jogador ganha 3 s de imunidade a novo sono e um som de aviso.
- Testes: `InnateKitsTest` (+2: sinergias e teto de dano de combo máximo) e GameTest de imunidade ao sono. 73/73 GameTests.

## Fase 6A — Etapa 4: kits PvP das técnicas de clã

- **Projeção (Zenin):** **Quadros** (até 3, 5 s; 8 s com a Passiva I) ganhos ao acertar um avanço. Errar o avanço trava você 0,5 s (regra dos 24 quadros). *Congelar* atordoa 0,75 s + 0,5 s/Quadro e gasta todos (jogador em Reforço sofre metade). *Ricochete* acerta até 3 alvos (+15%/Quadro), *Sobrecarga* dá Velocidade II e Quadros cheios, *Mach* faz +25%/Quadro e gasta.
- **Ilimitado (Gojo):** *Infinito* reduz golpes diretos à metade, mas drena 1,5 EA por vida bloqueada (−25% com a Passiva I) e **cai sem EA**. *Azul* puxa, deixa lento e marca 3 s; *Vermelho* em alvo marcado causa ×1,4. *Azul Máximo* é vórtice de 3 s. *Roxo* tem aviso de 1 s (anel roxo) e dano ×1,25. *Distorção* deixa rastro na origem.
- **Manipulação de Sangue (Kamo):** vida como recurso (*Convergência* −2, *Escala* −3). *Convergência* comprime o sangue (próximo Perfurante/Supernova ×1,35). *Perfurante* é linha de 18 blocos com **Sangramento** (até 5; tique de 1 s, perde 1 acúmulo por tique); *Supernova* aplica 3. Passiva I: o Sangramento cura você em 20%.
- **Purificação:** `Marks.cleanse` (chamado pela Técnica Reversa) remove Eco, Azul, Calor, Semente e Sangramento.
- Onde: `InnateKits`, `InnateTechniques` (`projection`, `limitless`, `bloodManipulation`, `lineTargets` compartilhado com o Feixe Solar), `Zones.PURPLE`, `FxPayload.WARN_PURPLE`, `OriginRules.damageTakenMultiplier` (Infinito). 5 campos só em memória em `SorcererData`. Sem mudança de `FORMAT_VERSION`/`PROTOCOL_VERSION`.
- Testes: 3 novos JUnit em `InnateKitsTest` e GameTest `OriginGameTests.clanPvpKits` (74/74).

## Fase 6A — Etapa 5: kits PvP de Boneco de Palha, Santuário, Proporção e Construção (fecha a 6A)

- **Boneco de Palha:** **Pregos** (marca, até 5; 10 s, 15 s com a Passiva I). *Prego* e *Salva* (linha) e *Leque* (cone) marcam; *Grampo* detona todos até 32 blocos (mesmo atrás de paredes); *Ressonância* acerta o alvo marcado mais próximo (+25%/Prego, gasta); *Ressonância Máxima* atinge todos e silencia 1 s.
- **Santuário:** *Desmantelar* rápido; *Clivar* soma 6% da vida máxima do alvo (até +12); *Teia* com lentidão; *Malha* zona de 3 s; *Investida* executa (×1,3 abaixo de 30% de vida); *Fuga* com aviso de 0,75 s (anel laranja). Receptáculo do Sukuna: ×1,15.
- **Proporção:** **Ponto 7:3** (marca, 5 s / 8 s Passiva I): técnica ou golpe corpo a corpo no alvo marcado vira crítico ×1,5 e consome. *Dash* aparece atrás do alvo; *Quebra-Guarda* desfaz Pele de Pedra, Infinito e escudo de jogadores.
- **Construção:** *Bala Oculta* ×1,5 em flanco (alvo olhando para longe); *Barricada* 4 s (6 s Passiva I); *Estrepes* zona de 5 s que fere e deixa lento; *Perfurador* em linha de 24 blocos que rompe defesas.
- Purificação (`Marks.cleanse`) também remove Pregos e o Ponto 7:3.
- Onde: `InnateKits`, `InnateTechniques` (`strawDoll`, `shrine`, `ratio`, `construction`), `Zones.FUGA/CALTROPS`, `FxPayload.WARN_FUGA`, `OriginRules` (golpe no Ponto 7:3). Sem mudança de `FORMAT_VERSION`/`PROTOCOL_VERSION`.
- Testes: +1 JUnit (`freeFamilyFormulas`) e GameTest `freeFamilyKits`; 75/75 GameTests. Corrigido GameTest que limpava marcas globais (agora só as do próprio jogador).

### Fase 6A — polimentos finais (1 a 5)

1. **Tabela de dano:** `PvpBalanceTest` trava que nenhum combo das 3 maiores técnicas de uma família passa de 1,5× a vida de referência de um Grau 2 (60 HP) e que a dispersão entre famílias fica < 2,3× (piso Boogie Woogie, teto Chamas).
2. **Contra-jogo:** a Barreira Simples agora limpa as marcas de técnica e o sono em você (`Marks.cleanse` + `wake`); o Corpo Restringido é imune a marcas (`addMark`).
3. **Marcas no alvo travado:** chips no topo da tela com o recurso e os acúmulos (`xN`) das marcas que você pôs no alvo do lock-on (`TechMarkers.drawLockMarks`, pool de 12, texto montado só quando muda). A duração e o "limpar" viajam nos bits do campo `ticks` do `TechHitPayload` (formato do pacote igual).
4. **Contador de recurso nos selos do HUD:** Ritmo e Quadros mostram o número de acúmulos no selo (`TechIndicators.self(..., stacks)`).
5. **Árvore da Técnica:** detalhes e tooltips das técnicas e passivas mostram a linha de recurso da família (`resource.sorcerers.<família>.line`, 11 famílias, pt/en).

### Fase 6B — Etapa 3: polimento visual (padrão de VFX)
- Cada família inata tem seu próprio selo de mão; levar Kokusen ou golpe pesado faz o corpo recuar; a esquiva inclina o corpo; os socos do combo alternam jab, gancho, pesado e finalizador.
- Novos efeitos em camadas (núcleo brilhante, aura 3D e onda de choque) para selos, golpes pesados, Kokusen, Punho Divergente (dois impactos), Domínio, esquiva, fim de combo e vitória, com tremor, FOV e som em camadas.
- Pose de vitória ao vencer chefes e Sparring; pose de meditação na concentração e de Técnica Reversa ao curar.
- Aura com partículas da sua técnica; com a EA zerada, só fumaça. Selos e conjurações aparecem também em primeira pessoa.

### Fase 6B — Etapa 4: técnicas com efeitos novos e mais impacto
- Todas as técnicas inatas agora usam os efeitos em camadas da sua família (o Azul implode, o Santuário corta em arco, o Sangue espirra gotas, as Chamas soltam brasas) e mostram o modelo 3D da habilidade.
- Golpes fortes congelam a cena por um instante para todos por perto; o Kokusen pisca em negativo; quem apanha recua para o lado de onde veio o golpe.
- Socos deixam rastro; o soco carregado brilha e puxa energia antes de soltar; golpes pesados racham o chão.
- Expandir o Domínio gira a câmera em volta de você enquanto a barreira se fecha.
- Nova opção "Intensidade dos efeitos" e comandos de teste `/scvfx` e `/scanim`.

## Ilimitado físico: Vazio Roxo como entidade (07/12/2026)

- Vazio Roxo agora é a `HollowPurpleEntity`: 30 ticks de carga à frente do conjurador (Lentidão leve) com Azul e Vermelho orbitando e convergindo; depois voa 90 blocos em linha reta na mira abrindo um túnel esférico (raio 3) e ferindo em pulsos quem estiver na hitbox 5×5×5. Substitui o aviso no chão (`Zones.PURPLE`).
- Destruição sem drop e sem partícula vanilla (`setBlock(AIR, 2)`), só na casca frontal da esfera, com um `MutableBlockPos` reaproveitado, pulando ar e indestrutíveis, teto de 256 blocos/tick e parada em chunk não carregado.
- Visual procedural em camadas (`client/vfx/HollowPurpleRenderer`): núcleo branco-roxo, casca roxa girando com anéis, aura translúcida, rastro, raios 3D novos a cada 2 ticks, anéis de pressão no caminho, faíscas/fumaça próprias e tremor proporcional à distância (soco + FOV no disparo).
- Onde: `logic/HollowPurpleLogic` (+ JUnit), `technique/HollowPurpleEntity`, `gametest/HollowPurpleGameTests`. Azul e Vermelho físicos ficam para a próxima etapa.

## Ilimitado físico: Azul e Vermelho como entidades (07/12/2026)

- Azul (`BlueOrbEntity`): surge no ponto da mira e dura 4 s; puxa todos os hostis num raio de 10 com força crescente perto do núcleo, esmaga quem está no núcleo a cada 5 ticks (e marca para o Vermelho) e implode nos últimos ticks. Visual: núcleo azul-escuro que "suga a luz", casca ciano girando, anéis de sucção fechando, raios finos e partículas em espiral.
- Vermelho (`RedOrbEntity`): carga de 15 ticks na mão com FOV kick leve, disparo a 2,4 blocos/tick e explosão de repulsão no primeiro bloco ou alvo: empurrão extremo, blocos quebrados num raio de 4 (sem drop) e dano extra em quem bater numa parede logo depois. Consome a marca do Azul (×1,4). Visual: núcleo branco incandescente, aura vermelha, rastro, clarão e 3 anéis de choque em easeOutExpo com tremor forte.
- Base comum `technique/LimitlessOrbs` (dono, limpeza). O teste genérico de VFX por família passou a usar o Santuário, já que o Ilimitado tem visual próprio.
- Onde: `logic/LimitlessOrbLogic` (+ JUnit), `client/vfx/BlueOrbRenderer` e `RedOrbRenderer`, `gametest/LimitlessGameTests` (substitui `HollowPurpleGameTests`).

## Ilimitado físico: ajustes (07/12/2026)

- Vazio Roxo mais forte: cada pulso (a cada 4 ticks) passa de 0,6 para 1,0 × dano da técnica.
- Proteção da Escola Jujutsu: Vazio Roxo e Vermelho não quebram blocos dentro dos muros da Escola nem na Pista de Corrida (a mesma zona segura já usada contra explosões e spawns).

## Técnicas máximas físicas, PvP e regra de servidor (07/12/2026)

- Azul Máximo agora é o próprio Azul físico em escala maior: puxa de até 14 blocos, esmaga quem está no núcleo e implode no fim abrindo uma cratera.
- Meteoro cai de verdade do céu, inclinado e acelerando, com rastro de fogo; a explosão continua igual e agora deixa uma cratera.
- Fuga: o arco de chamas se forma na mão e a flecha voa até o ponto mirado; explode antes se acertar um bloco ou inimigo no caminho.
- Supernova: orbes de sangue giram em volta de você por meio segundo e explodem juntos em estilhaços.
- Nova regra `/gamerule sorcerersBlockBreaking false` para servidores e mapas prontos: nenhuma técnica quebra blocos.
- Testes novos: duelo com dois jogadores reais (com e sem PvP), arena cheia medindo o tick do servidor e as quatro técnicas acima.

## Roteiro de teste da 6B: correções, balanceamento e assets (08/12/2026)

- Correções: teste intermitente dos NPCs fixos da Escola (a checagem de chunk carregado agora olha só o ponto do NPC); a câmera do Domínio não atravessa mais paredes (raycast de blocos encurta a órbita); limpeza do Roxo e do Vórtice antigos (`Zones.PURPLE`, `Zones.VORTEX`, `FxPayload.WARN_PURPLE`, `MAX_BLUE_PULL`).
- Balanceamento: Vazio Roxo com pulso a cada 2 ticks e no máximo 3 pulsos por alvo (1,25 × dano no total); esmagamento do Azul Máximo 1,0 → 0,75; choque na parede do Vermelho 0,6 → 0,4. Tabela em BALANCEAMENTO.md; `PvpBalanceTest` trava a curva das finalizadoras.
- Sons: 39 SFX novos sintetizados (46 no total), cada técnica com som de conjuração e de impacto (`logic/TechSounds`).
- Modelos: os 24 efeitos GeckoLib refeitos em pixel art com camada emissiva (`tools/asset_producer/presets_fx.py`).
- Skins: as 20 skins de NPC revisadas (gola alta do Toge cobrindo a boca, coldre da Mai).
- Teste novo: todas as 66 técnicas inatas conjuradas duas vezes pela tecla em Survival (`everyInnateAbilityCastsTwiceThroughTheKey`).
- Pendente: causa do crash da Convergência no cliente (aguardando o crash report).


## Fase Final: Etapa 1

Branch `claude/project-thread-ngi7eg` (antes `fase-final-etapa1`), um commit por lote; 102 GameTests. NBT `FORMAT_VERSION` 21, rede `PROTOCOL_VERSION` 32, `WorldSitesData.FORMAT_VERSION` 6.

- **Lote A (HUD e sons):** a Esquiva não mostra mais o nome da técnica; o som de desafio fica só nas missões que promovem (o resto usa um som leve); o título de região tem recarga de 30 s por região, folga de 3 blocos ao sair da Escola e, em combate, só a linha da action bar; elementos da mira alinhados ao centro vanilla e empilhados (`HudAnchor`).
- **Lote B (XP e Quadro):** `Progression.grantXp` aplica dificuldade e Talismã em todo ganho de XP; o Quadro troca as ofertas disponíveis quando o grau do jogador muda.
- **Lote C (dificuldade):** 4 dificuldades globais (Calouro, Feiticeiro, Veterano, O Mais Honrado) escolhidas na criação, com multiplicadores de XP, Ienes, Fama, vida e dano inimigos e itens; Permadeath no O Mais Honrado (o personagem recomeça e pode escolher de novo); Talismã da Fortuna (10 min de XP ×2 por uso, acumula); tempo de campanha na Ficha; `/sc difficulty`.
- **Lote D (números):** nível recomendado "Nv. rec. N" (verde/amarelo/vermelho) no Diário, nas Secundárias, no Quadro e no HUD, calculado por `logic/RecommendedLevel`; Portador de Dedo mais justo (150 HP, 7 de dano, aviso mais longo) e `ch1_q04` com 4 maldições; Mahito com 380 HP e Domínio mais curto e fraco; ginásio e Hanami ajustados pela fórmula; Proporção, Boogie Woogie e Projeção escalam com FOR/AGI (sem Controle); XP das side-quests ×1,75.
- **Lote E (mundo):** 40% mais hostis naturais e um passe extra que traz Espíritos Amaldiçoados quando há poucos inimigos por perto; 13 conquistas novas, concedidas também em saves antigos.
- Testes: `FinalPhaseLogicTest`, `RecommendedLevelTest` e `FinalPhaseGameTests` (título com recarga, refresh do Quadro, Permadeath, teto de spawn e conquistas retroativas).
- **Correções do teste em jogo:** o Permadeath zerava uma cópia temporária da ficha e o Fabric devolvia a antiga ao jogador (a nova campanha não começava e o Talismã "restaurava" o personagem); o `COPY_FROM` agora anexa o mesmo objeto e o Permadeath lê a dificuldade salva. Recompensas do Quadro em grade 2×2 dentro do card; dificuldade e tempo de campanha da Ficha em linhas próprias; Talismã cabe no slot e fica menor na mão. GameTest `permadeathRespawnStartsAFreshRunAndStaysReset` (respawn real, troca de dificuldade, primeira missão e Talismã).
