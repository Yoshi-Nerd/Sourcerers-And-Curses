# Roadmap

O que já existe e o que vem depois, por fase. A ordem pode mudar conforme os testes.

## Feito

- **Fase 0 a 3:** energia amaldiçoada, atributos e progressão, combate (reforço, bloqueio, aparada, combos),
  origens (raças, clãs e tipos de maldição), classes e especializações, técnicas inatas com maestria e passivos,
  ferramentas amaldiçoadas, árvore de classe.
- **Feedback v3:** maldições sem fome e imunes a veneno, famílias elementais, Forma Mutável e Troca.
- **Feedback v4:** 3 tipos de maldição (Desastre Natural, Doença, Sem tipo), 2 famílias de doença, XP de
  personagem por abate com a fumaça do exorcismo, animação da barra de XP e o Boneco de Treino.
- **Fase 4:** sistema de missões e o Capítulo 1 "O Despertar" (9 missões) para Humano, Corpo Restringido e
  Receptáculo: Dedo Amaldiçoado libera `ce_unlocked`, NPCs mentora e diretor, áreas marcadas, chefe e promoção
  a Grau 3; Diário de Missões separado por capítulos (`N`) e objetivo + distância no HUD. Detalhes em [PATCH_NOTES.md](PATCH_NOTES.md).
- **Fase 4.5 (parte 1):** **Mission Board** (3 missões diárias renovadas ao amanhecer com timer, reinício por 2 diamantes, trocas, XP/TP/Fama e loot tables por grau; liberado também para Maldição Desperta), **Sistema de Karma (0–100)** com 5 faixas e benefícios na Ficha, **Reconhecimento (Fama)** com 6 ranques, **Grau em criaturas hostis** (Grau 4..1 natural, Especial reservado para bosses; exibido no Lock-on e escalando força/XP) e novo custo de técnicas com Controle (desconto de até 45% do CTL removido; redução só pela árvore de classe e maestria III).
- **Fase 4.5 (parte 2):** **Instituto dos Feiticeiros** (escola tradicional japonesa em planície, spawn inicial do mundo e NPCs fixos sem duplicação) e **Bioma Cidade Moderna** (`sorcerers:cursed_city`, distrito urbano compacto de ~7×7 chunks com avenidas, faixas, semáforos, Edifício do Relógio e arranha-céus, construído em lotes sem travar).
- **Fase 4.5 (polimento final):** Zona segura do Instituto (sem spawn natural de hostis e proteção contra explosões), **Talismã de Retorno** (`sorcerers:return_talisman`, ganho após *O Despertar*), **Mural físico do Mission Board** (`sorcerers:mission_board`) no pátio, títulos RPG ao entrar no Instituto/Cidade, direção cardeal (`N/NE/L/...`) + distância no HUD para `REACH` e `TALK`, missões urbanas do Capítulo 1 integradas à Metrópole Amaldiçoada, cidade enriquecida (carros, máquinas de venda, bancos, metrô e janelas acesas à noite), partículas sutis de aura em mobs Grau 2/1/Especial, aviso `+N/−N Karma` na barra de ação e bônus reais de Fama (2 trocas grátis em *Conhecido* e +10% TP em *Renomado*).
- **Polimento pré-Fase 5:** correção do spawn de mobs de missão nos prédios da Cidade (térreo iluminado, nunca no telhado), 6 receitas Survival + Ferramentas Amaldiçoadas no loot do Mission Board (`grade_1..5`), skins 64×64 originais para Mentora Kaede e Diretor Hasegawa, **interface de diálogo RPG com NPCs** (retrato 3D ao vivo + nome abaixo à esquerda), marcador `!` dourado nos NPCs + feixe de partículas nas âncoras + seta relativa no HUD, Boss Bars com modificadores visíveis para chefes e elites de Caçada, TP e drops extras em mobs Grau 2/1, canalização visual no Talismã de Retorno, Hub de recuperação ×2 + camas no Instituto, avisos automáticos de nível 10/40 e pontos da Árvore de Classe + tooltips de itens, anti-farm de Spawner (25% XP, 0 Karma) e árvore de 10 conquistas (Advancements) do mod.
- **Fase 10 + 6 (Parte 1 — Árvores de Habilidades Completas):** 5 árvores × 16 nós (**80 nós** no total: **Controle e Leitura**, **Foco**, **Auras**, **Energia Reversa**, **Domínio & Barreiras**), moeda própria (1 Ponto de Habilidade a cada 5 níveis + TP), **7 novas habilidades ativas** (físicas/mobilidade/contra-golpe/vampirismo/sensorial, com suporte a Estamina para Corpo Restringido), **Punho Divergente** movido para a árvore **Auras**, **11 pré-requisitos cruzados entre árvores**, **Leitura Vital** desbloqueando a barra de vida/grau no Lock-on e acima dos mobs hostis (`MobHealthOverlay`), aba **Técnicas** com scroll por categorias e tela **Árvores** estilo constelação com pan/scroll e painel lateral de inspeção.

- **Fase 6.5 (Bloco A — Barreira Simples, Técnica Reversa e Votos):** **Barreira Simples** nos slots `Z X C V` (anel ciano defensivo + *Barreira Móvel*), **Técnica Reversa** na tecla dedicada `F` (cura contínua 2 EA→1 HP, *Fluxo Constante* liga/desliga por toque único, *Corpo Imortal* auto-cura, *Purificação* + projeção em aliados, *Restauração Plena* corte de Sobrecarga e **Pulso Positivo** anti-maldição em `Shift + F` com talismã dedicado no HUD) e **Votos Vinculantes** (Grau 2+, máx. 2 ativos: *Revelar a Técnica*, *Juramento de Distância* e *Pacto do Último Fôlego*, com painel na aba Árvores, Sobrecarga ao quebrar em combate e `/sc vow`).

- **Fase 6.5 (Bloco B + Polimento + Arco 1 Canônico & Side-Quests):** **Expansão de Domínio** na tecla dedicada `B` (cúpula translúcida 100% no cliente sem alterar blocos, **15 acertos garantidos**, **Choque de Domínios**, barreira de contenção com impacto visual `DOMAIN_WALL`, imunidade de **Corpo Restringido** e proteção da **Barreira Simples** com anel 3D no chão), **Fluxo Constante** late-game (acelerando recuperação pós-Domínio com tag `RECUP. DOMÍNIO`), **5 Votos Vinculantes** (incluindo *Voto do Silêncio* e *Pacto da Barreira Aberta*), **Capítulo 1 fiel ao 1º arco de Jujutsu Kaisen** (*Dedo de Sukuna*, *Diretor Yaga*, *Roppongi com Nobara*, *Centro de Detenção com Megumi contra o Portador de Dedo*, *Yuji*, *Maki* e *Satoru Gojo*), **11 NPCs canônicos na Escola Jujutsu com skins 64×64**, **diálogo RPG interativo** com botão de side-quest/conversa, **marcador `!` azul** acima dos NPCs e **sub-aba `Secundárias`** em Missões (`N`) com **10 side-quests** (3 Mestres + 7 personagens pós-Capítulo 1).

- **Fase 5 — Bloco 1 (+1.1, 1.2):** Capítulo 2 (12 missões, duelos canônicos, Mahito com Domínio), rebalanceamento global, Arsenal da Maki com 10 armas, Ijichi e posto avançado na Cidade.
- **Fase 5 — Sugestões da revisão (concluídas):** curva de pontos revista, 5 escolhas de diálogo com Karma, Interlúdio do Arco do Junpei, placas e Mapa da Cidade (M), maldições de cenário somem, conferência por NPC, construção direta no chunk, `!` em cache e testes em mundo novo.
- **Fase 5 — Bloco 2 (concluído):** Cidade 256×256 em lotes com metrô e Centro de Detenção; Escola Abandonada (3 andares + ginásio) e arena do Túnel do Metrô com cenários de combate; Facção Renegada (Junpei + Daigo Kurogane + Mio Nezumi, 8 missões de Karma baixo); NPCs da Escola reagem às faixas extremas de Karma, Shoko recusa tratamento a Malignos, preço da Maki por Karma + Fama e 2 contratos de elite liberados pela Fama Renomado.
- **Fase 5 — Bloco 3 (concluído):** Hotfix dos botões invisíveis em `NpcDialogScreen` (Ijichi, Shoko e opção A de Karma); nova área **Pista de Corrida (Campo Atlético)** acoplada ao lado Leste da Escola Jujutsu; 4 NPCs de Kyoto (**Todo**, **Mai**, **Kamo**, **Miwa**) com skins e Sparring (*Boogie Woogie*); **Capítulo 3 — Evento de Intercâmbio de Kyoto** (10 missões, entrada 4 do Diário), consequências do desfecho do Junpei (`junpei_redeemed`/`junpei_fallen`), chefe **Hanami [Grau Especial]** com Domínio inimigo e **Promoção a Grau 1**.
- **Fase 6A — Etapas 1 e 2 (+ 10 melhorias de polimento, concluídas):** Substituição pelos 4 clãs canônicos (*Inumaki*, *Zenin*, *Gojo*, *Kamo*) e 11 famílias inatas canônicas (6 ativas + 3 passivas cada, com remoção das autorais antigas), **Árvore da Técnica** (`1..16`, 15 Pontos de Técnica) dentro da aba **Técnicas**, **2 Barras × 4 Slots (`H`)** com pontos de recarga da barra inativa no HUD, **2 origens de Receptáculo** (*Maldição Especial* vs *Sukuna* exclusivo de *Santuário*), base **PvP** (`canHarmPlayer`, Diminishing Returns em CC, XP ×1,5 em PvP/Sparring), Passiva I condicionada ao Nó 6 e preservação da árvore por família.

- **Fase 6A — Etapas 3 a 5 (concluídas):** kits PvP das 4 famílias reaproveitadas, das técnicas de clã (Projeção, Ilimitado, Manipulação de Sangue) e de Boneco de Palha, Santuário, Proporção e Construção. Shikigamis fora de escopo.
- **Fase 6B (concluída):** HUD de combate, animações PAL, VFX em camadas, Ilimitado físico, técnicas máximas, Produtor de SFX e Asset Producer (GeckoLib).
- **Fase Final — Etapa 1 (concluída, 08/12/2026):** 4 dificuldades com Permadeath, Talismã da Fortuna, tempo de campanha, nível recomendado, chefes rebalanceados, escala física FOR/AGI, spawn ×1,4 com Espíritos Amaldiçoados e 13 conquistas. Detalhes em [PATCH_NOTES.md](PATCH_NOTES.md).

## Próximo: preparação da 1.0

- Integrar a Etapa 1 na `main` (combinar `PROTOCOL_VERSION`/`FORMAT_VERSION` com o Antigravity).
- Teste manual do Yoshi e as pendências de `ESTADO_ATUAL.md` (dificuldades altas, ginásio, sons de terceiros, crash da Convergência).
- Próximas etapas da Fase Final: o Yoshi define.

## Depois: Fase 11 (pausada)

- **Fase 11 (pausada para o futuro — Questline das Maldições):**
  - ~~Capítulo próprio do arco do Junpei usando a Escola Abandonada~~ (feito: Interlúdio de 6 missões com escolha final de Karma).
  - ~~Capítulo 3 (Evento de Intercâmbio de Kyoto) e consequência do desfecho do Junpei~~ (feito: Bloco 3 da Fase 5 concluído).
  - **Maldições ainda não fazem as missões de história** (`Origins.canDoStory` devolve falso para a Maldição Desperta; `/sc story` mostra o aviso). Elas já nascem com a energia desbloqueada e cheia.
  - Questline separada para a Maldição Desperta, com capítulos próprios para cada tipo (Desastre Natural, Doença, Sem tipo) e um caminho especial para a Maldição da Humanidade.
  - Quando entrar, `canDoStory` passa a separar "história dos feiticeiros" de "história das maldições".

## Ideias em aberto

- Mais famílias por tipo de maldição.
