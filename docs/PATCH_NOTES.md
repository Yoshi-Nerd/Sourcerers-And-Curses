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
