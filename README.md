# Sorcerers and Curses

Mod RPG para Minecraft 1.21.1 (Fabric, Java 21, mapeamentos Mojang) inspirado em Jujutsu Kaisen.
Documento de design: https://claude.ai/artifact/BTcKqdRKdyEQkHntsQHcwe

## Estado atual (08/12/2026)

Checkpoint detalhado e pendências em [docs/ESTADO_ATUAL.md](docs/ESTADO_ATUAL.md). Resumo por fase:

| Fase | Estado |
|---|---|
| 0–3 | Concluídas: energia, atributos, combate, raças, clãs, classes e técnicas inatas |
| 4 / 4.5 | Concluídas: Capítulo 1, Mission Board, Karma/Fama, graus em hostis, Escola Jujutsu e Cidade Moderna |
| 5 | Concluída: Capítulos 2 e 3, Cidade 256×256, Facção Renegada, Arsenal em Ienes, Sparring, Cortina |
| 6A | Concluída: 4 clãs e 11 famílias canônicas, Árvore da Técnica, 2 barras, kits PvP |
| 6B | Concluída: HUD de combate, animações PAL, VFX em camadas, Ilimitado físico, técnicas máximas |
| 10 (+6.5) | Concluída: 5 árvores × 16 nós, Barreira Simples, Técnica Reversa, Domínio, Votos |
| Asset Producer | Pronto: `tools/asset_producer` (texturas e modelos GeckoLib) |
| SFX Producer | Pronto: `tools/sfx_producer` (sons sintetizados `.ogg`) |
| Preparação da 1.0 / Fase Final — Etapa 1 | Concluída, aguardando integração na `main`: 4 dificuldades + Permadeath, Talismã da Fortuna, nível recomendado, chefes rebalanceados, spawn ×1,4, 13 conquistas |
| 11 (questline das maldições) | Pausada |

Testes: JUnit verde e 102/102 GameTests. As seções abaixo são o histórico das primeiras fases; algumas partes (clãs autorais, famílias antigas) foram substituídas na 6A.

## Histórico das fases

**Fase 0 (base)**
- Projeto Fabric com fontes separadas de cliente e servidor (`src/main`, `src/client`).
- Attachment `SorcererData` (Fabric Data Attachment API): nível, XP, pontos, TP, 6 atributos, raça, clã, classe, grau, flags de história (bits de um `long`), energia e Ímpeto. Persistente e copiado na morte.
- Três payloads: `ActionPayload` (C2S, 2 bytes), `SheetPayload` e `EnergyPayload` (S2C), com versão de protocolo.
- Comandos de debug `/sc` (operador).

**Fase 1 (energia e atributos)**
- Energia amaldiçoada em ponto fixo, regeneração 2%/s fora de combate e 0,5%/s em combate, bônus de CTL.
- Concentração (segurar G): para o jogador e regenera 4×; dano recebido interrompe.
- Reforço corporal (R): drena 1%/s, +15% dano físico, −10% dano recebido.
- Ímpeto 0–100: sobe ao bater e apanhar, cai fora de combate (consumo pelas técnicas entra na Fase 2).
- Sobrecarga: gastar mais de 80% da reserva em 10 s trava a técnica inata por 15 s e corta a regeneração pela metade por 10 s.
- Atributos com retorno decrescente aplicados como modificadores vanilla (vida, armadura, dano, velocidade...).
- Curva de XP pré-calculada, 3 pontos por nível, +2 por promoção de grau, compra de pontos com TP (100 + 20 × comprados).
- Ficha do Feiticeiro (K) e HUD básico: barra de EA com marca de 80%, anel de Ímpeto na mira, nível e grau.

**Fase 2 (fundamentos e combate)**
- Slots de técnica no canto inferior direito: `R` reforço, `Alt` esquiva, `Z X C V` técnicas. Recarga em varredura radial, custo em EA e maestria (numeral + barrinha dourada).
- **Pulso** (`Z`): projétil curto de EA bruta (~16 blocos), 8 EA, recarga 0,6 s. Dano 5 + 0,3 × CTL + 0,05 × RSV.
- **Esquiva Amaldiçoada** (`Alt`): dash na direção das teclas de movimento (parado = para trás), 4 ticks de invulnerabilidade, recarga 1,5 s, distância cresce com AGI. Funciona mesmo sem a EA desperta.
- **Impacto Ressonante**: golpe corpo a corpo (barra de ataque cheia) até 3 ticks depois de *ligar* o reforço = crítico de 2,5× e devolve 10% da EA. A janela cresce com CTL + PER (máx. 6). Três seguidos dão **Foco** por 20 s (janela +2).
- **Punho Divergente** (`X`, recompensa do Capítulo 1; por enquanto `/sc learn divergent_fist`): 15 EA, prepara o próximo soco; 6 ticks depois chega um segundo impacto de energia (80% do dano de ataque). Com Impacto Ressonante no mesmo soco, o segundo impacto também ressoa.
- **Maestria I a V** por técnica, ganha só acertando alvos hostis: +5% de potência por nível, III = custo −10%, V = recarga −20%. Reforço: bônus de dano de 15% (I) a 25% (V) e dreno −10% no III. Extensões dos níveis IV e V vêm com as técnicas inatas (Fase 3).
- Ímpeto cheio agora é consumido pela próxima técnica (+30% de potência). Gastar EA com técnicas conta para a Sobrecarga.
- Percepção dá chance de crítico (1,5×) nos golpes corpo a corpo.

**Ajustes da Fase 2 (feedback do primeiro teste)**
- **Teclas que o vanilla também usa:** o X e o C já pertencem às barras de ferramentas salvas, e o botão do meio é "escolher bloco". Por isso o X não fazia nada. Agora os slots, o bloqueio e o lock-on leem a tecla configurada direto, e continuam remapeáveis.
- Apertar uma técnica que ainda não dá para usar mostra o motivo na barra de ação: não aprendida, EA não desperta ou energia insuficiente.
- **Indicador do Punho Divergente:** partículas azuis na mão, cantos dourados pulsando em volta da mira, tag PUNHO e borda dourada no slot.
- **Bloqueio** (segurar `B`, hoje no botão direito): braços cruzados. Bloqueia 30% + 0,6% × RES efetiva do dano de golpes de frente, com teto de 75%. Custa 3 EA por golpe, deixa 60% mais lento e impede atacar.
- **Foco** cai quando a janela do Impacto Ressonante passa sem acerto.
- **Reforço com pontos:** o reforço soma pontos temporários em FOR, RES e AGI. O total aparece como "+N" dourado na tag REFORÇO e em cada atributo da Ficha.
- **Aura do reforço:** partículas azuis claras em volta do jogador; no Grau 4 saem avermelhadas. Os outros jogadores também veem.
- **Lock-on** (botão do meio, hoje no `Tab`): trava no alvo mais perto do centro da tela, até 24 blocos. A câmera acompanha a cada quadro, o alvo brilha, e a HUD mostra o nome e a vida dele. Solta ao apertar de novo, se o alvo morrer ou passar de 32 blocos.
- **Investida:** uma esquiva para frente abre 0,5 s para um soco de ×1,75, com empurrão, estouro e anel dourado.
- **Ficha:** seção CONDIÇÕES com as condições ativas (reforço, bloqueio, foco, punho, concentração, sobrecarga, regeneração reduzida, combate). Passar o mouse mostra o que cada uma faz.
- Todos os números de maestria, bloqueio, reforço e investida estão em [docs/BALANCEAMENTO.md](docs/BALANCEAMENTO.md).

**Ajustes da Fase 2 (segundo teste)**
- **Teclas novas:** bloqueio no **botão direito** (só com mão vazia ou arma corpo a corpo, e fora de blocos/entidades interagíveis), lock-on no **Tab** (a lista de jogadores continua funcionando) e **ataque forte** no botão do meio.
- **Aura do reforço** agora é uma camada de energia em volta do corpo todo (azul clara; vermelha no Grau 4), visível para todos.
- **O reforço não aumenta mais a vida máxima.** Os pontos de RES continuam valendo para o resto.
- A barra branca de vida cai mais rápido.
- **Estamina:** barra abaixo da EA. Socos (mais dano = mais custo), esquiva, bloqueio e ataque forte gastam; regenera quando você para de gastar. Sem estamina, o soco sai fraco (×0,6). Zerar bloqueando **quebra a guarda**: atordoa e só deixa bloquear de novo com a barra cheia.
- **Números de dano** flutuantes em vermelho; crítico e ressonância maiores, a ressonância em dourado.
- **Impacto Ressonante** como supergolpe: clarão, anéis de choque, faíscas pretas e vermelhas, tremor de câmera só para quem bate e um breve hit-stop.
- **Aparada:** golpe corpo a corpo recebido nos primeiros 4 ticks do bloqueio é anulado; o atacante fica 1,5 s sem guarda e o próximo golpe seu nele sai ×1,5.
- **Ataque forte** (botão do meio): 0,5 s de preparação com anel na mira, ×1,8 de dano, mais estamina.
- **Combos:** sequências de golpes leves (L) e fortes (F): Ruptura (L L F), Martelo Duplo (L F F), Fluxo Contínuo (F L L) e Ascensão (L L L F). Com a mira travada, a HUD mostra a sequência e o nome do combo.
- Fórmulas de estamina, aparada, ataque forte e combos em [docs/BALANCEAMENTO.md](docs/BALANCEAMENTO.md).

**Fase 3 (origens, classes e técnicas inatas)**
- **Criação do personagem:** na primeira entrada abre a tela de origem (raça + clã). A escolha é permanente; a técnica inata vem do clã ou, sem clã, é sorteada (comuns 70%, raras 30%).
- **4 raças:** Humano (+1 ponto a cada 10 níveis, pode ter clã), Corpo Restringido (sem EA, +40% FOR/RES/AGI efetivos, qualquer ferramenta), Receptáculo (+25% de reserva, +20% de dano abaixo de 30% de vida, Sobrecarga 50% maior) e Maldição Desperta (regenera vida gastando EA, recupera EA ao abater, +1 invocação).
- **4 clãs + sem clã:** Shiraito (Fios Cinzentos, controle +10%), Hibana (Chama Votiva, área ignora 15% de resistência), Kurogane (Sementes de Ferro, +10% físico com reforço), Narukami (Sino Fúnebre, silêncio +0,5 s e ouve maldições concentrando). Sem clã: +3 pontos e acesso às raras Espelho Partido e Maré de Cinzas; o **Dado do Destino** sorteia de novo.
- **6 técnicas inatas** de 5 habilidades, **descobertas** pela maestria da família: I, II e III liberam as 3 base, IV a extensão e V + Grau 2 a extensão final (mensagem, flash e slot automático). Escolha quais vão nos slots `Z X C V` na tela **Técnicas e Classe** (`J`).
- **Aba Técnicas:** lista agrupada (Fundamentos / Técnica inata) com ícones, detalhe com custo, recarga e **dano médio** (por pulso e por segundo nas zonas; efeito principal nas técnicas sem dano), maestria da inata com os 5 marcos e a faixa dos 4 slots. Os mesmos ícones aparecem na HUD.
- **Árvore de classe:** 1 ponto de classe a cada 5 níveis depois da escolha da classe; 8 nós por classe (tronco + 2 ramos com ápice) na sub-aba **Árvore** da aba Classe. Tabela em `docs/BALANCEAMENTO.md`.
- **Clãs dão atributos** na criação (Shiraito CTL/PER, Hibana RSV/CTL, Kurogane FOR/RES, Narukami PER); o gráfico da criação mostra raça + clã.
- **Itens de admin** (operador 2+): Pergaminho das Técnicas (troca a inata) e Selo do Renascimento (refaz o personagem sem reiniciar o mundo).
- Ficha: botões **+1, +10 e +100** (aplica o que houver de pontos).
- **6 classes** no nível 10 (Combate, Atirador, Barreira, Curandeiro, Invocador, Mestre de Ferramentas), com 2 especializações cada no nível 40.
- **Invocador:** maldições abatidas podem ser domadas (35%), seguem o dono e atacam o alvo dele. Até 3 (Legião 5, Maldição Desperta +1).
- **5 ferramentas amaldiçoadas** (Katana, Corrente, Leque de Guerra, Cajado, Lança Invertida) com efeitos próprios e grau mínimo; o Mestre de Ferramentas e o Corpo Restringido ignoram o grau. Ficam na aba criativa "Sorcerers and Curses".
- Todos os números estão em [docs/BALANCEAMENTO.md](docs/BALANCEAMENTO.md).

**Feedback v3 (maldições, famílias novas e passivos)**
- **Barra de XP** à esquerda da hotbar: nível, barra e quanto falta para o próximo.
- **Maldições:** sem barra de fome (não precisam comer), imunes a veneno e wither, reforço sem custo de EA mas a 60% da força.
- **Origens** no lugar dos clãs para a Maldição Desperta: Tufão, Trovoada, Nevasca, Vulcão, Terremoto e Floresta (cada uma com atributos, passivo e técnica elemental obrigatória), Peste e Sem origem. Sem origem há 5% de nascer **Maldição da Humanidade**: Forma Mutável e reforço inteiro.
- **7 famílias novas** (13 no total): Vento Uivante, Trovão Carmesim, Geada Perpétua, Pedra Ancestral, Raízes Famintas (elementais, só por origem), Forma Mutável (só a Maldição da Humanidade; inclui o **Braço-Lâmina**, que transforma a mão numa lâmina) e Troca (rara: trocar de lugar, Pedra de Troca arremessada e a passiva **Fuga Instintiva** com recarga de 60 s).
- **Passivos:** todas as 13 famílias têm um passivo próprio, mostrado na aba Técnicas com ícone, nome, descrição e o rótulo "Passivo" (não sobem de nível).
- **Diversidade:** Cinzas Cortantes virou Investida de Cinzas e o Dobre Duplo agora ressoa os Ecos; tabelas em [docs/BALANCEAMENTO.md](docs/BALANCEAMENTO.md).
- Ícones 16×16 novos (35 habilidades, 13 passivos e 2 itens) gerados por `tools/gen_technique_icons.py`.
- Comandos: `/sc origin awakened_curse <origem>` e `/sc origin awakened_curse humanity`.

**Feedback v4 (tipos de maldição, XP por abate e Boneco de Treino)**
- **3 tipos de maldição** no lugar das 8 origens: **Desastre Natural** (técnica só elemental: Vento, Raio, Gelo, Chama Votiva, Pedra ou Raízes; passivo Calamidade +10% de dano em área; o elemento sorteado dá o bônus do antigo "Tufão/Vulcão/..."), **Doença** (técnica só de doença; passivo Portador, golpes envenenam 3 s) e **Sem tipo** (+3 pontos livres, técnica entre as que não são elementais nem de doença, passivo Voracidade 12% de EA ao abater, 5% de Maldição da Humanidade). O Dado do Destino sorteia dentro do pool do tipo. Saves antigos migram sozinhos (formato 6).
- **2 famílias de doença novas** (15 no total): **Miasma Venenoso** (Cuspe Tóxico, Nuvem de Miasma, Sangue Ácido, Estouro de Veneno, Pântano Pútrido; passivo Glândulas de Veneno) e **Febre Contagiosa** (Toque Febril, Contágio, Delírio, Podridão, Epidemia; passivo Contágio Latente).
- **Troca** só sai para feiticeiros humanos (Humano e Receptáculo sem clã); maldições nunca a tiram.
- **Maldição já nasce com a energia desbloqueada e cheia.** Maldições ainda **não fazem missões de história**: a questline delas está no [roadmap](docs/ROADMAP.md).
- **XP por abate:** eliminar qualquer mob hostil (corpo a corpo, técnica, pulso ou invocação sua) dá XP de personagem: máx(3, vida máx ÷ 2,5), teto 60; chefes ×3 (teto 300). O mob some numa **fumaça de exorcismo** (fumaça escura subindo e brilho roxo se desfazendo).
- **Barra de XP animada:** enche suave com brilho na ponta, "+N XP" sobe e some logo acima (ganhos em até 1 s se somam) e, ao subir de nível, a barra enche até o fim, pisca e o número do nível pulsa.
- **Boneco de Treino** (ovo na aba criativa ou `/sc dummy`): espantalho de palha que não anda, não ataca, não é empurrado e nunca morre. Mostra números de dano e um painel com último golpe, maior golpe, total e DPS dos últimos 5 s. Clique direito zera, agachado + clique direito remove. Recebe técnicas e efeitos, mas não dá XP nem maestria.
- Comandos novos: `/sc origin awakened_curse <none|disaster|disease|humanity>`, `/sc dummy` e `/sc story`.
- **Morte não reseta o personagem:** a ficha inteira (raça, clã/tipo, técnica, flags, nível, XP, pontos, atributos, classe, árvore, slots e maestrias) passa para o jogador que renasce e volta do End; só o estado de combate zera e a energia volta cheia.
- **Escolha de raça e clã é permanente** desde a primeira confirmação, com ou sem a energia desperta; só o Selo do Renascimento e `/sc origin reset` refazem.

**Fase 4 (missões do modo história, Capítulo 1)**
- **Capítulo 1 "O Despertar"**, 9 missões que começam sozinhas depois da criação do personagem: consumir o **Dedo Amaldiçoado** (libera a energia), treino com a Mentora Kaede (bloqueio e reforço; ensina o Punho Divergente), avaliação do Diretor Hasegawa (técnicas), exorcismo no prédio marcado, o chefe do Centro de Detenção e a **promoção a Grau 3**.
- **Diário de Missões** (tecla `N`) e o objetivo atual no canto superior direito do HUD.
- NPCs de missão aparecem perto do jogador quando o objetivo pede; clique direito para conversar.
- Maldições continuam fora da história. Lista completa e arquivos em [docs/PATCH_NOTES.md](docs/PATCH_NOTES.md).

**Fase 4.5 (Mission Board, Karma/Fama, Graus em Hostis, Instituto e Cidade Moderna)**
- **Mission Board:** sub-aba em Missões (`N`) e mural físico no pátio do Instituto (`sorcerers:mission_board`), com 3 missões diárias (Exorcismo, Caçada com elite e modificadores, Purificação e Treino), timer até o amanhecer, reinício por 2 diamantes, trocas, XP/TP/Fama e loot tables por grau. Liberado também para Maldição Desperta.
- **Karma (0–100) e Reconhecimento (Fama):** 5 faixas de Karma para feiticeiros com benefícios leves e aviso `+N/−N Karma` na barra de ação; 6 ranques de Fama com benefícios reais (*Conhecido* = 2 trocas grátis/dia; *Renomado* = +10% TP no Board).
- **Grau em criaturas hostis e custo de Controle:** mobs hostis nascem entre Grau 4 e Grau 1 (Especial para chefes), escalando atributos/XP, com exibição no Lock-on e aura sutil nos raros (Grau 2/1/Especial). O desconto antigo de até 45% do Controle foi removido e o custo de técnicas agora escala mais com o dano e CTL.
- **Instituto dos Feiticeiros e Bioma Cidade Moderna (`sorcerers:cursed_city`):** escola tradicional construída automaticamente em uma planície como spawn inicial do mundo, zona segura (sem spawn natural de hostis e proteção contra explosões), NPCs de história fixos com skins originais e **Talismã de Retorno** (`sorcerers:return_talisman`). Bioma urbano compacto (~7×7 chunks) construído em lotes com avenidas, semáforos, carros, metrô, janelas acesas à noite, Edifício do Relógio e arranha-céus (com térreos iluminados e spawn interno de missões), integrado às missões urbanas do Capítulo 1, com títulos de região e direção cardeal + distância no HUD.
- **Polimento pré-Fase 5:** 6 receitas Survival + Ferramentas Amaldiçoadas no loot do Mission Board (`grade_1..5`), **tela de diálogo RPG ao interagir com NPCs** (retrato 3D ao vivo com nome abaixo à esquerda), marcador `!` dourado nos NPCs + feixe nas áreas marcadas + seta relativa no HUD, Boss Bars com modificadores visíveis, TP e drops bônus para mobs Grau 2/1, canalização visual no Talismã de Retorno, regeneração ×2 + camas no Instituto, avisos de nível 10/40 e Árvore de Classe, tooltips de itens, anti-farm de Mob Spawner (25% XP, 0 Karma) e aba própria com 10 conquistas (Advancements).

**Fase 10 + 6 (Parte 1 — Árvores de Habilidades Completas)**
- **5 árvores × 16 nós (80 nós no total):** **Controle e Leitura** (nova), **Foco**, **Auras**, **Energia Reversa** e **Domínio & Barreiras**, na 5ª aba **Árvores** com navegação estilo constelação (pan por arraste, scroll e painel lateral de inspeção com botão *Aprender/Evoluir*).
- **7 novas habilidades ativas + Punho Divergente na árvore:** *Impacto Sísmico*, *Avanço Rompedor*, *Punho Vampírico*, *Passo Fantasma*, *Rajada de Golpes*, *Postura de Contra-Golpe* e *Pulso Sensorial* equipáveis em `Z X C V` (Corpo Restringido usa Estamina nas habilidades físicas/sensoriais), além de **11 pré-requisitos cruzados entre árvores** e **scroll por categorias** na aba **Técnicas**.
- **Leitura Vital:** habilidade da árvore *Controle e Leitura* que libera a barra de vida e o grau dos inimigos no Lock-on e exibe barra de vida 3D + grau colorido acima dos hostis próximos.
- **Moeda própria + requisitos ricos:** 1 Ponto de Habilidade a cada 5 níveis + TP nos nós avançados, com requisitos de atributo, nível, maestria e treino com Professor NPC (`SIMPLE_DOMAIN_LEARNED`, `RCT_LEARNED`, `DOMAIN_LEARNED`). Maestria I–V de Barreira Simples, Técnica Reversa e Expansão de Domínio pronta para a Parte 2 (Fase 6).

**Fase 6.5 (Completa — Barreira Simples, Técnica Reversa `F`, Expansão de Domínio `B`, 5 Votos, Arco 1 Canônico e Side-Quests)**
- **Barreira Simples (slots `Z X C V`):** anel defensivo ciano 3D no chão que reduz dano de técnicas/magia e anula acertos garantidos de Domínios, escalando com Maestria I–V e os nós de *Domínio Simples* (incluindo *Barreira Móvel*).
- **Técnica Reversa (tecla `F`):** segurar `F` converte EA em cura (ou toque único com **Fluxo Constante**, ápice Nível 65 que desativa regen de EA, amplifica cura, reduz gasto por Maestria e acelera recuperação de exaustão/recarga pós-Domínio com tag `RECUP. DOMÍNIO`); `Shift + F` dispara o **Pulso Positivo** anti-maldição.
- **Expansão de Domínio (tecla `B`):** cúpula translúcida 100% no cliente sem alterar blocos, **15 acertos garantidos**, **Choque de Domínios**, contenção de saída com efeito visual/sonoro na parede (`DOMAIN_WALL`) e imunidade de Corpo Restringido.
- **5 Votos Vinculantes (Grau 2+, máx. 2 ativos):** *Revelar a Técnica*, *Juramento de Distância*, *Pacto do Último Fôlego*, *Voto do Silêncio* (+22% físico / −25% estamina, sela inatas) e *Pacto da Barreira Aberta* (+6 raio / +20% dano no Domínio, sem contenção).
- **Capítulo 1 fiel ao 1º Arco de Jujutsu Kaisen + 11 NPCs canônicos + Diálogo Avançado + Sub-aba `Secundárias`:** Satoru Gojo, Masamichi Yaga, Atsuya Kusakabe, Shoko Ieiri, Yuki Tsukumo, Megumi Fushiguro, Nobara Kugisaki, Yuji Itadori, Maki Zenin, Toge Inumaki e Panda presentes na Escola Jujutsu com skins 64×64, diálogo interativo (`Aceitar/Entregar Side-Quest`, `Conversar`), **`!` dourado** (história) e **`!` azul** (side-quests) acima dos NPCs, e 3ª sub-aba **Secundárias** em Missões (`N`) listando todas as **10 side-quests** (3 Mestres + 7 missões pós-Capítulo 1).

**Fase 6.5 (Bloco B — Expansão de Domínio `B` e 3 Professores NPC)**
- **Expansão de Domínio (tecla `B`):** cúpula translúcida renderizada 100% no cliente (zero blocos modificados), **15 domínios originais com acerto garantido** (1 por família inata), **Choque de Domínios**, imunidade natural de **Corpo Restringido**, anel 3D da Barreira Simples no chão, talismã `B` + banner/barra no HUD e `/sc domain test <família>`.
- **3 Professores NPC fixos no Instituto:** *Mestra Ayane* (Barreira Simples), *Curandeiro Renji* (Técnica Reversa) e *Grão-Mestre Kuroda* (Expansão de Domínio) com skins 64×64 próprias, diálogos 3D e side-quests independentes para destravar as técnicas de topo nas Árvores.

## Roadmap

Detalhes em [docs/ROADMAP.md](docs/ROADMAP.md).
- **Feito:** Fases 0–6B, Fase 10 e a Etapa 1 da Fase Final.
- **Próximo:** integrar a Etapa 1 na `main`, teste manual e as próximas etapas rumo à 1.0. Fase 11 pausada; Shikigamis fora de escopo.

## Como rodar

Requisitos: Windows com PowerShell, Java 21 (o Gradle baixa o JDK do projeto se faltar), Python 3 com Pillow e numpy para as ferramentas de assets.

```powershell
.\gradlew.bat build                         # compila e roda os testes JUnit
.\gradlew.bat test -q --console=plain       # só JUnit (use --tests "..." para filtrar)
.\gradlew.bat runGametest                   # 102 GameTests em servidor de teste
.\gradlew.bat runClient                     # abre o Minecraft com o mod
.\gradlew.bat runServer                     # servidor dedicado de teste
python tools/sfx_producer/export_minecraft.py [nome] [--wav pasta]   # gera sons .ogg
python tools/asset_producer/export_minecraft.py [nome] [--check]     # gera texturas/modelos GeckoLib
```

O jar fica em `build/libs/`.

## Testando o que foi feito

1. Crie um mundo com cheats e rode `/sc unlock` (libera a barra de EA, atalho para o que o Dedo Amaldiçoado faz no Capítulo 1).
2. `R` liga o reforço, segure `G` para concentrar, `K` abre a Ficha.
3. `/sc xp add 5000`, `/sc tp add 1000` e distribua pontos na Ficha.
4. `/sc energy spend 90` dispara a Sobrecarga.
5. **Critério da Fase 0:** saia e entre de novo no mundo; `/sc info` deve mostrar os mesmos dados.
6. **Fase 2:** `/sc learn divergent_fist`, depois lute contra mobs: `Z` Pulso, `Alt` esquiva, `X` + soco para o Punho Divergente, e `R` seguido de um soco rápido para o Impacto Ressonante. Segure o botão direito para bloquear (solte e aperte na hora do golpe para aparar), `Tab` para travar no alvo, botão do meio para o ataque forte, tente os combos (L L F, L F F, F L L, L L L F), e faça `W` + `Alt` + soco para a investida. Abra a Ficha (`K`) com o reforço ligado para ver as condições e o "+N".
7. **Fase 3:** num mundo novo a tela de origem abre sozinha. Para testar rápido: `/sc origin vessel kurogane`, `/sc level set 40`, `/sc class combat`, `/sc spec 1`, `/sc mastery iron_seed 5`, `/sc grade 3`. Abra `J`, coloque as habilidades nos slots e lute contra zumbis e esqueletos. Troque com `/sc origin restricted`, `/sc class summoner` + `/sc tame`, `/sc innate broken_mirror` etc. **Critério:** as 4 raças e as 6 classes funcionam em combate contra mobs vanilla.
8. **Feedback v3:** `/sc origin awakened_curse typhoon` (ou `humanity`), `/sc mastery gale_burst 5`, `/sc grade 3`; veja a barra de XP ao lado da hotbar, a falta da barra de fome, os passivos na aba Técnicas (`J`) e teste `/sc innate exchange` com pouca vida perto de animais para a Fuga Instintiva.
9. **Critério da Fase 1:** `/sc bench 20 10` roda a lógica de 20 jogadores por 10 s e diz se ficou abaixo de 0,2 ms por tick. `/sc perf` mostra o custo real com os jogadores conectados.
10. **Fase 4:** num mundo novo, crie o personagem humano: a missão 1 começa e o Dedo Amaldiçoado vai para o inventário; segure o botão direito com ele para consumir. `N` abre o diário. Para pular etapas: `/sc quest skip`, `/sc quest start ch1_q05` (chefe), `/sc quest reset` e `/sc quest npc principal`. Rode `gradlew.bat runGametest` para o fluxo automático.
11. **Fase 4.5:** ao criar um mundo novo você nasce no pátio do **Instituto dos Feiticeiros** (zona segura, com a Mentora Kaede, Diretor Hasegawa e o mural físico do **Mission Board**). Use `/sc tp city` e `/sc tp institute` para visitar a **Metrópole Amaldiçoada** (`sorcerers:cursed_city`) e voltar, ou segure o **Talismã de Retorno** (ganho após *O Despertar*) por 3 s. Teste também `/sc board day`, `/sc karma add 25`, `/sc fame add 1500` e trave mira (`Tab`) em mobs hostis para ver o grau deles.

### Comandos `/sc`

| Comando | O que faz |
|---|---|
| `info [jogador]` | Mostra todos os dados do feiticeiro |
| `unlock` | Liga `ce_unlocked` e enche a energia |
| `xp add <n>` / `level set <n>` | XP e nível |
| `tp add <n>` / `tp institute` / `tp city` | Pontos de Treino, ou teletransporte direto para o Instituto e para a Cidade |
| `site info` | Mostra coordenadas/estado do Instituto e da Cidade + bioma atual |
| `points add <n>` | Pontos livres de atributo |
| `attr <for/res/agi/rsv/ctl/per> <n>` | Define um atributo |
| `grade <0-5>` | Grau (0 = Grau 4, 5 = Especial) |
| `flag <nome> <true/false>` | Flags de história |
| `energy fill / set <n> / spend <n>` | Energia |
| `momentum fill` | Enche o Ímpeto |
| `reset` | Volta tudo ao padrão |
| `learn <técnica>` / `forget <técnica>` | Aprende ou esquece (`divergent_fist`; fundamentos não saem) |
| `mastery <técnica> <1-5>` | Define o nível de maestria |
| `perf` / `bench <jogadores> <segundos>` | Medição de desempenho |
| `origin <raça> [clã]` / `origin reset` | Define ou apaga a origem (raças: `human`, `restricted`, `vessel`, `awakened_curse`; clãs: `shiraito`, `hibana`, `kurogane`, `narukami`; tipos da maldição: `none`, `disaster`, `disease`, ou `humanity` para a Maldição da Humanidade) |
| `class <classe>` / `spec <0-2>` | Classe (`combat`, `marksman`, `barrier`, `healer`, `summoner`, `tool_master`) e especialização, sem trava de nível |
| `innate <técnica>` | Troca a técnica inata (`grey_threads`, `votive_flame`, `iron_seeds`, `funeral_bell`, `broken_mirror`, `ash_tide`, `howling_wind`, `crimson_thunder`, `perpetual_frost`, `ancient_stone`, `hungry_roots`, `mutable_form`, `exchange`, `venom_miasma`, `contagious_fever`) |
| `tame` | Doma o monstro mais perto (8 blocos) |
| `dummy` | Coloca um Boneco de Treino no ponto mirado (até 20 blocos) |
| `quest start <ch1_q01..ch1_q09>` / `quest skip` / `quest reset` | Começa qualquer missão (ignora pré-requisito), conclui a ativa com recompensas, zera o progresso |
| `quest npc <mentor/principal>` | Coloca um NPC de missão na sua posição |
| `board reroll [0-2] / day / grade <0-5> / complete` | Troca ofertas de graça, força virada do dia, fixa grau das ofertas ou conclui a ativa do Mission Board |
| `karma set <0-100> / add <-100..100>` | Define ou altera o Karma do feiticeiro |
| `fame set <n> / add <n>` | Define ou soma pontos de Reconhecimento (Fama) |
| `tree info / points <n> / reset / unlock_mentors` | Inspeciona, adiciona pontos, reseta as Árvores de Habilidade ou libera flags de Professor NPC |
| `story` | Diz se o personagem pode fazer as missões de história (maldições: ainda não) |

## Regras de desempenho seguidas

- Nenhuma alocação no tick: laços indexados, campos primitivos, payloads de ação constantes.
- Cada jogador é processado 1 tick a cada 5, deslocado pelo id (`(tick + id) % 5`).
- Derivados recalculados só com flag dirty; modificadores vanilla com id fixo fazem o resto.
- Energia só é enviada quando muda mais de 1%, quando o estado muda, ou a cada 20 ticks se mudou pouco.
- Combate e Ímpeto por evento de dano, nunca por polling.
- HUD sem alocação por quadro: textos em cache, anel com tabela pré-calculada.
- Lógica pura em `logic/` sem dependência do Minecraft, coberta por testes JUnit.
- Técnicas numa tabela estática indexada por id; recargas e maestria em `long[]`/`int[]` no attachment.
- Pulso é uma entidade mínima (sem gravidade, 8 ticks de vida, não salva); o cliente só desenha partículas.
- Efeitos visuais por um pacote `FxPayload` (id + posição) por efeito; partículas e sons montados no cliente.
- Segundo impacto do Punho Divergente numa fila de arrays fixos; o tick custa um teste quando está vazia.
- Impacto decidido no `AttackEntityCallback` comparando ticks; o crítico entra num `@ModifyVariable` pequeno em `LivingEntity.hurt`.
- HUD dos slots sem alocação: varredura radial com um `fill` por coluna, textos de custo em cache.
- Teclas lidas pelo estado físico só uma vez por tick, com detecção de borda; pacote só na borda.
- Estado visual dos jogadores (aura, braços cruzados, punho) num pacote de 2 campos, enviado só quando muda e quando alguém começa a enxergar o jogador. O cliente guarda tudo num `Int2ByteOpenHashMap`.
- Aura e brilho do punho num laço indexado pelos jogadores do mundo, que só roda se alguém tiver flags.
- Lock-on: a busca de alvo só roda ao apertar o botão. O acompanhamento por quadro é só aritmética.
- Foco e janela do Impacto conferidos no passo de 5 ticks, sem timer próprio.
- Marcas das técnicas inatas (ligação, vela, semente, eco) e zonas no chão em arrays de tamanho fixo; zonas pulsam a cada 10 ticks, deslocadas pelo índice.
- Buscas de área com listas reaproveitadas (`getEntities(..., lista)`), sem criar listas novas por uso.
- Regras de raça, clã e classe entram por eventos (dano, morte, bloqueio, ataque); o passo de 5 ticks só confere tempos. Invocações conferidas 1 vez por segundo.
