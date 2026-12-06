# Estado Atual do Projeto (Checkpoint de Continuidade)

> Última atualização: 06/12/2026 — Fase 5 Blocos 1, 1.1 e 1.2 + **Bloco 2 concluído (etapas 1–5)** (Cidade 256×256, metrô, Centro de Detenção, Escola Abandonada, cenários de combate e Facção Renegada) + correções do feedback (NPCs duplicados, botão do Ijichi, pontos de atributo).
> Todos os testes passando: **BUILD OK** · **165 JUnit** · **LangTest 1:1** · **70/70 GameTests**.

## Versões e Contagens Atuais
- **Stack:** Minecraft 1.21.1 · Fabric Loom · Mojang mappings · Java 21 · Mod ID `sorcerers`
- **NBT (`SorcererDataNbt`):** `FORMAT_VERSION = 17` (migra saves antigos automaticamente; inclui Ienes `¥`, 36 side-quests (26..33 renegados, 34..35 contratos de elite) + `trackedSide`, `CHAPTER_2_COMPLETED`, 21 missões de história)
- **Rede (`ModNetworking`):** `PROTOCOL_VERSION = 27` (payloads sem `String`)
- **SavedData (`WorldSitesData`):** `FORMAT_VERSION = 4` (Escola Jujutsu + Bioma Cidade `sorcerers:cursed_city` + NPCs fixos da Escola + posto da Cidade em `cityNpcUuids` + `cityLayoutVersion`; cidade com planta < `CityLayout.LAYOUT_VERSION = 2` é reconstruída)
- **Git:** alterações acumuladas ainda **não commitadas** no working tree (não fazer commit/PR sem o usuário pedir).

## Fases Concluídas
- **Fases 0 a 3 + Feedbacks v3/v4:** energia amaldiçoada, atributos, combate (reforço `R`, bloqueio botão direito, aparada, ataque forte, combos, lock-on `Tab`, estamina), 4 raças, clãs/tipos de maldição, 15 famílias inatas com maestria I–V e passivos, 6 classes + 12 especializações + árvore de classe (8 nós), 5 ferramentas amaldiçoadas, Boneco de Treino.
- **Fases 4 e 4.5 + Polimento:**
  - **Escola Jujutsu de Tóquio** (spawn inicial em planície, zona segura, regeneração ×2, camas, mural físico do Mission Board, Talismã de Retorno com **Shift+Clique Direito → Cidade Amaldiçoada**, comando `/sc rebuild institute`; jardins gramados com relva/samambaias/flores/bambuzais, cerejeiras com pétalas, torres de canto, Portão Torii aprimorado, Salão Principal com engawa e telhado duplo, Pagode iluminado, Pavilhão de Madeira com escadaria e beiral, Dojo detalhado) e **Bioma Cidade Moderna** (`sorcerers:cursed_city`).
  - **Entidades próprias de Maldição (`CursedSpiritEntity` + `CursedSpiritRenderer`):** 3 variantes com skins 64×64 (`tools/gen_curse_skins.py`): *Errante* (spawn natural na Cidade + Purificação/Defesa de Barreira), *Elite Marcada* (rajada de EA telegrafada) e *Portador de Dedo* (chefe com rajada telegrafada e onda de choque).
  - **Sistema de Dinheiro — Ienes (`¥`, `SorcererData.yen`):** ganho nas missões do **Mission Board** (pagamento base `{250..12000} ¥` + bônus diário 3/3 `×1,5`), **Side-Quests**, **Sparring**, **Eventos de Cortina** e **Santuários Selados**; exibido na Ficha, no Quadro e gerenciável via `/sc yen add`.
  - **Loja do Arsenal em Ienes (Maki Zenin, `ArsenalShop` / `ArsenalScreen`), Uniformes Jujutsu e Reforja:** 12 itens em grade de 2 colunas pagos em `¥` (5 Ferramentas Amaldiçoadas, 4 peças do **Uniforme da Escola Jujutsu** com bônus de conjunto em 2+ e 4 peças via `UniformBonus`, e utilidades) + botão **Reforjar Ferramenta na Mão** (`+1..+4`, `+12%` dano/nível + reparo).
  - **Sparring Não-Letal com Golpes Assinatura (`SparringEntity` / `SparringEvents`):** duelos de treino contra Gojo, Megumi, Nobara, Yuji, Maki e Panda com ataques telegrafados próprios de cada personagem, sem morte/perda de itens, rendendo XP, TP e Ienes (`¥`).
  - **Eventos de Cortina (`CurtainEvents` / `CurtainPayload`) e Santuários Selados (`SealedShrineBlock`):** cúpula negra 3D na Cidade Amaldiçoada com chefe próprio (`/sc curtain start|clear`) e 2 Santuários Selados nas bordas da Cidade (`/sc shrine`) com Ienes, TP, relíquias e 50% de emboscada.
  - **UX & Imersão (`SorcererHud`, `QuestHud`, `RpgBannerHud`, `NpcDialogScreen`):** indicador visual pulsante da janela de **Impacto Ressonante (Kokusen)** na mira, **HUD Compacto** (`HUD: Full / Mini` na barra de Missões), **Banners RPG animados** (`BannerPayload`) para marcos importantes e **diálogos reativos** dos 11 NPCs a Grau, Fama, Karma e técnicas de ápice.
  - **Hostis diurnos e imunidade solar:** `HostileDaySpawnMixin` permite spawn natural de hostis durante o dia (respeitando tochas/luz de bloco e zona segura da Escola) e `HostileSunImmunityMixin` torna hostis sensíveis ao sol imunes a queimadura solar.
  - **Mission Board** (3 missões diárias de **8 tipos distintos**: Exorcismo, Caçada, Purificação, Treino, **Maestria de Combate**, **Defesa de Barreira**, **Caça de Grau** e **Prova de Ressonância**, Karma 0–100, Fama, graus em hostis Grau 4..Especial, Boss Bars com modificadores, 6 receitas Survival, 10 conquistas).
- **Fase 10 (Árvores de Habilidades Completa):**
  - **5 árvores × 16 nós = 80 nós** (*Controle e Leitura*, *Foco*, *Auras*, *Energia Reversa*, *Domínio & Barreiras*), moeda própria (**1 pt / 3 níveis** + TP, 33 pts até Nv. 100), respec Survival (250 TP), **Leitura Vital** (HP 3D com linha de visão e fade), 7 novas ativas + Punho Divergente na árvore, tela constelação com pan/zoom/pulo cross-tree.
- **Fase 6.5 Completa (Barreira Simples, Reversa, Domínio e Votos):**
  - **Barreira Simples (`Z X C V`):** anel ciano 3D no chão, reduz dano de técnicas e anula acertos garantidos de Domínios.
  - **Técnica Reversa (`F`, `Shift+F` Pulso Positivo):** segurar `F` cura (2 EA → 1 HP) e purifica; **Fluxo Constante** (ápice late-game **Nível 65, Maestria IV, 280 TP**) liga/desliga no `F`, **desativa regeneração de EA**, amplifica cura (`×1,75→×2,35`), reduz gasto por Maestria (`×1,70→×1,22`) e acelera exaustão pós-Domínio (**3×**) e recarga do Domínio (**4×**) com tag `RECUP. DOMÍNIO` no HUD/Ficha.
  - **Expansão de Domínio (`B`):** cúpula 3D 100% no cliente (0 blocos alterados), **15 acertos garantidos**, **Choque de Domínios**, **barreira de contenção** que impede sair de dentro com impacto visual/sonoro (`FxPayload.DOMAIN_WALL`), imunidade de **Corpo Restringido**.
  - **5 Votos Vinculantes (Grau 2+, máx. 2 ativos):** *Revelar a Técnica*, *Juramento de Distância*, *Pacto do Último Fôlego*, *Voto do Silêncio* (sela inatas, +22% físico / −25% estamina melee) e *Pacto da Barreira Aberta* (desativa contenção do Domínio, +6 raio até 26 e +20% dano).
- **Arco 1 Canônico + 11 NPCs Canônicos + Diálogo Avançado + Aba `Secundárias`:**
  - **Capítulo 1** (`ch1_q01..q09`) fiel ao 1º arco de Jujutsu Kaisen (*Dedo de Sukuna*, Gojo, Diretor Yaga, Nobara em Roppongi, Megumi + **Portador de Dedo** no Centro de Detenção, Yuji, Maki, Treino Secreto de Gojo, Promoção Grau 3).
  - **11 NPCs fixos na Escola Jujutsu** com skins 64×64 (`tools/gen_npc_skins.py`) em posições livres (`SiteLayout`): **Satoru Gojo**, **Masamichi Yaga**, **Atsuya Kusakabe** (Barreira Simples), **Shoko Ieiri** (Técnica Reversa), **Yuki Tsukumo** (Expansão de Domínio), **Megumi Fushiguro**, **Nobara Kugisaki**, **Yuji Itadori**, **Maki Zenin**, **Toge Inumaki** e **Panda**.
  - **Diálogo RPG avançado (`NpcDialogScreen`, sem blur):** se o NPC não tiver objetivo principal pendente, oferece botões *Aceitar / Progresso / Entregar Side-Quest* (`ActionPayload.NPC_SIDE_QUEST`), *Conversar* (cicla `.idle`/`.chat`) e *Fechar*.
  - **Marcadores (`QuestNpcRenderer`):** **`!` dourado** (missão principal) e **`!` azul** (`#4CC9FF`, side-quest disponível ou pronta).
  - **Sub-aba `Secundárias` (`SideQuestsScreen`)** separada por **abas de personagem** (grade dos 11 NPCs com prévia ao passar o mouse e sub-tela por personagem igual aos capítulos), listando todas as **24 side-quests** (`MentorQuests`: 2–3 missões variadas por cada um dos 11 NPCs, incluindo Diretor Yaga), localização exata e botão **Rastrear no HUD** (`ActionPayload.TRACK_SIDE_QUEST`).
  - **HUD de Missão Secundária (`QuestHud`):** caixa dedicada igual às missões principais com progresso, contagem restante (`faltam X`), barra visual e seta relativa + distância em metros até o NPC, Boneco de Treino, Portão Sul ou Cidade Amaldiçoada.

## Decisões e Preferências do Usuário (Preservar!)
- **Personagens e história canônicos de Jujutsu Kaisen:** o usuário decidiu usar os personagens canônicos da obra (com skins 64×64 na Escola Jujutsu e arcos fiéis ao anime), adicionando novos personagens aos poucos a cada capítulo. *(Técnicas inatas do jogador continuam originais/customizadas por família.)*
- **UX limpa:** sem números `(N)` nas abas da tela de Árvores; sem blur na tela de diálogo de NPCs; botão padrão da Técnica Reversa é **`F`**, Expansão de Domínio é **`B`**.
- **Testes manuais:** o usuário abre o jogo manualmente via PowerShell em `C:\Users\paulo\Documents\SorcerersAndCurses` com `.\gradlew.bat runClient`.

## Fase 5 — Bloco 1 Concluído (Capítulo 2 + Rebalanceamento Global + Arsenal Expandido)
- **Capítulo 2 Canônico ("Sombra na Cidade", `ch2_q01..ch2_q12`):** 12 missões após Promoção Grau 3 com **3 duelos canônicos diretos** via `Quests.SPARRING_WIN` (**Kento Nanami** em `ch2_q03`, **Maki Zenin** em `ch2_q06` e **Megumi Fushiguro** em `ch2_q09`), 4 incursões urbanas na Metrópole Amaldiçoada, confronto final contra **Mahito [Grau Especial]** (`480 HP`, *Transfiguração Ociosa* e **Expansão de Domínio Inimiga — Auto-Encarnação da Perfeição**) e **Promoção a Grau 2** no nível 20 (`CHAPTER_2_COMPLETED`, `+1.600 XP`, `+¥ 2.000` e *Cutelo da Proporção 7:3*).
- **12º NPC Canônico — Kento Nanami (`NPC_NANAMI = 11`):** posicionado na praça central da Escola Jujutsu (`+4, -10`), skin 64×64 (`npc_nanami.png`), Sparring com golpe assinatura **7:3 Ratio**, e 2 novas side-quests (*Precisão 7:3* e *Hora Extra* → **26 side-quests** no total, fechando a grade `2 × 6` de `SideQuestsScreen`).
- **Rebalanceamento Global de Longo Prazo / Endgame:**
  - Jogadores: ganhos elevados em `AttrFormulas` (`FOR +0,22`, `RES +1,5 HP / +0,15 armadura`, `AGI +0,6% vel. / +1,4% atk spd`), `EnergyLogic` (`18×RSV`) e `Stamina` (`1,5×AGI + 0,8×RES`).
  - Inimigos: `MobGrades` fortalecido (Grau 1 = `×5,0 HP / ×2,35 ATQ`, Especial = `×14,0 HP / ×4,0 ATQ`), sorteio natural adaptado ao grau do jogador (`rollNaturalForGrade`, incluindo Semi-Especial para Grau 2+) e escalonamento dinâmico por nível do jogador próximo acima do nível 10 (`MobGradeEvents.onLoad`); elites do Quadro e chefes reescalados.
- **10 Ferramentas Amaldiçoadas (`CursedTools`) + Loja Scrollável da Maki (`ArsenalScreen`):** +5 novas armas com texturas 16×16 (`tools/gen_weapon_textures.py`) e efeitos exclusivos (*Demônio Carniceiro*, *Cutelo 7:3*, *Nuvem Brincalhona*, *Osso de Dragão*, *Katana Divisora de Almas*); loja expandida para **17 itens** com abas de categoria (`Todos`, `Armas`, `Uniforme`, `Itens`), scroll via roda do mouse / botões ▲▼ e barra visual.

## Bloco 1.1 (pedido do usuário após o Bloco 1)
- **Pontos de atributo por missão de história:** `Quests.storyPoints(q) = clamp(xp / 600, 1, 3)`, somados em `Quests.complete`; derivados de `questsDone` (sem NBT novo) e devolvidos no Selo do Renascimento. Cap. 1 = 9 pts, Cap. 2 = 15 pts (vs. 57 por nível até o nv. 20).
- **Posto avançado na Cidade:** Nanami (+8, +12), Yuji (−8, +12) e Nobara (−8, +15) na avenida sul (`SiteLayout.CITY_NPC_ROLES`), cópias fixas dos NPCs da Escola (missão, duelo, side-quest, diálogo). Colocados no fim da construção da Cidade, no `/sc tp city` e no login de saves antigos. Seta do HUD de side-quest aponta para o posto quando o jogador está na Cidade.

## Bloco 1.2 (polimentos)
- **Ijichi (`NPC_IJICHI = 12`, 13º NPC, sem side-quests; `Quests.SIDE_QUEST_NPCS = 12` limita a grade da aba Secundárias):** Escola (−4, +22) e posto da Cidade (+8, +16). Botões no diálogo: transporte Escola ↔ Cidade e renascimento (posto da Cidade forçado / volta ao spawn da Escola) via `WorldSites.ijichiService` (`ActionPayload.IJICHI_SERVICE = 31`).
- HUD da missão principal aponta para o NPC mais próximo (Escola ou Cidade) em objetivos TALK/SPARRING_WIN; Ficha mostra `história: +N`; Domínios ignoram `QuestNpcEntity`.

## Bloco 2 — etapa 1 (Cidade 256×256)
- **Planta pura `logic/CityLayout`:** ruas em grade, 60 lotes de superfície (tabela estática, paleta por hash), lotes subterrâneos do metrô e índice de lotes por chunk. `CityBuilder` constrói só os lotes do chunk atual (1 chunk/tick).
- **Metrô:** 3 bocas com escadas, túnel com trilhos, plataformas e **arena reservada do Túnel do Metrô** (`CityLayout.SUBWAY_ARENA_X/Z`, etapa 2).
- **Centro de Detenção** (lote `11..58 × 70..117`): `ch1_q05` aponta para a arena (`CityLayout.DETENTION_ARENA_X/Z`).
- **Escola Abandonada** (decisão do usuário: arco do Junpei, etapa 2) reservada em `-117..-70 × -58..-11` (`ABANDONED_SCHOOL`, só terreno e muro). A Escola Jujutsu continua no spawn, sem mudanças. + 3 lotes `RESERVED`.
- Saves antigos: cidade marcada para reconstrução; `/sc rebuild city` reconstrói manualmente.

## Bloco 2 — feedback + etapas 2 e 3
- **NPCs fixos sem duplicar:** `WorldSites.ensureFixedNpc` não cria NPC se o UUID salvo não é achado e as entidades do chunk não carregaram (`areEntitiesLoaded`); conferência 1×/sessão ao entrar na Escola (`instituteNpcsVerified`) ou na Cidade (`cityNpcsVerified`), com remoção de duplicatas em ±12. Gancho de teste `WorldSites.setSimulateEntitiesUnloaded`.
- **Ijichi:** botão próprio de transporte; Cidade não construída → `SiteBuildQueue.enqueueCity` + `teleportWhenReady`.
- **Pontos de história:** `Quest.major()` → 6; demais `clamp(xp/400, 2, 4)`. Cap.1 = 26, Cap.2 = 44.
- **Etapa 2:** `logic/CityEncounters` (geometria da Escola Abandonada + AABBs/spawns dos cenários) usado por `CityBuilder.buildAbandonedSchool` e `world/CityEncounterEvents` (gatilho no `checkCityProximity`, 20 ticks; tag `QuestWorld.ENCOUNTER_TAG`).
- **Etapa 3:** `Quests.NPC_JUNPEI/KUROGANE/NEZUMI` (13..15, `INSTITUTE_NPCS = 13` limita a Escola; `RENEGADE_NPCS`), posições em `SiteLayout.cityNpcOffsetX/Y/Z`; `MentorQuests` 26..33 com `RENEGADE_KARMA_MAX = 40`; aba Renegados no `SideQuestsScreen`; `!` roxo no `QuestNpcRenderer`; skins em `tools/gen_npc_skins.py`.
- **Etapa 5:** `logic/NpcReactions` (faixa extrema de Karma → `npc.sorcerers.<papel>.karma_low/high`; renegados `distrust`/`fame_known`; `refusesService` da Shoko), Tratamento da Shoko (`ActionPayload.SHOKO_TREATMENT = 32` → `QuestEvents.handleShokoTreatment`), `ArsenalShop.price/reforgePrice/priceModPct`, contratos `MentorQuests.YAGA_ELITE`/`KUROGANE_ELITE` (Fama Renomado).
- **Mundo de GameTest persiste** em `build/gametest`: um teste que construa a Escola real suja os próximos (use Escola temporária, como no teste da Cidade inteira, ou `gradlew clean`).

## Próximos Passos (Roadmap)
1. **Aguardar feedback do teste do Bloco 1 + 1.1** (Capítulo 2 com 12 missões, duelos canônicos, Mahito com Domínio, rebalanceamento global, 10 armas e loja scrollável).
2. **Fase 5 — Bloco 3:** missões principais do arco do Junpei na Escola Abandonada e Capítulo 3 (Intercâmbio de Kyoto).
3. **Fase 11:** Questline própria da **Maldição Desperta** (`Origins.canDoStory` separado entre feiticeiros e maldições).
