# Balanceamento: valores de referência

Valores atuais do código, para consulta e ajuste. As constantes ficam em
`src/main/java/com/sorcerersandcurses/logic/Techniques.java`, `EnergyLogic.java`, `Stamina.java` e `Combos.java`.
Se mudar uma constante, atualize esta página junto.

## Maestria (I a V)

A maestria só sobe com acertos úteis, em alvos hostis. O XP é acumulado:

| Nível | XP total para chegar |
|---|---|
| I | 0 |
| II | 100 |
| III | 300 |
| IV | 700 |
| V | 1500 |

**XP por acerto**

| Técnica | O que dá XP | XP |
|---|---|---|
| Reforço corporal | Soco reforçado em hostil | 1 |
| Reforço corporal | Impacto Ressonante em hostil | 10 |
| Pulso | Projétil acerta hostil | 5 |
| Esquiva Amaldiçoada | Esquiva perfeita (anula golpe de hostil), 1× por esquiva | 10 |
| Esquiva Amaldiçoada | Golpe de investida em hostil | 6 |
| Punho Divergente | Segundo impacto acerta hostil | 12 |

**Regras gerais de cada nível**

| Nível | Potência | Custo de EA | Recarga |
|---|---|---|---|
| I | ×1,00 | base | base |
| II | ×1,05 | base | base |
| III | ×1,10 | −10% | base |
| IV | ×1,15 | −10% | base |
| V | ×1,20 | −10% | −20% |

- A potência multiplica o dano do Pulso e o segundo impacto do Punho Divergente.
- O desconto de custo da maestria III vem depois do desconto do Controle (até 45%).
- Ímpeto cheio, consumido pela próxima técnica, multiplica a potência por mais ×1,3.

### Por técnica

**Reforço corporal (R)**

| Nível | Dano corpo a corpo | Pontos em FOR/RES/AGI (cada) | Total "+N" com CTL 0 | Dreno de EA |
|---|---|---|---|---|
| I | +15% | +2 | +6 | 1%/s |
| II | +17,5% | +3 | +9 | 1%/s |
| III | +20% | +4 | +12 | 0,9%/s |
| IV | +22,5% | +5 | +15 | 0,9%/s |
| V | +25% | +6 | +18 | 0,9%/s |

- Os pontos do reforço somam **+1 por atributo a cada 10 pontos efetivos de CTL** (CTL efetiva 25 = +2 em cada um).
- Os pontos entram **antes** do retorno decrescente. Com FOR 50 e +2, a FOR efetiva fica 50 + 2 × 0,6 = 51,2.
- Dano recebido −10% em qualquer nível. Enquanto o reforço está ligado, a EA não regenera.
- **O reforço não aumenta a vida máxima.** Os pontos de RES do reforço valem para armadura, bloqueio e estamina, mas a vida máxima é calculada só com a RES sem reforço.
- O "+N" dourado da HUD e da Ficha é o total (FOR + RES + AGI).

**Pulso (Z)**

| Nível | Dano (sem atributos) | Custo (CTL 0) | Recarga |
|---|---|---|---|
| I | 4,0 | 8 EA | 12 ticks (0,6 s) |
| II | 4,2 | 8 EA | 0,6 s |
| III | 4,4 | 7,2 EA | 0,6 s |
| IV | 4,6 | 7,2 EA | 0,6 s |
| V | 4,8 | 7,2 EA | 9 ticks (0,45 s) |

O dano completo é (4 + 0,1 × CTL + 0,05 × RSV) × potência.

**Esquiva Amaldiçoada (Alt)**

| Nível | Recarga | I-frames |
|---|---|---|
| I a IV | 30 ticks (1,5 s) | 4 ticks |
| V | 24 ticks (1,2 s) | 4 ticks |

- Distância: velocidade inicial 1,0 + 0,01 × AGI efetiva, até 1,5 blocos/tick.

**Punho Divergente (X)**

| Nível | Segundo impacto | Custo (CTL 0) | Recarga |
|---|---|---|---|
| I | 80% do ataque | 15 EA | 100 ticks (5 s) |
| II | 84% | 15 EA | 5 s |
| III | 88% | 13,5 EA | 5 s |
| IV | 92% | 13,5 EA | 5 s |
| V | 96% | 13,5 EA | 80 ticks (4 s) |

- O soco precisa sair em até 3 s depois de preparar. O segundo impacto chega 6 ticks depois.
- Se o soco for um Impacto Ressonante, o segundo impacto também leva ×2,5.

## Combate

**Impacto Ressonante:** golpe com a barra de ataque cheia até N ticks depois de **ligar** o reforço.
O golpe leva ×2,5 e devolve 10% da EA máxima.

- Janela: 3 + (CTL + PER) / 40 ticks, até 6. O Foco soma +2.
- Três Impactos seguidos dão **Foco** por 20 s.
- **Foco cai** quando uma janela passa sem acerto. A sequência também zera.

**Bloqueio (segurar o botão direito):** braços cruzados. Só com a mão vazia ou arma corpo a corpo (espada, machado, tridente, maça), e não quando a mira está num bloco ou numa entidade interagível (aldeão, baú etc.). Nesses casos o botão direito faz o uso normal do vanilla.

| RES efetiva | Dano bloqueado |
|---|---|
| 0 | 30% |
| 20 | 42% |
| 50 | 60% |
| 75 ou mais | 75% (teto) |

- Fórmula: 30% + 0,6% × RES efetiva, com teto de 75%. Nunca chega a 100%.
- Só bloqueia golpes **de frente** (até ~80° para cada lado do olhar) que tenham uma entidade de origem.
- Custa 3 EA por golpe bloqueado com a EA desperta. Sem EA suficiente, bloqueia só metade.
- Bloqueando, o jogador fica 60% mais lento e não ataca.
- Cada golpe bloqueado também gasta estamina (ver abaixo). Estamina zerada bloqueando = **guarda quebrada**.

**Investida:** uma esquiva **para frente** abre 10 ticks (0,5 s) para um golpe corpo a corpo de **×1,75**,
com empurrão extra e efeito próprio. Com Impacto Ressonante ou crítico, a investida soma +0,75 ao
multiplicador deles (Impacto + investida = ×3,25; crítico + investida = ×2,25).

**Crítico de Percepção:** chance de 0,2% × PER efetiva (teto de 50%), golpe ×1,5.

**Ressonância como supergolpe:** além do ×2,5, o Impacto Ressonante dá clarão duplo, anéis de choque,
espiral de faíscas preta e vermelha, explosão e trovão. A câmera treme por 260 ms **só para quem bateu**.
O "hit-stop" é aproximado: o alvo fica 4 ticks com lentidão máxima (o servidor não pausa o jogo).

## Estamina

Todos os valores internos estão em centésimos; aqui aparecem em pontos.

- **Máxima:** 100 + 1 × AGI efetiva + 0,5 × RES efetiva. Com AGI 20 e RES 10: 125.
- **Regeneração:** começa 15 ticks (0,75 s) depois do último gasto. Fora de combate são 25/s; em combate, 18/s.
  Não regenera bloqueando nem preparando o ataque forte.

| Ação | Custo |
|---|---|
| Soco leve | 4 + 0,6 × dano do golpe, até 20 |
| Ataque forte | soco leve + 8 |
| Esquiva | 18 (recusada se faltar) |
| Golpe bloqueado | 6 + 1,5 × dano recebido |

- Bater sem estamina suficiente ainda acerta, mas com **×0,6** de dano, e zera a barra (número de dano cinza-avermelhado).
- **Guarda quebrada:** quando a estamina chega a 0 durante um golpe bloqueado. O bloqueio desliga, o jogador
  fica 1 s atordoado (lentidão IV), com som e efeito. Só volta a bloquear quando a barra **encher completamente**.
- HUD: barra amarela abaixo da barra de EA (vermelha com a guarda quebrada). A Ficha mostra "Estamina máx.".

## Aparada

- Um golpe **corpo a corpo** recebido de frente até **4 ticks** depois de começar a bloquear é anulado (dano 0).
- Uma aparada por bloqueio. Soltar e apertar de novo só arma a aparada se o bloqueio ficou solto por 10 ticks (0,5 s), para não dar para "spamar".
- O atacante perde a guarda por **30 ticks (1,5 s)**: lentidão IV e fraqueza X (não consegue causar dano) e é empurrado.
- **Punição:** o próximo golpe do jogador **nesse atacante**, em até 2 s, sai com **×1,5**, com efeito e som próprios.
- Projéteis e técnicas não são aparados; contra eles vale o bloqueio comum.

## Ataque forte (botão do meio)

- Preparação de **10 ticks (0,5 s)**: o jogador fica 40% mais lento, aparece um anel de carga na mira e não pode bloquear.
- Ao fim da preparação, acerta o alvo na mira com alcance +0,5 bloco: **×1,8** do dano de ataque, empurrão maior, efeito e som próprios.
- Custa o soco leve + 8 de estamina; precisa de pelo menos 8 para começar. Recarga de 10 ticks depois do golpe.
- Conta como **F** nos combos. Pode ser Impacto Ressonante se sair dentro da janela do reforço.

## Combos

Os golpes que acertam entram numa sequência de até 4 (L = leve, F = forte). Uma pausa de mais de
30 ticks (1,5 s) entre golpes zera a sequência. Vale o combo mais longo que termina no golpe atual;
ao fechar um combo, a sequência recomeça.

| Combo | Sequência | Golpe final | Efeito extra |
|---|---|---|---|
| Sequência Ruptura | L L F | ×1,3 | — |
| Martelo Duplo | L F F | ×1,4 | alvo atordoado 1 s (lentidão IV e fraqueza X) |
| Fluxo Contínuo | F L L | ×1,2 | devolve 20 de estamina |
| Ascensão | L L L F | ×1,5 | lança o alvo para cima |

- Com a mira travada (Tab), a HUD mostra a sequência em caixinhas L/F, o número de golpes ("Nx") e o nome do combo ao fechar.
- Os multiplicadores se somam por multiplicação com Impacto, crítico, investida e punição da aparada.

## Ordem dos multiplicadores de dano corpo a corpo

dano vanilla × (Impacto ×2,5 | crítico ×1,5 | investida ×1,75, com +0,75 quando combina) × reforço
× punição de aparada (×1,5) × combo × ataque forte (×1,8, aplicado no dano base) × exausto (×0,6).

## Números de dano

Aparecem só para quem bateu, sobem e somem em ~1 s, sempre virados para a câmera. Pool fixo de 32.

| Tipo | Cor | Tamanho |
|---|---|---|
| Normal | vermelho | 1,0 |
| Crítico | laranja | 1,45 |
| Ataque forte | vermelho forte | 1,35 |
| Impacto Ressonante | dourado, com "!" | 2,0 |
| Exausto | vermelho apagado | 0,85 |


## Fase 3: origens, classes e técnicas inatas

Constantes em `logic/Origins.java` (raças, clãs, classes) e `technique/InnateTechniques.java` (habilidades).

### Raças

| Raça | Efeito |
|---|---|
| Humano | +1 ponto de atributo a cada 10 níveis (contado em `addXp` e `level set`) |
| Corpo Restringido | Sem EA. FOR, RES e AGI efetivos ×1,4. Qualquer ferramenta sem grau mínimo. Só Combate ou Mestre de Ferramentas |
| Receptáculo | Reserva ×1,25. Abaixo de 30% de vida: dano ×1,2. Sobrecarga dura 150% |
| Maldição Desperta | Cura 0,5 de vida por passo de 5 ticks (2/s) gastando 0,75 EA por passo, enquanto tiver mais de 10% de EA. +8% de EA ao abater maldições e humanos hostis. Não pode ser Curandeiro; +1 invocação. Sem fome, imune a veneno e wither, reforço sem custo a 60% da força (v3) |

### Atributos por raça

Pontos iniciais somados uma vez na criação (e retirados no reset da origem). O escalonamento
multiplica o valor efetivo do atributo depois do retorno decrescente (`Origins.attrMultiplier`); o
×1,4 físico do Corpo Restringido multiplica junto. Antes da criação o multiplicador é 1.

| Raça | FOR | RES | AGI | RSV | CTL | PER |
|---|---|---|---|---|---|---|
| Humano (início) | 2 | 2 | 2 | 2 | 2 | 2 |
| Humano (escala) | ×1,05 | ×1,05 | ×1,05 | ×1,05 | ×1,05 | ×1,05 |
| Corpo Restringido (início) | 5 | 4 | 5 | 0 | 0 | 3 |
| Corpo Restringido (escala) | ×1,25 (×1,75 com o físico) | ×1,10 (×1,54) | ×1,20 (×1,68) | — | — | ×1,00 |
| Receptáculo (início) | 3 | 3 | 1 | 5 | 2 | 1 |
| Receptáculo (escala) | ×1,10 | ×1,00 | ×0,90 | ×1,25 | ×1,00 | ×0,95 |
| Maldição Desperta (início) | 2 | 4 | 2 | 4 | 3 | 0 |
| Maldição Desperta (escala) | ×1,00 | ×1,25 | ×1,00 | ×1,10 | ×1,15 | ×0,90 |

Exemplo: Receptáculo com 20 pontos em RSV → 20 × 1,25 = 25 de RSV efetiva → EA máx. (100 + 12 × 25) × 1,25 = 500.
A Ficha mostra o multiplicador ao lado de cada atributo (dourado > 1, cinza < 1) e a criação de
personagem compara as raças num gráfico (início + 10 pontos, com escalonamento).

### Clãs

Atributos somados na criação (junto com os da raça) e retirados no reset da origem. Sem clã não
ganha atributos, mas mantém os +3 pontos livres.

| Clã | FOR | RES | AGI | RSV | CTL | PER |
|---|---|---|---|---|---|---|
| Sem clã | 0 | 0 | 0 | 0 | 0 | 0 |
| Shiraito | 0 | 0 | 1 | 0 | 3 | 2 |
| Hibana | 0 | 0 | 0 | 4 | 2 | 0 |
| Kurogane | 3 | 3 | 0 | 0 | 0 | 0 |
| Narukami | 0 | 1 | 1 | 0 | 1 | 3 |

O gráfico da criação mostra raça + clã escolhido.

| Clã | Inata | Passivo |
|---|---|---|
| Sem clã | Sorteada: comuns 70%, raras 30% | +3 pontos livres; Dado do Destino |
| Shiraito | Fios Cinzentos | Controle (prisão, atordoamento) ×1,10 |
| Hibana | Chama Votiva | Dano em área ×1,15 |
| Kurogane | Sementes de Ferro | Físico ×1,10 com reforço ligado |
| Narukami | Sino Fúnebre | Silêncio +10 ticks; concentrando, contorno em maldições a 32 blocos |

### Classes (nível 10) e especializações (nível 40)

| Classe | Base | Especialização 1 | Especialização 2 |
|---|---|---|---|
| Combate | Janela do Impacto +1 tick; dreno do reforço ×0,75 | Punho Ressonante: +10% por crítico/Impacto seguido, até +30% | Guardião: bloqueio +15% (teto 90%), sem custo de EA, provoca num raio de 8 |
| Atirador | Pulso ×1,25; alcance ×1,2 | Caçador: marca do Pulso 120 ticks, +15% de dano | Artilheiro: Pulso explode raio 2,5 com 60% |
| Barreira | Técnicas de controle custam 70% e duram 120% | Selador: prisões ×1,5 | Arquiteto: bloqueando, Resistência I em aliados num raio de 6 |
| Curandeiro | Regeneração ×2; aura de Regeneração I num raio de 8 (em combate) | Médico de Campo: aura vira Regeneração II | Restaurador: aura limpa veneno, wither, fraqueza, cegueira e encurta a Sobrecarga |
| Invocador | Domar 35% ao abater; 3 ativas; seguem a 48 blocos, teleporte a 20 | Domador: +50% de vida e dano | Legião: 5 ativas, −25% de vida |
| Mestre de Ferramentas | Ferramentas ×1,25; ignora grau mínimo; troca de arma sem recarga | Arsenal: +5% por ferramenta diferente nos últimos 200 ticks (até 3) | Lâmina Única: +1% a cada 10 abates com a ferramenta (até +30%) |

### Técnicas inatas

Multiplicadores: mágico = 1 + CTL × 0,045 + RSV × 0,008; físico = 1 + FOR × 0,015 + CTL × 0,006 (fórmulas em `logic/TechniqueDamage.java`). Potência = maestria da família × Ímpeto consumido. As habilidades são **descobertas** pela maestria da família (ver "Descoberta" abaixo). A maestria é única por família.

| Família | Base 1 | Base 2 | Base 3 | Ext. IV | Ext. V |
|---|---|---|---|---|---|
| Fios Cinzentos | Fio: 3 × mag, prende 40, liga 160 | Teia: alcance 12, raio 2,5, 300 ticks, até 3 | Puxão: ligados a até 24 blocos | Compartilhar: 200 ticks, 40% do dano passa | Casulo: raio 6, 6 × mag, prende 80 |
| Chama Votiva | Vela: alcance 20, até 3, 5 × mag, 200 ticks (fim = metade) | Círculo: raio 4, 100 ticks, 1,5 × mag por pulso | Sopro: cone 6, 5 × mag, fogo 4 s, detona velas | Procissão: velas num raio de 8 | Pira: detona ×2 e deixa chamas |
| Sementes de Ferro | Semente: próximo soco em 60 ticks; estoura em 60 com (2 + FOR × 0,06) × potência, até 5 | Florescer: ×1,5, prende 30 | Punho de Ferro: 120 ticks, +30% | Espinhos: 160 ticks, 30% de volta | Floresta: raio 5, 8 × fís, arremesso 0,6, 2 sementes |
| Sino Fúnebre | Badalada: cone 8, 4 × mag, silêncio 40 | Eco: estoura em 30, raio 3, 5 × mag | Ressonância: segue, raio 6, 120 ticks, 0,6 × mag | Dobre Duplo (v3): cada Eco seu ressoa 2× agora; sem ecos, raio 4, 5 × mag, silêncio 40 | Juízo: alcance 20, raio 4, 14 × mag |
| Espelho Partido | Reflexo: 80 ticks, ×1,2 | Clone: 100 ticks, até 3, invisível 40 | Contra: 20 ticks, ×1,5, atordoa 30 | Estilhaçar: raio 4, 7 × mag | Galeria: 3 clones, invisível 60, reflete tudo 100 |
| Maré de Cinzas | Passo: impulso 1,6, rastro raio 2 por 80 | Nuvem: raio 4, 120 | Investida (v3): até o alvo (16), 5 × mag, cegueira 60, cinzas no caminho | Maré: 10 de comprimento, largura 2 | Tempestade: segue, raio 8, 160, 1,5 × mag |

### Ferramentas amaldiçoadas

| Ferramenta | Dano | Vel. | Alcance | Grau mín. | Efeito |
|---|---|---|---|---|---|
| Katana | 3 | −2,0 | — | Grau 4 | Wither 40 ticks |
| Corrente | 2 | −2,6 | +1 | Grau 4 | Puxa 0,9 |
| Leque de Guerra | 2 | −2,2 | — | Grau 3 | Cone: 50% e lentidão |
| Cajado | 4 | −3,0 | — | Grau 3 | Arremesso 0,55, atordoa 20 |
| Lança Invertida | 5 | −2,9 | +1,5 | Grau 2 | ×1,2, remove efeitos benéficos |

Abaixo do grau mínimo a ferramenta bate como arma comum, sem o efeito (aviso na barra de ação no máximo a cada 5 s).

## Dano das técnicas (Feedback v2)

Fonte única em `logic/TechniqueDamage.java`, usada pelo servidor (dano real) e pelo cliente ("Dano médio").

| O quê | Fórmula |
|---|---|
| Multiplicador mágico (técnicas inatas) | 1 + CTL × 0,045 + RSV × 0,008 |
| Multiplicador físico (Sementes de Ferro) | 1 + FOR × 0,015 + CTL × 0,006 |
| Pulso | (5 + 0,3 × CTL + 0,05 × RSV) × potência × classe (Atirador ×1,25, árvore) |
| Punho Divergente (2º impacto) | dano de ataque × 0,8 × (1 + CTL × 0,015) × potência |
| Custo de EA (hotfix 2) | custo com descontos × mín(2, 1 + (escala de dano dos atributos − 1) × 0,5); escala = multiplicador acima (Pulso: dano ÷ 5). Reforço e esquiva sem escala |
| Saída das inatas | × (1 + dano das técnicas da árvore); em área também × Hibana e × dano em área da árvore |

CTL e RSV são os valores **efetivos** (com retorno decrescente, raça e clã). Exemplo: CTL 20, RSV 10
→ mágico 1,68; Badalada (4) = 6,7 de dano médio.

**Dano médio** (aba Técnicas e tooltips): base da técnica × escala × potência da maestria × classe ×
área, com os atributos atuais (sem reforço). Zonas mostram "por pulso" e "por segundo" (2 pulsos/s).
Técnicas sem dano direto mostram o efeito principal. A marca do Caçador e o selo do Receptáculo
dependem da situação e ficam fora do médio.

## Descoberta da técnica inata

A maestria da família (XP somado por qualquer habilidade dela) libera as habilidades:

| Maestria | Habilidade |
|---|---|
| I | Habilidade 1 |
| II | Habilidade 2 |
| III | Habilidade 3 |
| IV | Extensão |
| V + Grau 2 | Extensão final |

Ao subir de maestria: mensagem no chat, flash no HUD e a habilidade nova vai sozinha para um slot vazio.
A aba Técnicas mostra a barra de XP (atual / próximo) e os 5 marcos com o ícone de cada habilidade.

## Árvore de classe

Pontos de classe = (nível − nível em que a classe foi escolhida) / 5, menos os gastos (salvo como
`classLevel` no NBT, formato 4; saves antigos com classe contam do nível 10). Cada classe tem 8 nós:

```
        [0 tronco] → [1 tronco]
              ┌──────┴──────┐
        [2 ramo A]     [5 ramo B]
        [3 ramo A]     [6 ramo B]
        [4 ápice A]    [7 ápice B]
```

Ranques máximos por posição: 3, 3, 3, 2, 1, 3, 2, 1. Cada nó exige 1 ranque no anterior; o ápice
(1 ranque) exige 3 pontos no próprio ramo. O ramo A combina com a especialização 1 e o B com a 2,
mas qualquer jogador da classe compra os dois. Compra validada no servidor (`ClassTree.spend`). Reset
só pelo Selo do Renascimento (ou trocando a origem). Valores por ranque (− = redução):

| Classe | 0 | 1 | 2 | 3 | 4 (ápice A) | 5 | 6 | 7 (ápice B) |
|---|---|---|---|---|---|---|---|---|
| Combate | Corpo a corpo +4% | Dano recebido −3% | Crítico +3% | Janela do Impacto +1 tick | Corpo a corpo +10% | Bloqueio +5% | Dreno do reforço −10% | Dano recebido −10% |
| Atirador | Pulso +5% | Alcance +5% | Marca +4% | Crítico +3% | Pulso +10% | Área +5% | Recarga −5% | Área +10% |
| Barreira | Controle +5% | Custo −4% | Controle +5% | Técnicas +5% | Controle +10% | Bloqueio +5% | Dano recebido −4% | Custo −10% |
| Curandeiro | Regeneração +8% | Aura de cura +6% | Regeneração +6% | Dano recebido −4% | Aura de cura +10% | Custo −4% | Recarga −4% | Regeneração +10% |
| Invocador | Invocações +5% | Domar +3% | Invocações +6% | Técnicas +4% | Invocações +10% | Domar +3% | Recarga −4% | +1 invocação |
| Mestre de Ferramentas | Ferramentas +4% | Corpo a corpo +3% | Ferramentas +4% | Crítico +3% | Ferramentas +10% | Corpo a corpo +4% | Dano recebido −3% | Corpo a corpo +10% |

Tetos: custo total (Controle + árvore) 60%; recarga −50%; dano recebido −50%; crítico 50%; bloqueio no
teto do Guardião (90%).

## Itens de administrador

Na aba do criativo; só funcionam para operadores nível 2+ (os outros recebem uma mensagem).

- **Pergaminho das Técnicas (Admin):** botão direito troca para a próxima técnica inata (agachado: anterior). O nome aparece na barra de ação; a maestria continua guardada por família.
- **Selo do Renascimento (Admin):** desfaz raça, clã, inata, classe, especialização, árvore, atributos e maestrias. Pontos livres voltam ao padrão do nível (3 + 3 por nível + 2 por promoção de grau + os comprados com TP). Nível, XP, grau e história ficam. A tela de criação abre sozinha.

## Cores

- Vida: verde (#7BEA86 → #2C9A48); veneno, wither e congelado mudam a cor como antes.
- Maldição Desperta: barra de EA roxa (#B266FF → #7B2FD9) e aura do reforço roxa para todos (bit `PURPLE_AURA` em `EntityFlagsPayload`, com prioridade sobre a vermelha do Grau 4).

## Feedback v3: maldições, famílias novas e passivos

Constantes em `logic/Origins.java` (origens), `technique/ElementTechniques.java` (habilidades e
passivos novos) e `player/OriginRules.java` (passivos que dependem do golpe). Ids das técnicas:
4 + família × 5 + habilidade (agora 13 famílias, 69 técnicas). NBT formato 5, protocolo 9.

### Maldições

| Regra | Valor |
|---|---|
| Fome | O `FoodData` da maldição não roda; comida 20 e saturação ≥ 5 a cada passo. Sem a cura natural da barra cheia |
| Imunidades | Veneno e wither são recusados em `canBeAffected` |
| Reforço | Sem custo de EA (liga com a reserva vazia). Pontos, +dano e redução de dano × 0,6 (Maldição da Humanidade × 1) |
| Origem | No lugar do clã (mesmo campo `clan` do NBT). Sem origem: +3 pontos livres |
| Maldição da Humanidade | Só sem origem, 5% na criação: Forma Mutável e reforço inteiro. Dado do Destino não a tira |

### Origens de maldição (substituídas pelos 3 tipos no Feedback v4)

| Origem | FOR | RES | AGI | RSV | CTL | PER | Técnica | Passivo |
|---|---|---|---|---|---|---|---|---|
| Sem origem | 0 | 0 | 0 | 0 | 0 | 0 | Sorteio sem elementos (5% Humanidade) | +3 pontos livres |
| Tufão | 0 | 0 | 3 | 1 | 2 | 0 | Vento Uivante | +10% de velocidade, sem dano de queda |
| Trovoada | 1 | 0 | 2 | 0 | 2 | 1 | Trovão Carmesim | 10% dos golpes chamam um raio de 3 |
| Nevasca | 0 | 2 | 0 | 2 | 2 | 0 | Geada Perpétua | Imune a congelar; golpes dão lentidão 40 ticks |
| Vulcão | 2 | 1 | 0 | 3 | 0 | 0 | Chama Votiva | Fogo e lava não ferem nos primeiros 200 ticks de exposição |
| Terremoto | 3 | 3 | 0 | 0 | 0 | 0 | Pedra Ancestral | Resistência a repulsão 1; parado, dano recebido × 0,9 |
| Floresta | 0 | 2 | 0 | 2 | 1 | 1 | Raízes Famintas | Sobre grama, musgo ou folhas: +0,25 de vida por passo (1/s) |
| Peste | 0 | 1 | 0 | 2 | 2 | 1 | Sorteio sem elementos | Golpes envenenam 60 ticks |

As técnicas elementais (Chama Votiva, Vento, Trovão, Geada, Pedra, Raízes) nunca saem no sorteio de
uma maldição; as de origem e a Forma Mutável nunca saem em sorteio nenhum. A Troca é rara (30%).

### Famílias novas

Dano em × mag (mágico) ou × fís (físico: Pedra e Forma Mutável). Custo em EA, recarga em ticks.

| Família | Hab. 1 | Hab. 2 | Hab. 3 | Ext. IV | Ext. V |
|---|---|---|---|---|---|
| Vento Uivante | Rajada: cone 7, 3, empurra 1,6 (12 EA / 100) | Corrente Ascendente: te lança, raio 3,5 joga para cima, 2; sem queda 80 (10 / 120) | Lâmina de Vento: linha 14, 5, atravessa (15 / 80) | Vórtice: alcance 12, raio 5, 100 ticks, puxa, 1 por pulso (25 / 360) | Olho da Tormenta: segue, raio 6, 160 ticks, repele, 1,5 por pulso, Velocidade II (40 / 600) |
| Trovão Carmesim | Faísca: alcance 20, 4, atordoa 15 (10 / 50) | Arco em Cadeia: 4, até 5 saltos ×0,8 em 6 blocos (18 / 160) | Passo Relâmpago: 8 blocos, 3 no caminho, trava 8 (12 / 100) | Para-raio: marca, raio em 40 ticks, 9, raio 2,5, atordoa 20 (22 / 300) | Nuvem de Trovoada: segue, raio 10, 160 ticks, um raio de 5 por pulso (40 / 600) |
| Geada Perpétua | Estilhaço: alcance 18, 4, lentidão II 60 (10 / 50) | Armadura: 160 ticks, Absorção II, atacante lentidão III 60 (18 / 300) | Chão Congelado: alcance 10, raio 4, 120 ticks, 0,5 por pulso (20 / 240) | Quebra-Gelo: lentos/congelados a 10: 6 × 1,5 e tira o efeito; sem nenhum, raio 3, 6 (25 / 300) | Era Glacial: raio 8, 10, prende 60 (40 / 600) |
| Pedra Ancestral | Pilar: alcance 12, raio 2,2, 5, lança 1,0 (14 / 120) | Tremor: raio 6, 3, atordoa 30 só no chão (18 / 200) | Pele de Pedra: 160 ticks, dano × 0,7, sem repulsão, Lentidão I (18 / 400) | Fissura: linha 12, 5, prende 50 (25 / 300) | Queda da Montanha: alcance 20, cai em 30 ticks, raio 4, 16, atordoa 40 (40 / 600) |
| Raízes Famintas | Dreno de Seiva: alcance 16, 4, cura 50% do causado (12 / 80) | Campo de Espinhos: alcance 10, raio 4, 120 ticks, 1 por pulso, lentidão; aliados Regeneração (20 / 260) | Casulo de Folhas: 60 ticks, Regeneração III, Resistência II, Lentidão IV (18 / 400) | Estrangular: alcance 16, 4 (10 se preso), prende 60 (25 / 240) | Árvore Ancestral: raio 7, 200 ticks, 1,5 por pulso, prende 15; aliados +1 de vida (40 / 600) |
| Forma Mutável | Braço-Lâmina: liga/desliga, corpo a corpo × 1,35, alcance +0,5, dreno 1,5% da EA/s (5 / 20) | Toque Deformante: alcance 4,5, 2 + 4 pulsos de 1,5, Fraqueza 100 (12 / 80) | Cópia de Carne: último abatido (ou zumbi), 400 ticks, −30% de vida, até 2 (25 / 400) | Corpo Absorvente: 120 ticks, guarda 40% (até 30), devolve × 1,5 (20 / 300) | Explosão de Almas: 8 em cada Toque (+ pulsos restantes) e cada cópia; sem nenhum, em você (40 / 600) |
| Troca | Troca: alcance 24, troca de lugar (8 / 40) | Pedra de Troca: projétil 60 ticks, 3 e troca / teleporte ao bloco (6 / 30) | Troca Cruzada: alcance 16, alvo ↔ inimigo mais longe (12), 2 + atordoa 20 nos dois (15 / 160) | Engodo: mobs a 16 perdem o alvo, Invisibilidade 30, próximo golpe em 80 ticks crítico × 1,5 (15 / 300) | Roda das Trocas: até 4 inimigos a 10 giram de lugar com você, 6, atordoa 20 (40 / 600) |

Indicadores (TechHit) e "Dano médio" da aba Técnicas valem para todas; zonas mostram por pulso e por
segundo. As habilidades sem dano mostram o efeito principal.

### Passivos (um por família, fixos, sem nível)

| Família | Passivo | Efeito |
|---|---|---|
| Fios Cinzentos | Laços Firmes | Corpo a corpo em alvos ligados × 1,10 |
| Chama Votiva | Brasa Devota | Dano em alvos em chamas × 1,15 |
| Sementes de Ferro | Casca de Ferro | Bloqueio +10% (soma à redução, com o teto de sempre) |
| Sino Fúnebre | Réquiem Silencioso | Dano em alvos atordoados ou silenciados × 1,15 |
| Espelho Partido | Reflexo Errante | 15% de desviar um projétil |
| Maré de Cinzas | Pegada de Cinzas | Esquiva deixa nuvem de cinzas raio 2,5 por 60 ticks |
| Vento Uivante | Corpo de Ar | Dano de projéteis × 0,7 |
| Trovão Carmesim | Carga Estática | Técnica usada carrega o próximo golpe em 100 ticks: × 1,5 |
| Geada Perpétua | Toque Gélido | Atacante corpo a corpo: lentidão 40 ticks |
| Pedra Ancestral | Calma da Rocha | Primeiro golpe depois de 200 ticks sem dano: × 0,5 |
| Raízes Famintas | Fotossíntese | De dia, sob o céu: +0,1% da EA máx. por passo (0,4%/s) |
| Forma Mutável | Remendo de Almas | Abater cura 4 e guarda o tipo para a Cópia de Carne |
| Troca | Fuga Instintiva | Abaixo de 25% de vida, troca com a criatura mais perto (4 a 32 blocos) que não luta com você; recarga 1200 ticks |

### Diversidade: habilidades antigas que mudaram

| Antes | Depois | Por quê |
|---|---|---|
| Cinzas Cortantes: cone 7, dano e cegueira | **Investida de Cinzas**: avança até o alvo mirado (16), 5 × mag, cegueira 60, rastro de cinzas | Era o terceiro cone de dano (com Rajada e Badalada); virou mobilidade de engajar |
| Dobre Duplo: badalada em volta, raio 6, silêncio 60 | Faz cada Eco seu ressoar 2× na hora; sem ecos, badalada curta (raio 4, silêncio 40) | Repetia a Badalada; agora combina com o Eco e premia preparar marcas |

Cada família nova tem um papel próprio: Vento controla posição (empurrar, puxar, repelir), Trovão
atordoa e salta entre alvos, Geada prepara e estilhaça, Pedra é física e lenta mas pesada, Raízes
cura e prende, Forma Mutável transforma o corpo e as almas, Troca mexe nas posições de todo mundo.

## Feedback v4: tipos de maldição, doenças, XP por abate e Boneco de Treino

Constantes em `logic/Origins.java` (tipos e pools), `technique/DiseaseTechniques.java` (famílias de doença),
`logic/Progression.java` (XP por abate), `player/KillRewards.java` e `technique/TrainingDummyEntity.java`.
Ids: 4 + família × 5 + habilidade (15 famílias, 79 técnicas). NBT formato 6, protocolo 10.

### Tipos de maldição (campo `clan` da Maldição Desperta)

| Tipo | FOR | RES | AGI | RSV | CTL | PER | Pool da técnica | Passivo do tipo |
|---|---|---|---|---|---|---|---|---|
| Sem tipo | 0 | 0 | 0 | 0 | 0 | 0 (+3 livres) | Não elementais, não doença, sem Troca (sorteio comum 70% / raro 30%); 5% Maldição da Humanidade | Voracidade: 12% da EA ao abater (no lugar de 8%) |
| Desastre Natural | 2 | 1 | 1 | 2 | 0 | 0 | Só elementais, uniforme: Chama Votiva, Vento Uivante, Trovão Carmesim, Geada Perpétua, Pedra Ancestral, Raízes Famintas | Calamidade: dano em área × 1,10 |
| Doença | 0 | 1 | 0 | 2 | 2 | 1 | Só doença, uniforme: Miasma Venenoso, Febre Contagiosa | Portador: golpes corpo a corpo envenenam 60 ticks |

- **Bônus do elemento (só Desastre Natural)**, vindo da técnica sorteada: Vento +10% de velocidade e sem queda;
  Trovão 10% dos golpes chamam raio de 3; Geada imune a congelar e golpes dão lentidão 40 ticks; Chama fogo e
  lava não ferem nos primeiros 200 ticks; Pedra repulsão 1 e parado dano × 0,9; Raízes +0,25 de vida por passo
  sobre grama, musgo ou folhas.
- O **Dado do Destino** sorteia de novo dentro do pool do tipo (a Humanidade nunca troca).
- **Troca** só no pool humano (Humano e Receptáculo sem clã). `/sc innate exchange` continua funcionando.
- **Energia:** toda maldição criada liga `ce_unlocked` e nasce com a reserva cheia.
- **História:** `Origins.canDoStory(d)` é falso para a Maldição Desperta (questline própria no roadmap).
- **Migração (formato 5 → 6):** origens 1–6 → Desastre Natural (a técnica elemental é mantida), Peste → Doença
  (técnica trocada para Miasma Venenoso), Sem origem → Sem tipo. Toda maldição antiga ganha `ce_unlocked`.

### Famílias de doença

| Técnica | Custo (EA) | Recarga | Dano base | Efeito |
|---|---|---|---|---|
| Cuspe Tóxico | 10 | 2 s | 3 | Alvo até 18; +1 toxina (até 5, 10 s), veneno 3 s |
| Nuvem de Miasma | 18 | 10 s | 0,5 / pulso | Zona r4 no ponto mirado (até 12), 6 s, veneno |
| Sangue Ácido | 15 | 16 s | 1 / pulso | Aura r2,5 que segue você, 8 s, veneno em quem encosta |
| Estouro de Veneno (IV) | 25 | 15 s | 3 por acúmulo | Detona a toxina dos inimigos até 16 |
| Pântano Pútrido (V) | 40 | 30 s | 1,5 / pulso | Zona r8, 10 s, veneno II, lentidão II, +1 toxina por segundo |
| Toque Febril | 10 | 3 s | 2 (+5 × 1) | Alcance 4,5; febre 5 pulsos de 1/s, fraqueza 5 s |
| Contágio | 15 | 8 s | 2 em cada | Alvo até 16; espalha febre e toxina para inimigos até 5 |
| Delírio | 15 | 12 s | 2 | Cone de 6; náusea 5 s, perde o alvo, atordoa 1 s (controle) |
| Podridão (IV) | 22 | 14 s | 4 (× 2 com febre) | Alvo até 12; wither 5 s e fraqueza II 5 s |
| Epidemia (V) | 40 | 30 s | 6 | Raio 10; febre em todos |

| Passivo | Efeito |
|---|---|
| Glândulas de Veneno (Miasma) | A cada 4 golpes corpo a corpo num hostil, +1 toxina |
| Contágio Latente (Febre) | Inimigo com sua febre morre: a febre (mín. 3 pulsos) pula para o inimigo mais perto até 6 |

### XP de personagem por abate

| Regra | Valor |
|---|---|
| Quem conta | Mob hostil (`Enemy` ou mirando o jogador) morto pelo jogador ou por uma invocação dele (corpo a corpo, técnica, pulso) |
| Não conta | Boneco de Treino, clones, cópias, invocações, jogadores e mobs passivos |
| Fórmula | máx(3, round(vida máx ÷ 2,5)), teto 60. Zumbi (20) = 8 XP |
| Chefes | Wither, Dragão, Warden, Guardião Ancião: × 3, teto 300 |
| Visual | Um pacote `FxPayload.EXORCISE`: 18 partículas de fumaça subindo + 16 de brilho roxo/claro |
| Spawner | Sem redução por enquanto (precisaria marcar o mob na criação) |

### Barra de XP

| Regra | Valor |
|---|---|
| Enchimento | Aproxima 20% por tick do valor real; ao subir de nível enche até o fim e recomeça do zero |
| "+N XP" | Sobe 10 px e some em 50 ticks; ganhos com menos de 20 ticks entre si se somam |
| Subir de nível | Clarão de 24 ticks na barra e o número do nível pulsa (até × 1,35) |
| Rede | Nada novo: o ganho é a diferença entre duas fichas (nível e XP) |

### Boneco de Treino

| Regra | Valor |
|---|---|
| Vida | 20, volta ao máximo depois de cada golpe (nunca morre; `/kill` remove) |
| Movimento | Sem IA, resistência a repulsão 1, não é empurrado; só cai |
| Painel | Último, maior, total e DPS (5 baldes de 1 s, soma ÷ 5), sincronizados por `EntityData` |
| Custo | DPS recalculado 1×/s só até 6 s depois do último golpe |
| Técnicas | Entra em `hostile()` (recebe dano, marcas e efeitos); não é `Enemy`: sem maestria nem XP |
| Interação | Clique direito zera; agachado + clique direito remove; `/sc dummy` coloca no ponto mirado |


## Fase 4: missões do Capítulo 1

| Missão | Objetivos | XP | Outras recompensas |
|---|---|---|---|
| ch1_q01 O Despertar | consumir o Dedo Amaldiçoado (2 s de uso) | 100 | flag `ce_unlocked`, energia cheia |
| ch1_q02 Fundamentos com a Mentora | falar com a mentora; bloquear 5 golpes; 10 golpes reforçados em hostis | 200 | aprende o Punho Divergente |
| ch1_q03 A Avaliação do Diretor | falar com o diretor; usar 5 técnicas | 300 | — |
| ch1_q04 Missão em Dupla | falar com o diretor; chegar à área (raio 8); exorcizar 5 Maldições Menores | 400 | — |
| ch1_q05 O Centro de Detenção | falar com o diretor; chegar à área (raio 10); derrotar o chefe | 600 | — |
| ch1_q07 Rumores no Mercado Velho | falar com a mentora; chegar à área (raio 8); exorcizar 6 restos da maldição | 350 | — |
| ch1_q08 Vigília no Instituto | falar com o diretor; abater 12 criaturas hostis | 350 | — |
| ch1_q09 Técnica Refinada | falar com a mentora; usar 15 técnicas; 20 golpes reforçados | 400 | — |
| ch1_q06 Promoção | atingir o nível 6; falar com o diretor | 400 | Grau 4 → Grau 3 (+2 pontos), flag `chapter_1_completed` |

- Ordem da história: q01 → q05, q07, q08, q09, q06 (o índice salvo não muda; q07–q09 entraram no hotfix 2).
- Total do capítulo: 3100 XP de missão (nível 1 → 6 pede 3215 XP), mais o XP dos abates.
- Área marcada: 40 blocos à frente de onde o jogador estava quando o objetivo começou, na superfície; tolerância vertical de 16 blocos.
- Maldição Menor: Husk comum com nome e marca da missão (XP de abate normal).
- Carcereiro Pútrido (chefe): Husk com 150 de vida, 9 de dano, escala 1,8, 60% de resistência a empurrão, velocidade 0,26.
- Checagem de área, nível e grau: a cada 20 ticks por jogador (1 a cada 4 passos de 5 ticks).
