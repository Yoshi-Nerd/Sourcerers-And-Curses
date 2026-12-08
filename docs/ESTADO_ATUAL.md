# Estado Atual do Projeto (Checkpoint de Continuidade)

> Última atualização: 08/12/2026 (handoff) — **Fase Final, Etapa 1 (Lotes A–E + correções do teste em jogo) concluída**. Código no commit `e0976e4` (último commit de código; o commit seguinte só atualiza docs). JUnit verde · **102/102 GameTests** · build OK. Próximo: teste manual do Yoshi no `runClient` e integração na `main`.

## Versões e Contagens Atuais
- **Stack:** Minecraft 1.21.1 · Fabric Loom · Mojang mappings · Java 21 · Mod ID `sorcerers`
- **NBT (`SorcererDataNbt`):** `FORMAT_VERSION = 21` (`xpBoost` e `campaignTicks`; migra saves antigos automaticamente para as 11 famílias canônicas, 4 clãs canônicos e 2 origens de Receptáculo; inclui `activeBar`, `techniqueTreeMask`, `techTreeMasks[11]` por família, 8 slots `slots[8]`, Ienes `¥`, 36 side-quests + `trackedSide`, `CHAPTER_2_COMPLETED`, `CHAPTER_3_COMPLETED`, 37 missões de história e `dialogChoices`)
- **Rede (`ModNetworking`):** `PROTOCOL_VERSION = 32` (`SheetPayload` com dificuldade, Talismã e tempo de campanha; `ActionPayload.SET_DIFFICULTY`; payloads sem `String`; `TechniquePayload` com 8 slots, `activeBar`, `techniqueTreeMask` e `masteryXp[80]`; `ActionPayload` com `SWITCH_BAR`, `UNLOCK_TECH_NODE` e `RESPEC_TECH_TREE`)
- **Técnicas (`Techniques`):** `COUNT = 80` (`4` fundamentos + `11 × 6 = 66` ativas inatas + `3` de topo + `7` ativas de árvore)
- **SavedData (`WorldSitesData`):** `FORMAT_VERSION = 6` (dificuldade global `difficulty`/`difficultyChosen`; Escola Jujutsu `instituteLayoutVersion = 2` com Pista de Corrida a Leste + Bioma Cidade `sorcerers:cursed_city` + 17 NPCs fixos na Escola/Pista + 7 no posto da Cidade)
- **Git:** branch de trabalho `claude/project-thread-ngi7eg` (no GitHub, com este handoff). `claude/project-thread-2nu7ef` (remota) e `fase-final-etapa1` (nome local antigo) apontam para `e0976e4`, o mesmo código. Histórico: checkpoint `bd7f940`, lotes A `11f0cc9`, B `e0f7e44`, C `9bbbb80`, D `8c66083`, E `a5c759c`, correções `ec4d803`, `c15eb22`, `0d247d9`, `291c80c`, docs `e0976e4`. Ainda não integrada na `main`. Não abrir PR sem o usuário pedir.

## Fase Final — Etapa 1 (08/12/2026, concluída)
- **A:** Esquiva sem nome na mira; toast de desafio só em promoção; título de região com recarga de 600 ticks, histerese de 3 blocos na Escola e só action bar em combate (`WorldSites.announceRegion`); `client/HudAnchor` alinha mira, Kokusen, Perigo e Lock-on.
- **B:** `Progression.grantXp` (dificuldade × Talismã) em todo ganho de XP; `MissionBoard.refreshForGrade` quando o grau muda.
- **C:** `logic/Difficulty` + `player/DifficultyRules` (vida inimiga por modificador, dano no `PlayerDamageMixin`, Permadeath no O Mais Honrado), escolha na `OriginScreen`, `/sc difficulty`; `item/FortuneTalismanItem` (GeckoLib, `FortuneLogic`), tempo de campanha na Ficha.
- **D:** `logic/RecommendedLevel` (TTD ≥ 1,5 × TTK, tabela estática) e `client/RecLevelLabel` no Diário, Secundárias, Quadro e `QuestHud`; `logic/EnemyStats` é a fonte única dos chefes; escala física FOR/AGI em `TechniqueDamage`; `MentorQuests.REWARD_XP` ×1,75.
- **E:** `mixin/MonsterCapMixin` (MONSTER ×1,4) e `world/ExtraSpawns` (passe a cada 200 ticks); 13 conquistas novas com sincronia retroativa (`SorcererAdvancements.syncProgress`).
- **Correções do teste em jogo:** Permadeath (o `COPY_FROM` anexa o mesmo objeto; a ficha zerada fica com o jogador novo e o Talismã não restaura a antiga), recompensas do Quadro em grade 2×2, dificuldade e tempo de campanha em linhas próprias na Ficha, Talismã cabe no slot. GameTest novo `permadeathRespawnStartsAFreshRunAndStaysReset` (total 102).
- A Cortina herdou o aviso de 21 ticks e a onda ×0,9 do Portador.

## Decisões do Yoshi para a Etapa 1
1. Seguir as opções sugeridas em todas as perguntas.
2. Remover o título (nome na mira) só da Esquiva.
3. Zerar o personagem só no Permadeath.
4. O acumulável do item de XP (Talismã da Fortuna) é o **tempo**: +10 min por uso; só corre com o jogador no mundo, nunca offline.
5. Permadeath reseta personagem + inventário e mantém o mundo construído.
6. A dificuldade do mod soma com a vanilla e mostra aviso na tela.
7. A escolha é feita na tela de Origem do primeiro personagem; depois de morrer no Permadeath pode escolher outra dificuldade.
8. Pontos de atributo da história ficam ×1,0; "itens recebidos" não inclui drops vanilla.
9. Aumentar a quantidade de spawn e incluir Espíritos Amaldiçoados.
10. Mira conferida em print 2K em tela cheia.
11. Habilidades físicas saem do Controle; o refinamento do Domínio usa o mesmo atributo de escala da técnica.
12. Checar e preparar o que precisar (versões de formato/rede).
13. Commit de checkpoint antes das mudanças (`bd7f940`).

## Pendências conhecidas
- Teste no `runClient` ainda não feito pelo Yoshi depois das correções.
- Chefe do ginásio (`jp_q05`) mais forte que o previsto: alvo era Nv. 12, ficou Nv. 20 porque vem depois da trava de nível 20 (760 HP / 22 ATQ).
- Multiplicadores de Veterano e O Mais Honrado (vida ×1,4, dano ×1,35) altos demais: a rever (Nv. rec. dos chefes vai a 35–71).
- Sons de terceiros ainda no jogo: trocar por sons do `tools/sfx_producer`.
- Prévia visual do Talismã da Fortuna (`tools/asset_producer/previews/fortune_talisman_preview.png`) não conferida pelo Yoshi.
- Crash da Convergência: sem stack trace; suspeita no cliente (primeiro render de GeoFx).
- `PROTOCOL_VERSION` (32) e `FORMAT_VERSION` (NBT 21, `WorldSitesData` 6) precisam ser combinados com o Antigravity antes da integração na `main`.

## Como continuar (para o próximo Claude)
1. Leia `CLAUDE.md`, este arquivo e `docs/PARALELO.md` (nesta ordem); números em `docs/BALANCEAMENTO.md` (seção "Fase Final — Etapa 1").
2. Confira a branch (`git branch --show-current`) e rode `.\gradlew.bat test -q --console=plain` antes de mexer.
3. Próximos passos: integrar a Etapa 1 na `main` (combinando versões com o Antigravity, depois `build` + `runGametest`); apoiar o teste manual do Yoshi e corrigir o que ele achar; resolver as pendências acima.
4. Fora de escopo: Shikigamis. Fase 11 (questline das maldições) pausada. Não criar commit nem PR sem o Yoshi pedir.

## Fase 6B — Roteiro de teste (08/12/2026, sem commit)
- Correções: `WorldSites.FIXED_NPC_ANCHOR` (fim do teste intermitente), `DomainCinematic.freeDistance` (raycast DDA, câmera não atravessa paredes), limpeza de `Zones.PURPLE/VORTEX`, `FxPayload.WARN_PURPLE`, `InnateKits.MAX_BLUE_PULL`.
- Balanceamento: `HollowPurpleLogic` (intervalo 2, `MAX_HITS_PER_TARGET = 3`, `PULSE_MULT = TELEGRAPH_MULT/3`), `LimitlessOrbLogic.MAX_CRUSH_MULT = 0.75`, `WALL_MULT = 0.4`; `PvpBalanceTest.physicalTechniquesStayOnTheCurve`.
- Sons: `tools/sfx_producer/presets_families.py` (39 presets) + `logic/TechSounds` tocado em `InnateTechniques.use` e `TechIndicators.hit`.
- Modelos: `tools/asset_producer/presets_fx.py` (24 efeitos, tipo `fx`), `GeoAssets.FX`, `AutoGlowingGeoLayer` no `GeoFxRenderer`.
- Skins: `tools/gen_npc_skins.py` (Toge e Mai). `ASSETS_TODO.md` 100% marcado.
- GameTest novo: `OriginGameTests.everyInnateAbilityCastsTwiceThroughTheKey` (66 técnicas pela tecla).
- Crash da Convergência: servidor limpo no teste acima; suspeita no cliente (primeiro render de GeoFx com os modelos provisórios antigos). Falta o stack trace.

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
- **Personagens, clãs e técnicas canônicos de Jujutsu Kaisen:** história, NPCs, os 4 clãs (`Inumaki`, `Zenin`, `Gojo`, `Kamo`) e as 11 famílias de técnicas inatas (6 ativas + 3 passivas na Árvore da Técnica dentro da aba `Técnicas`) seguem o cânone de JJK.
- **Receptáculo sem clã:** escolhe entre 2 origens próprias (`Maldição Especial`, que usa a `POOL_HUMAN` normal, e `Sukuna`, exclusivo de `Santuário`).
- **Escopo pausado/adiado:** técnicas de **Shikigamis** estão fora da Fase 6A; a **Fase 11** (Questline das Maldições) está pausada para o futuro; a **Fase 6B** começa somente após o término da **Fase 6A**.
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
1. **Fase 6B** (polimento avançado de combate; a 6A está fechada) e (polimento avançado de combate após fechar a 6A) e **Fase 11** (Questline própria da *Maldição Desperta*, pausada no momento).

## Fase 5 — Bloco 3 (concluído)
- **Hotfix `NpcDialogScreen`:** array fixo `dialogButtons` preenchido em `init()` e renderizado em laço indexado em `render()` — corrige botões invisíveis do **Ijichi** (transporte/respawn), **Shoko** (tratamento) e opção A de escolhas de Karma.
- **Pista de Corrida (Campo Atlético):** `InstituteBuilder.buildAthleticTrack` acoplada a Leste da Escola (`x: +45..+113, z: -34..+34`, passagem no muro leste `x = +44`), com muro japonês, talude gramado com escadas de pedra, pista oval vermelha com faixas brancas e gramado interno. Saves antigos recebem a expansão automaticamente em `WorldSites.upgradeInstituteTrackIfNeeded`.
- **Delegação de Kyoto (índices `16..19`):** `NPC_TODO`, `NPC_MAI`, `NPC_KAMO`, `NPC_MIWA` posicionados na Pista de Corrida, skins 64×64 (`tools/gen_npc_skins.py`), Sparring com golpes assinatura (*Boogie Woogie* do Todo troca posição com o jogador).
- **Capítulo 3 ("Evento de Intercâmbio de Kyoto", `ch3_q01..ch3_q10`, entrada 4 do Diário):** 10 missões (+40 pts → 115 no total), escolhas `TODO_QUESTION` e `ZENIN_PRIDE`, consequências narrativas e mecânicas de `JUNPEI_REDEEMED` vs `JUNPEI_FALLEN`, chefe **Hanami [Grau Especial]** (`VARIANT_HANAMI`, `620 HP`, Raízes, Feixe Floral e Domínio inimigo abaixo de 45% HP) e **Promoção a Grau 1** no nível 30 (`CHAPTER_3_COMPLETED`, `+¥ 3.500`, `+120 Fama`).

## Sugestões da revisão da Fase 5 (aplicadas)
- **Decisão (registrada aqui):** o Arco do Junpei entrou como **Interlúdio** (entrada 3 do Diário, `Quests.JUNPEI_CHAPTER = 3`, chave `jp`) e não como Capítulo 3. O número do capítulo não é salvo (só os índices das missões), então o futuro Capítulo 3 entra como `chapter = 4` / chave `ch3` sem quebrar saves. As missões novas são os índices 21..26, acrescentados no fim.
- **Pontos:** `clamp(XP / 400, 1, 3)` nas comuns, 6 nos chefes/duelos/promoções (`jp_q05` incluso). Totais: 19 / 40 / 16 = 75.
- **Escolhas de Karma (`logic/DialogChoices`):** 5 escolhas salvas em `SorcererData.dialogChoices`. O servidor manda a escolha pendente no `NpcDialogPayload`; `QuestEvents.handleDialogChoice` confere o NPC a 8 blocos e o momento, aplica o Karma e avança a conversa da missão.
- **Renegados nas missões:** `QuestWorld.ensureNpc` usa o posto fixo da Cidade para papéis 13..15 (`WorldSites.ensureCityNpc`) e a âncora do HUD aponta o posto mesmo com o chunk descarregado.
- **Cidade:** `logic/CityNav` (placas e pontos de referência), `client/CityMapScreen` (tecla M), `CityBuilder.put` escreve direto no `LevelChunk` (POI ainda pelo `Level`), `CursedSpiritEntity.markEncounter` + despawn por abandono.
- **NPCs fixos:** máscaras `instituteNpcsPending` / `cityNpcsPending` em `WorldSites` (só os pendentes são reconferidos).
- **Testes:** `build.gradle` apaga `build/gametest/world` antes do `runGametest`; batches `sites_full_city`, `sites_city_npcs` e `sites_encounter_idle`. `WorldSitesData.copy()/copyFrom()` para guardar e restaurar o estado global nos testes.
- **Medição:** o teste da Cidade inteira levou ~30 s antes e depois da escrita direta no chunk; nesse teste o tempo é dominado pela geração dos chunks novos, então o ganho da escrita direta não aparece ali.

## Fase 6A — Etapas 1 e 2 + Polimento (concluídas)
- **Etapa 1 (Catálogo Canônico & Limpeza):**
  - 4 clãs canônicos substituindo os originais (`INUMAKI=1` *Fala Amaldiçoada*, `ZENIN=2` *Projeção*, `GOJO=3` *Ilimitado*, `KAMO=4` *Manipulação de Sangue*), cada um com multiplicadores próprios e chave `.passive`.
  - 11 famílias inatas canônicas (`Origins` `0..10`: `CURSED_SPEECH`, `PROJECTION`, `LIMITLESS`, `BLOOD_MANIPULATION`, `STRAW_DOLL`, `SHRINE`, `RATIO`, `CONSTRUCTION`, `BOOGIE_WOOGIE`, `DISASTER_FLAMES`, `DISASTER_PLANTS`), com **6 ativas + 3 passivas** cada, 66 ícones de técnicas + 11 ícones de passivas (`assets/sorcerers/textures/gui/technique/` e `passive/`).
  - Famílias autorais antigas e classes `ElementTechniques` / `DiseaseTechniques` removidas; saves antigos são migrados automaticamente em `SorcererDataNbt`.
- **Etapa 2 (Progressão em Árvore, 2 Barras, Receptáculo & PvP):**
  - **`logic/TechniqueTree`:** substitui Ranks I–V nas inatas por Nível de Técnica `1..16` (1 Ponto de Técnica por nível ganho = 15 pts; 9 nós = 6 ativas + 3 passivas; Suprema no Grau 2+; respec por `100 TP`). GUI da Árvore integrada diretamente na aba **Técnicas** (`PathScreen`), com comando `/sc techtree`.
  - **2 Barras × 4 Slots (`B1/B2`):** `SorcererData.slots[8]` + `activeBar`, alternância na tecla **`H`** (`ActionPayload.SWITCH_BAR`).
  - **Origens de Receptáculo:** Receptáculo não escolhe mais clã; escolhe `VESSEL_SPECIAL_CURSE = 0` (`POOL_HUMAN`, sem Santuário) ou `VESSEL_SUKUNA = 1` (exclusivo de *Santuário*).
  - **Base PvP (`logic/CrowdControlLogic`):** Diminishing Returns de CC em jogadores (`100% → 50% → 25% → imune` na mesma categoria dentro da janela), com testes JUnit dedicados (`TechniqueTreeTest`, `CrowdControlLogicTest`).
- **10 melhorias de polimento aplicadas e validadas:**
  1. `InnateTechniques.hostile()` e `PulseEntity` respeitam `p.canHarmPlayer(other)` em PvP e ignoram jogadores em Criativo/Espectador.
  2. Passiva I real nas 11 famílias condicionada ao Nó 6 (`TechniqueTree.hasPassive(d, 0)`), incluindo `+8%` velocidade na *Projeção* e `markAttributesDirty()` ao desbloquear/resetar.
  3. HUD (`SorcererHud`) mostra 4 pontos de recarga da barra inativa (`3×3 px`) e flash de 350 ms no indicador `B1/B2`; tecla `H` (`SorcererKeys`) toca som de clique.
  4. UX em `PathScreen` (badge dourado `Árvore (+N)`, códigos curtos `A1..A6`/`P1..P3`, resumo do nó no painel esquerdo) e `OriginScreen` (`poolText(POOL_HUMAN)` para Humanos sem clã + linha `.passive` dos 4 clãs).
  5. Máscaras da árvore preservadas por família (`SorcererData.techniqueTreeMasks[11]`, `"techTreeMasks"` no NBT, sem alterar `TechniquePayload`).
  6. Calibração do Receptáculo do Sukuna (`SUKUNA_VESSEL_SEAL_DAMAGE = 1.22f`, `SUKUNA_COST_SCALE = 1.05f`, bônus `+10%` melee apenas com `d.reinforcing`).
  7. XP de Técnica/Maestria **×1,5** em golpes válidos de PvP e Sparring (`PlayerTechniques.PVP_SPARRING_XP_MULT = 1.5f`).
  8. `POOL_CURSE` expandida: `70%` comuns (`STRAW_DOLL`, `RATIO`, `CONSTRUCTION`) e `30%` raras (`DISASTER_FLAMES`, `DISASTER_PLANTS`, sem a passiva de Desastre Natural).
  9. Limpeza de campos/ganchos legados não utilizados em `SorcererData`, `OriginRules`, `PlayerSorcerer`, `ServerEvents` e `Origins`.
  10. `LangTest` 1:1 atualizado (`pt_br.json`/`en_us.json`), `BALANCEAMENTO.md` sincronizado e GameTest `OriginGameTests.innateExtensions` cobrindo PvP (`makeMockPlayer(GameType)`), CC DR e Passiva I.

## Fase 6A — Etapa 3 (concluída, sem commit)
- **Recursos por família (`logic/InnateKits`, só números/fórmulas):** Fala → marca **Eco** (máx. 3; Torça!/Morra! consomem +20%/Eco); Boogie → **Ritmo** no conjurador (máx. 3; Vibraslap consome); Chamas → marca **Calor** (máx. 5, some na água; Pira detona); Plantas → marca **Semente** (floresce em 3 s e cura o dono). Marcas reaproveitam `Marks.ECHO/FEVER/SEED` (antes sem uso).
- **Contra-jogo PvP:** voz exige linha de visão; *Durma!* acorda ao sofrer dano (`InnateTechniques.wake` em `OriginRules.afterDamage`); *Morra!* deixa a voz rouca 2 s; Erupção/Meteoro/Raízes são **zonas de aviso** (`Zones.ERUPTION/METEOR/SPROUT`, só agem em `onZoneEnd`); Muralha de Madeira rompe controle com lentidão própria; Troca Cruzada vira a câmera do jogador atingido.
- **Estado só em memória** em `SorcererData`: `sleepUntil`, `bwRhythm`, `bwRhythmUntil` (sem NBT/rede). Tabela completa em `BALANCEAMENTO.md` (seção Etapa 3); lang pt_br/en_us das 24 descrições atualizada + `message.sorcerers.bw_rhythm`.
- Testes: `InnateKitsTest` e GameTest `OriginGameTests.innatePvpKits`; `ElementGameTests.newFamiliesAbilities` e `OriginGameTests.innateBaseAbilities/innateExtensions` ajustados para Raízes/Meteoro com aviso.
- **Polimento da Etapa 3 (feito):** rótulo `xN` das marcas, círculos de aviso (`WARN_*`), 4 sinergias de Passiva I e imunidade pós-sono. Pendente (não pedido): remoção de Semente/Calor/Eco por Técnica Reversa/Barreira/Purificação, GameTest com 2 jogadores reais e medição de desempenho em arena cheia.

## Fase 6A — Etapa 4 (concluída, sem commit)
- Kits de clã em `logic/InnateKits` + `InnateTechniques` (Projeção: Quadros; Ilimitado: Infinito com drenagem de EA, Azul/Vermelho, Roxo com aviso; Sangue: vida como recurso e Sangramento). `Marks.cleanse` é chamado pelo `cleanseDebuffs` da Técnica Reversa. Detalhes em PATCH_NOTES e BALANCEAMENTO. 74/74 GameTests, JUnit verde, sem mudança de versão. **Próxima: Etapa 5** (Boneco de Palha, Santuário, Proporção, Construção).

## Fase 6B — Ilimitado físico (concluído, checkpoint)
- **Azul, Vermelho e Vazio Roxo viraram entidades** (`BlueOrbEntity`, `RedOrbEntity`, `HollowPurpleEntity`, base `LimitlessOrbs`), com números em `logic/LimitlessOrbLogic` e `logic/HollowPurpleLogic` (+ JUnit) e renderers procedurais em camadas em `client/vfx/` (Blue/Red/HollowPurpleRenderer, usando as primitivas package-private do `VfxRenderer`).
- **Azul:** 80 ticks no ponto da mira, puxa num raio de 10, esmaga e marca no núcleo, implode no fim. **Vermelho:** 15 ticks de carga na mão, disparo a 2,4 blocos/tick, repulsão com dano extra na parede, consome a marca (×1,4). **Roxo:** 30 ticks de carga, 100 de voo, túnel de raio 3 e pulsos de 1,0 × dano.
- **Destruição de blocos** (`HollowPurpleEntity.carve`, também usada pelo Vermelho): `setBlock(AIR, 2)` sem drop, casca frontal, `MutableBlockPos` único, pula ar/indestrutíveis, teto 256/tick e nunca quebra dentro da Escola Jujutsu/Pista (`SiteLayout.insideInstitute`).
- Testes: `HollowPurpleLogicTest`, `LimitlessOrbLogicTest`, `gametest/LimitlessGameTests` (túnel, proteção da Escola, dano do Roxo, puxão/implosão do Azul, marca e parede do Vermelho). Sem mudança de `FORMAT_VERSION`/`PROTOCOL_VERSION` (entidades novas usam o pacote vanilla de entidade).
- **Próximo (fechamento da 6B):** limpeza (`Zones.PURPLE`, `WARN_PURPLE`, entradas do Ilimitado em `TechVisuals`), gametest intermitente da Escola, roteiro de teste no `runClient`; depois levar o padrão de entidade física a Fuga, Meteoro, Supernova e Azul Máximo.

## Fase 6B — Etapa 4 e polimentos de impacto (concluídos, sem commit)
- **Técnicas migradas:** durante uma técnica inata, `player/Vfx` abre um contexto (família + habilidade). Todo efeito genérico (impacto, pulso) vira `VfxPayload.TECH_HIT` no estilo da família (onda, estilhaço, implosão do Azul, explosão, marca, corte em arco do Santuário/Proporção), e a 1ª posição da conjuração recebe o modelo GeckoLib da habilidade (`logic/TechVisuals`, 53 das 66 habilidades; `GeoFxEntity` por 14 ou 30 ticks). Os 60 efeitos antigos do `FxPayload` ganharam camada própria no cliente (`VfxRenderer.fromFx`); a partícula vanilla do `InnateFx` caiu para ~40% (detalhe). Os avisos de área viraram anéis aditivos que se fecham com easing.
- **Impacto:** hitstop disparado pelo VFX (pesado 60 ms, fim de combo 70, Kokusen 140) também para quem assiste; Kokusen com quadro negativo (branco com veios pretos) antes do preto e vermelho; recuo direcional (`AnimTiming.hitFrom`: frente/trás, esquerda, direita); rastro do soco (fita de 8 amostras na mão do jab/gancho/pesado/finalizador/carga) e brilho crescente com partículas sugadas durante a carga; rachaduras no chão (decalque 3,2 s) em pesado, Kokusen, Divergente, Domínio e técnicas de alto impacto; "distorção" de calor (anéis claros/escuros ondulando, imitação sem shader) no Kokusen, Domínio e ondas grandes; linhas de velocidade na HUD na esquiva; aura que pisca e incha ao levar dano.
- **Domínio:** câmera orbita o próprio jogador por 1,4 s (`DomainCinematic` + `CameraCinematicMixin`, mão escondida) e a barreira se fecha em casca 3D. Desligado com "reduzir movimento". A câmera não desvia de paredes.
- **Opções e teste:** "Intensidade dos efeitos" (baixa/média/alta) nas configurações do cliente; `/scvfx <efeito> [família]`, `/scvfx tecnica <id>`, `/scvfx camera` e `/scanim <animação>` (só cliente).
- Testes: `TechVisualsTest`, `AnimTimingTest.directionalRecoil`, GameTest `innateTechniqueSendsFamilyVfxAndModel`. `PROTOCOL_VERSION` segue 31 (TECH_HIT é um valor novo no mesmo `VfxPayload` ainda não publicado).

## Fase 6B — Etapa 3: polimento com o padrão de VFX (concluído, sem commit)
- **Padrão obrigatório de VFX** (regra do Yoshi, vale para tudo daqui em diante): núcleo aditivo + aura com malha 3D/rotação procedural + impacto (anel em easeOutExpo, raios com jitter por tick, partículas próprias com fade); sem interpolação linear; alto impacto com tremor por distância, FOV dinâmico e som em camadas; VFX no tick de impacto da animação. Vanilla só como detalhe.
- **Rede:** `net/VfxPayload` (S2C dedicado: tipo, família, atraso em ticks, posição, direção, escala) enviado por `player/Vfx` a quem está a até 64 blocos. Tipos: selo, conjurar, golpe pesado, Kokusen, Punho Divergente (2 estágios), Domínio, esquiva, vitória, fim de combo.
- **Cliente:** `client/vfx/VfxRenderer` (pools fixos de 48 efeitos e 384 partículas, malhas esfera/anel/cilindro torcido/cone/raio, duas passadas SOFT e ADDITIVE de `VfxRenderTypes`), `VfxFeel` (tremor, FOV via `GameRendererFovMixin`, som principal + grave), `logic/Easing`.
- **Animações (`logic/AnimTiming`, gerador `tools/gen_player_anims.py`):** 26 animações: selo próprio de cada uma das 11 famílias, recuo ao levar Kokusen/golpe pesado, esquiva, socos do combo (jab esquerdo/direito, gancho, pesado, finalizador), vitória (chefe Portador de Dedo e Sparring) e laços de guarda > Técnica Reversa > meditação. Selo, conjurar, carga, Domínio, Reversa e meditação aparecem em primeira pessoa.
- **Auras:** partículas por família (brasas nas Chamas, pétalas nas Plantas, faíscas no Infinito, gotas no Sangue, energia no resto); com EA zerada a casca some e sobra fumaça. Concentração ganha coluna + anel; Técnica Reversa, núcleo verde no peito com anéis. Flags novas `CONCENTRATE` (bit 6) e `RCT` (bit 7).
- Testes: `EasingTest`, `AnimTimingTest` (JSON do PAL bate com durações e frames de impacto), GameTest `dodgeSendsVfxAndStateFlags`. `PROTOCOL_VERSION` segue 31. **Pendente:** as técnicas antigas ainda usam partículas vanilla como efeito principal; migram por família na Etapa 4.

## Fase 6B — Etapa 3: animações do jogador e auras (concluída, sem commit)
- **Dependência nova:** Player Animation Library `1.1.6+mc.1.21.1` (repo `https://repo.redlance.org/public`, `pal_version` no `gradle.properties`, `depends` `player_animation_library` no `fabric.mod.json`). O jogador precisa instalar PAL e GeckoLib.
- **Camada PAL por jogador (`client/SorcererAnimations`, prioridade 1600):** `AnimPayload` (S2C, id da entidade + anim) enviado por `player/PlayerAnims` ao próprio jogador e a quem o vê, no máximo 1 a cada 5 ticks (Domínio passa). Gatilhos: técnica comum → `cast`; inata → `seal`; Punho Divergente e ataque forte → `charge`; Expansão de Domínio → `domain`. Bloqueio segue a flag `BLOCK` e fica em laço (`block`), retomado se outra animação terminar.
- **Animações** em `assets/sorcerers/player_animations/sorcerers.animation.json` (formato Bedrock/GeckoLib, rotação em graus na convenção do ModelPart). Ajustes finos ou golpes longos podem ser refeitos no Blockbench.
- **Conflito resolvido:** o `HumanoidModelMixin` (guarda) não mexe nos braços enquanto a camada PAL estiver ativa; sem PAL tocando ele continua como reserva.
- **Auras:** `AuraPayload` (família inata, clã, faixa de EA 0..4) só quando muda e ao começar a rastrear. Cor: Maldição roxa > Grau 4 vermelho > cor da técnica inata > cor do clã > azul. Força 45%..100% pela EA e pulso de 450 ms ao ligar o reforço (desligado com reduzir movimento).
- Testes: `AuraTierTest`, GameTest `bodyAnimRateLimitAndAuraSync`. **`PROTOCOL_VERSION` segue 31** (mesmo lote não publicado das recargas do alvo). Não coberto por teste: a reprodução visual no cliente (conferir no `runClient`).

## Fase 6B — Etapa 2: HUD de combate, Clãs e Árvore (concluída, sem commit)
- Decisão do Yoshi: **sem oωo-lib**; tudo no kit próprio `client/gui` (Ui, FlatButton). Etapa 1 (GeckoLib 4.8.4, `sounds.json`, Sfx, tremor `CameraShakeMixin`) já existia no working tree.
- **HUD (`SorcererHud`):** barra de EA com segmentos de 10%, rastro claro do trecho gasto e moldura que pisca ao gastar; segundos de recarga no centro de cada talismã (décimos abaixo de 10 s, texto em cache por slot); contorno branco no slot cuja tecla está pressionada; **barra de Maestria** (nível 1..16 da técnica inata + progresso na cor da família, pisca ao subir) ao lado do indicador B1/B2.
- **Tela de Clãs (`ClanScreen`, botão "Clãs" no cabeçalho da Ficha):** 4 cartas com entrada escalonada, emblema, técnica herdada, bônus, lore (`clan.sorcerers.<clã>.lore`) e selo "SEU CLÃ"; tooltip com a descrição completa. Só leitura.
- **Emblemas 32×32** gerados por `tools/gen_clan_emblems.py` em `textures/gui/clan/<clã>.png` (desenho original; trocar o PNG para arte à mão). `ClanEmblemsTest` confere os 4.
- **Árvore da Técnica (`PathScreen`):** ligações em 3 estados (liberada com faísca correndo, disponível tracejada pulsando em direção ao filho, bloqueada apagada), halo nos nós aprendidos, tooltips com tipo/código do nó e linha de efeito além de custo, recarga, dano e descrição.
- **Polimento + HUD nova (mesmo dia):** `ClientConfig` (`config/sorcerers-client.json`: estilo e escala da HUD, tremor %, partículas %, vinheta, flash, alerta de EA baixa) + `ClientSettingsScreen` (botão "Opções" na Ficha) + comando de cliente **`/schud`** (alterna; `/schud atual`, `/schud nova`, `/schud opcoes`). **Estilo novo (padrão):** carimbo hanko com nível e Grau, barras de pincel em tinta com kanji 体/呪/気/経, slots em placa de tinta com contorno branco e corte na cor da técnica; o estilo atual continua intacto. Tremor virou pool de 4 somados com duração pela intensidade; `burst/ring/shockRing` respeitam a densidade. Alerta de EA baixa (<20%), brilho de slot pronto, Árvore com "Libera: …", respec com 2º clique e cadeado/+ nos nós; cartas de Clã com atributos iniciais; emblema na tela de criação.
- **Feedback do Yoshi (07/12):** descrição das origens na criação com rolagem (roda do mouse + barra, `OriginScreen`); barra de Maestria movida para uma linha acima dos slots com a largura da fileira (antes saía da tela) e teclas longas abreviadas nos talismãs ("Left Alt" → "LAlt"); botões Clãs/Opções saíram do cabeçalho da Ficha para a coluna esquerda; vida verde também no estilo novo, rastro vermelho escuro, espera de 120 ms só no dano novo e queda mínima de 8%/tick. `HudStyle` leva o estilo de tinta à caixa de missões, aos banners RPG e ao banner do Domínio (estilo atual inalterado).
- **Polimento 2 (14 itens):** `ClientImpact` (hitstop visual congelando o partialTick das entidades via `LevelRendererHitstopMixin`, 60–140 ms por estilo de dano; tabela de tremor leve/forte/técnica/Domínio; marcador de acerto "X" na mira; quadro preto-vermelho + 黒閃 no Kokusen), disparado em `DamageNumbers.add`. Barra dos mobs e do lock-on em tinta; rastro escuro também na EA e na Estamina; bloco esquerdo da HUD desenhado em lote (`drawManaged`, um flush) e com fade a 35% fora de combate; Opções sem desfoque (a HUD real serve de prévia) + hitstop, auto-ocultar, modo daltônico (Okabe-Ito) e reduzir movimento; `Ui.screenFrame` com contorno de mangá no estilo novo; comparação ao trocar técnica de slot; prévia do clã sob o mouse no gráfico da criação.
- Sem mudança de `FORMAT_VERSION`/`PROTOCOL_VERSION`. O mixin de hitstop só roda no cliente (GameTests não o cobrem). **Pendente:** conferir no `runClient`; Etapas 3 (animações PAL/auras) e 4 (VFX por família).

- **Rápidas e médias (só cliente):** `CombatExtras` (HUD + ticks + eventos): nome da técnica (kanji + nome) ~1 s ao lançar, detectado pelo salto da recarga; contador de combo grande em tinta (tremor por golpe, dourado em 5, vermelho em 10) no estilo novo; seta vermelha na borda apontando para os avisos de golpe carregado do `InnateFx` (faixa vermelha se estiver dentro); dica "use [tecla] para a Técnica Reversa" com vida < 30% (some depois de 3 vezes, contador em `sorcerers-client.json`); cinemática do Domínio próprio (1,3 s em 3ª pessoa frontal + faixas de cinema + nome com corte diagonal; respeita reduzir movimento); resumo da luta (dano, maior golpe, Kokusen, duração) 6 s após o último golpe; tela de morte em mangá (faixas, retícula, carimbo 死, 6 falas de mentor originais). Codex de Maldições (`CodexStore`/`CodexScreen`, botão na Ficha): abates por espécie, maior Grau e lore, salvo em `config/sorcerers-codex.json` (sem mexer no FORMAT_VERSION; vale por instalação). Treino guiado `/sctreino 1|2|3|parar` no Boneco com notas S/A/B/C e recorde no Codex. Depois: recargas do alvo travado (`TargetCooldownPayload` S2C enviado só quando muda; ação `LOCK_TARGET`; jogadores mostram os 4 slots ativos, maldições o golpe especial 技 e o Domínio 領, Sparring o golpe assinatura) e TP na primeira conclusão de cada treino (`TrainingRewards`, ação `TRAINING_DONE`, validado perto de Boneco golpeado nos últimos 5 s; bits 13–15 de `storyFlags`, sem mudar FORMAT_VERSION). **`PROTOCOL_VERSION` 30 → 31.**

## Fase 6A — Etapa 5 (concluída, sem commit) — **Fase 6A fechada**
- Kits de Boneco de Palha (Pregos), Santuário (Clivar/Investida/Fuga com aviso), Proporção (Ponto 7:3 crítico) e Construção (flanco, Estrepes, Perfurador) em `InnateKits`/`InnateTechniques`. 75/75 GameTests, JUnit verde. **Próxima: polimentos da 6A e Fase 6B.**

## Fase 6A — polimentos finais (concluídos, sem commit)
- Tabela de dano (`PvpBalanceTest`), Barreira Simples limpa marcas/sono, Corpo Restringido imune a marcas, chips de marcas no lock-on, contador de recurso nos selos do HUD e linha de recurso na Árvore da Técnica. 75/75 GameTests, JUnit verde, sem mudança de `FORMAT_VERSION`/`PROTOCOL_VERSION`. **Pendentes para a 6B:** GameTest com 2 jogadores reais, medição de desempenho em arena cheia, testes manuais no `runClient`, balanceamento fino, padronização do lang.
