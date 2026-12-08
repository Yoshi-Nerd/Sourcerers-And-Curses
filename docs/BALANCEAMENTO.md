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
- O desconto de custo da maestria III soma-se apenas às reduções da árvore de classe (Controle não reduz mais custo; ele escala o custo junto ao dano — veja a seção *Custo de EA com Controle*).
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

Multiplicadores: mágico = 1 + CTL × 0,045 + RSV × 0,008; físico = 1 + FOR × 0,035 + AGI × 0,012 (Projeção: 1 + FOR × 0,025 + AGI × 0,022; Fase Final, sem CTL) (fórmulas em `logic/TechniqueDamage.java`). Potência = maestria da família × Ímpeto consumido. As habilidades são **descobertas** pela maestria da família (ver "Descoberta" abaixo). A maestria é única por família.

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
| Multiplicador físico (Proporção, Boogie Woogie) | 1 + FOR × 0,035 + AGI × 0,012 (Projeção: 1 + FOR × 0,025 + AGI × 0,022) |
| Pulso | (5 + 0,3 × CTL + 0,05 × RSV) × potência × classe (Atirador ×1,25, árvore) |
| Punho Divergente (2º impacto) | dano de ataque × 0,8 × (1 + FOR × 0,015) × potência |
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


## Fase 4.5: Quadro de Missões (Mission Board)

- **3 missões diárias** por jogador, liberadas para todas as origens criadas (incluindo Maldição Desperta), renovadas ao amanhecer (`dayTime / 24000`, adiada enquanto houver missão ativa).
- **Slot separado** da missão de história (as duas podem progredir juntas). Só 1 missão do quadro ativa por vez; desistir deixa o cartão gasto até o próximo amanhecer.

### Distribuição de grau dos cartões

| Grau do jogador | 1 grau abaixo | Mesmo grau | 1 grau acima |
|---|---|---|---|
| Grau 4 | — | 85% | 15% |
| Grau 3 | 40% | 50% | 10% |
| Grau 2, Grau 1, Semi-Especial | 35% | 55% | 10% |
| Especial | 35% | 65% | — |

- Garantia: sempre há pelo menos 1 cartão no grau do jogador (inclusive após trocas).
- Multiplicador por diferença de grau: **× 0,6** abaixo do grau do jogador; **× 1,0** no mesmo grau ou acima.

### Tipos de missão

| Tipo | Peso (Grau 4 / demais) | Objetivo | Mult. XP/TP |
|---|---|---|---|
| Exorcismo | 16% / 16% | Abater `8 + 4 × grau` hostis | × 1,00 |
| Caçada | 14% / 16% | Ir à área (48 blocos, r8) e abater 1 Maldição Marcada elite | × 1,30 |
| Purificação | 14% / 14% | Ir à área (48 blocos, r8) e limpar `4 + grau` Restos de Maldição | × 1,15 |
| Treino | 10% / — | 10 técnicas ou 15 golpes reforçados (só Grau 4 com EA desperta e não Corpo Restringido) | × 0,40 |
| Maestria de Combate | 14% / 16% | Aparadas perfeitas (`3+g`), esquivas (`4+2g`), combos (`4+2g`) ou ataques fortes (`5+2g`) | × 1,10 |
| Defesa de Barreira | 12% / 14% | Ir à área (48 blocos, r8) e sustentar a zona (r14) por `15 + 5×g` s sob ondas de maldições | × 1,25 |
| Caça de Grau | 10% / 12% | Abater `3 + g` hostis de grau mínimo (Grau 3+ / Grau 2+ / Grau 1+ conforme o cartão) | × 1,20 |
| Prova de Ressonância | 10% / 12% | Impactos Ressonantes (`2+g`), técnicas (`12+4g`) ou golpes reforçados (`15+5g`); Corpo Restringido converte para Maestria | × 1,05 |

- O sorteio diário prefere 3 tipos distintos entre os 3 cartões do dia.

### Recompensas base por grau e custos

| Grau | XP base | TP base | Bônus 3/3 (×1,5 TP) | Modificadores (Caçada) | Loot table (`data/sorcerers/loot_table/board/`) |
|---|---|---|---|---|---|
| Grau 4 (`grade_0`) | 150 | 20 | +30 TP | 1 | Pão/cenoura, ferro/carvão/couro, equipamento de couro ou espada de ferro |
| Grau 3 (`grade_1`) | 1.500 | 50 | +75 TP | 1 | Carne cozida, ferro/ouro, ferro encantado (nível 5–10) |
| Grau 2 (`grade_2`) | 4.500 | 100 | +150 TP | 2 | Cenoura/maçã dourada, diamante/ouro, ferro encantado (nível 15) |
| Grau 1 (`grade_3`) | 10.000 | 180 | +270 TP | 2 | Maçã/cenoura dourada, diamante/esmeralda, diamante encantado (nível 20) |
| Semi-Especial (`grade_4`) | 18.000 | 280 | +420 TP | 3 | Maçã dourada, diamante/fragmento de netherite, diamante encantado (nível 30) |
| Especial (`grade_5`) | 28.000 | 400 | +600 TP | 4 | Maçã dourada (ou encantada rara), lingote de netherite/diamante, diamante encantado (nível 30) |

- **Troca (reroll):** 1ª do dia grátis; a k-ésima troca paga custa `(50 + 25 × grauJogador) × k` TP.
- **Reinício diário com diamantes:** **2 diamantes** sorteiam imediatamente 3 novas missões diárias.
- **Bônus diário:** pago uma vez ao concluir as 3 missões do dia (cartão abandonado não conta): `×1,5` TP base + Fama base do grau do jogador.

### Reconhecimento (Fama)

- Ganha Fama ao concluir missões do Mission Board: base `{10, 25, 50, 90, 150, 250}` por grau (Grau 4 → Especial), multiplicada pelo tipo e pela penalidade de grau abaixo (`×0,6`).
- Ranques: **Desconhecido** (0), **Promissor** (50), **Conhecido** (200 → **2 trocas grátis/dia** no Mission Board), **Respeitado** (600), **Renomado** (1.500 → **+10% TP** nos contratos do Board), **Lendário** (4.000).

### Karma (Feiticeiros, 0–100, inicial 50)

| Faixa | Karma | Benefício |
|---|---|---|
| Maligno | 0–19 | +6% dano causado, −5% regeneração de vida fora de combate |
| Delinquente | 20–39 | +3% dano causado, +3% velocidade de movimento |
| Neutro | 40–59 | +5% XP de personagem e maestria |
| Íntegro | 60–79 | −5% dano recebido, +5% regeneração de EA |
| Herói | 80–100 | −8% dano recebido, +8% regeneração de EA, +5% regeneração de vida |

- **Fontes:** abater hostil `+1`, chefe `+5`, missão da história `+8`, missão secundária da escola `+6` (futuro); abater aldeão `-10`, Iron Golem `-15`, feiticeiro aliado (`sorcerers_school_ally`) `-20`, missão secundária de vilão `-8` (futuro). Mobs gerados por **Mob Spawner** (`sorcerers_from_spawner`) dão **25% do XP** normal (mín. 1) e **0 de Karma**. Missões do Mission Board não alteram Karma. Maldição Desperta não usa Karma de feiticeiro.

### Grau das Criaturas Hostis

| Grau | Chance natural | Vida | Dano | Armadura | Mult. XP abate |
|---|---|---|---|---|---|
| Grau 4 | 50% | × 1,00 | × 1,00 | +0 | × 1,00 |
| Grau 3 | 32% | × 1,25 | × 1,15 | +2 | × 1,30 |
| Grau 2 | 13% | × 1,60 | × 1,35 | +4 | × 1,75 |
| Grau 1 | 5% | × 2,10 | × 1,60 | +7 | × 2,40 |
| Semi-Especial | 0% (chefes) | × 2,75 | × 1,90 | +10 | × 3,20 |
| Especial | 0% (boss battles) | × 14,00 | × 4,00 | +18 | × 6,50 |

- **Rebalanceamento Global (Fase 5 — Bloco 1):**
  - **Atributos do Jogador (`AttrFormulas`, `EnergyLogic`, `Stamina`):** FOR `+0,22` dano e `+0,015` knockback/pt; RES `+1,5` vida, `+0,15` armadura, `+0,7%` KB resist (teto 65%) e `+0,018 HP/s` regen/pt; AGI `+0,6%` velocidade e `+1,4%` ritmo de ataque/pt; EA máxima `100 + 18 × RSV_efetiva`; Estamina máxima `100 + 1,5 × AGI + 0,8 × RES`.
  - **Escalonamento Dinâmico de Maldições (`MobGrades`, `MobGradeEvents`):** multiplicadores por grau elevados para vida `{1.0, 1.6, 2.8, 5.0, 8.5, 14.0}`, dano `{1.0, 1.3, 1.75, 2.35, 3.1, 4.0}`, armadura `{0, 3, 6, 10, 14, 18}`, XP `{1.0, 1.4, 2.1, 3.2, 4.5, 6.5}` e TP bônus `{0, 0, 8, 22, 45, 90}`. Spawns naturais em até 96 blocos de um jogador adaptam a tabela de graus ao grau do jogador (`rollNaturalForGrade` — jogadores Grau 2+ passam a encontrar mais Grau 2/1 e 3%–10% Semi-Especial) e aplicam escala por nível acima do 10 (`+2,5%` vida e `+1,5%` dano por nível).
  - **Mobs do Quadro (`MissionBoard`):** Caçada vida `60 × (1 + 1,4g + 0,35g²)`, dano `6 + 3,2g`, blindada `8 + 3g`; Purificação/Barreira vida `28 × (1 + 0,9g + 0,15g²)`, dano `4 + 2,2g`.
  - **Chefes da História (`QuestWorld`):** Portador de Dedo `220 HP / 11 ATQ` (Grau 1); **Mahito** (Cap. 2, `VARIANT_MAHITO`) `480 HP / 15 ATQ / 10 Armadura` (Grau Especial), com *Transfiguração Ociosa* (Wither + Lentidão) e **Expansão de Domínio Inimiga** (*Auto-Encarnação da Perfeição*, raio 14, 10 s, abaixo de 75% HP).
- **10 Ferramentas Amaldiçoadas (`item/CursedTools.java`):** 5 originais + 5 novas:
  - *Demônio Carniceiro* (`slaughter_demon`, Grau 4, `¥ 550`, Fama 0): veloz (`-1.4f`), `+10%` dano + Brilho 5 s.
  - *Cutelo da Proporção 7:3* (`ratio_cleaver`, Grau 2, `¥ 2.200`, Conhecido / recompensa Cap. 2): `+15%` dano + 30% chance de crítico 7:3 (`+45%` dano extra + Fraqueza I 3 s).
  - *Nuvem Brincalhona* (`playful_cloud`, Grau 1, `¥ 4.200`, Respeitado): `+25%` dano físico puro + alcance `+1.0` + forte repulsão.
  - *Osso de Dragão* (`dragon_bone`, Grau 1, `¥ 4.600`, Respeitado): `+15%` dano + Velocidade I + descarga cinética em cone (`+35%`) no 3º golpe.
  - *Katana Divisora de Almas* (`soul_katana`, Semi-Esp., `¥ 7.500`, Renomado): `+30%` dano perfurante + Wither II (3 s) + Lentidão I (2 s).
- **Loja do Arsenal em Ienes (Maki Zenin, `logic/ArsenalShop.java` / `ArsenalScreen`):** 17 itens com abas de categoria (`Todos`, `Armas`, `Uniforme`, `Itens`), grade 2 colunas rolável (roda do mouse + botões ▲/▼ + barra visual) e botão fixo de **Reforja** (`+1..+4`, `+12%` dano/nível, `{500, 1200, 2500, 5000}` ¥).
- **Sparring Não-Letal (`quest/SparringEvents.java`):** 7 colegas (inclui **Kento Nanami** com Técnica 7:3): Nobara (`75 HP` / `¥ 160`), Megumi (`105 HP` / `¥ 220`), Yuji (`115 HP` / `¥ 250`), Panda (`135 HP` / `¥ 290`), Maki (`155 HP` / `¥ 360`), **Nanami** (`175 HP` · 320 XP / 70 TP / `¥ 450`), Gojo (`280 HP` / `¥ 700`). Vencer dispara `Quests.SPARRING_WIN` para duelos da história!
- **Capítulo 2 ("Sombra na Cidade", `ch2_q01..ch2_q12`):** 12 missões após Promoção Grau 3, incluindo 3 duelos canônicos (Nanami em `ch2_q03`, Maki em `ch2_q06`, Megumi em `ch2_q09`), 4 incursões na Metrópole Amaldiçoada, chefe **Mahito** em `ch2_q10` e **Promoção a Grau 2** no nível 20 (`ch2_q12`: `CHAPTER_2_COMPLETED`, `Grade.GRADE_2`, `+1.600 XP`, `+¥ 2.000` e *Cutelo 7:3*).
- **Pontos de atributo por missão de história (revisto nas sugestões da Fase 5; antes `clamp(XP / 400, 2, 4)`, 70 pontos nos 2 capítulos):** missão comum = `clamp(XP / 400, 1, 3)`. Capítulo 1: **19**; Capítulo 2: **40**; Interlúdio do Junpei: **16** (`jp_q05` = 6); total **75**, perto dos 57 pontos de nível até o nível 20. Texto anterior, para histórico: missão comum = `clamp(XP / 400, 2, 4)` (`Quests.XP_PER_STORY_POINT/MIN/MAX_STORY_POINTS`); missões marcadas `major()` (chefes, promoções e duelos canônicos: `ch1_q05` Portador de Dedo, `ch1_q06` Promoção a Grau 3, `ch2_q03`, `ch2_q06`, `ch2_q09`, `ch2_q10` Mahito, `ch2_q12` Promoção a Grau 2) = **6** (`MAJOR_STORY_POINTS`). Capítulo 1: **26** pontos; Capítulo 2: **44**; total **70** (antes 24). Devolvidos pelo Selo do Renascimento (`defaultPoints + comprados + storyPointsEarned`).
- **Ijichi (Bloco 1.2):** transporte Escola ↔ Cidade sem custo e sem recarga; exige estar a até 8 blocos dele. Renascimento no posto da Cidade = ponto de teleporte da Cidade (`0, +1, +18`), forçado (sem cama).
- **26 Side-Quests nos 12 NPCs (`MentorQuests`):** +2 missões para **Kento Nanami** (*Precisão 7:3* — 8 aparadas perfeitas, `800 XP / 150 TP / ¥ 900`; *Hora Extra* — 6 maldições Grau 2+, `1.400 XP / 250 TP / ¥ 1.600`).
- **Exibição de vida/grau:** exige a habilidade **Leitura Vital** (árvore *Controle e Leitura*) para revelar barra de vida e grau no Lock-on e naturalmente acima da cabeça dos hostis próximos (≤20 blocos).
- **Descanso no Instituto:** dentro da zona segura do Instituto dos Feiticeiros (fora de combate), a regeneração de vida e de Energia Amaldiçoada é multiplicada por **×2** (`EnergyLogic.INSTITUTE_REGEN_MULT`).
- **Spawn diurno e imunidade solar:** criaturas hostis nascem naturalmente durante o dia fora de fontes de luz de bloco (tochas/lanternas) e fora da zona segura da Escola Jujutsu (`HostileDaySpawnMixin`), e hostis sensíveis ao sol são imunes a queimadura solar (`HostileSunImmunityMixin`).
- **Espíritos Amaldiçoados (`CursedSpiritEntity`):** 4 variantes — *Errante*, *Elite Marcada*, *Portador de Dedo* e *Mahito*.
- **Sistema de Dinheiro — Ienes (`¥`, `SorcererData.yen`):** Mission Board (`{250..12000}` ¥ + bônus diário `×1,5`), Side-Quests (`350–2500 ¥`), Sparring (`160–700 ¥`), Eventos de Cortina (`800+400g ¥`), Santuários Selados (`350–800 ¥`) e Capítulo 2 (`2.000 ¥`).
- **Uniforme da Escola Jujutsu (`UniformBonus`):** Faixa `¥ 450`, Casaco `¥ 900`, Calça `¥ 750`, Botas `¥ 500`. Bônus: **2+ peças** `+12%` regen EA; **4 peças** `+10%` Estamina máx. e `-10%` dano mágico recebido.
- **Venda do Gojo (`gojo_blindfold`, capacete GeckoLib):** cosmético; defesa `1`, tenacidade `0`, encantabilidade `15`, durabilidade de capacete base `15` (165), reparo com lã preta, sem bônus de conjunto. Não está na loja nem no loot (só criativo) até a decisão de onde obtê-la.
- **Eventos de Cortina (`CurtainEvents`) e Santuários Selados (`SealedShrineBlock`):** Cortina na Cidade Amaldiçoada (cúpula negra r24, recarga natural 8 min); 2 Santuários Selados nas bordas da Cidade (`350–800 ¥`, `40–90 TP`, relíquia rara e 50% de emboscada).

### Cidade Amaldiçoada 256×256 (Fase 5 Bloco 2, etapa 1)

- **Tamanho:** `SiteLayout.CITY_HALF = 128` (257×257 blocos) + borda de transição 8 → ~18×18 = 324 chunks, construídos a **1 chunk por tick** (~16 s). Obra dispara a `CITY_TRIGGER_RADIUS = 300` blocos do centro; limpeza até `CityBuilder.CLEAR_HEIGHT = 52` acima do piso.
- **Planta (`CityLayout`, `LAYOUT_VERSION = 2`):** avenidas em cruz (asfalto `|d| ≤ 6`, meio-fio 7, calçada 8–10); ruas secundárias em `±64` e `±123` (asfalto ±3, meio-fio 4, calçada 5); 16 quarteirões de 48×48 (`11..58` e `70..117` em cada sentido); 60 lotes de superfície.
- **Lotes:** Relógio (24), 7 torres de vidro (20–35), corporativo (28), galeria (24), 6 apartamentos (18–24), hospital (16), delegacia (10), estação elevada (deck a +8), lojas (6–9), konbinis (6), casas (8), 4 estacionamentos, parque com fonte (r5), 2 Santuários (centros `-82, -92` e `+107, +107`), 3 lotes RESERVED, **Escola Abandonada** reservada `-117..-70 × -58..-11` (48×48, só terreno e muro de 2 blocos) e **Centro de Detenção** `11..58 × 70..117`.
- **Centro de Detenção:** muro de 7 blocos com 4 guaritas (12), portão ao Norte (x `31..38`), bloco de celas de 2 andares (`16..53 × 100..112`) e arena do chefe com centro `(+34, +88)` e raio 10 — âncora do `ch1_q05` (Portador de Dedo).
- **Metrô:** túnel `x -116..116`, `z -3..3`, piso em cityY − 9 (anda em −8), teto −3, trilhos em `z = ±2`; plataforma Leste `x 38..58` (z `4..10` e `-10..-4`) e Oeste `x -58..-48`, piso −8; 3 escadas de 8 degraus; **arena reservada do Túnel do Metrô** `x 72..112`, `z -12..12`, teto −2, centro `(+92, 0)`.
- **Âncoras urbanas mantidas:** saguões `(±21, ±21)` e cruzamento `(0, 0)` (Mahito); posto da Cidade e spawn de teleporte inalterados (`0, +1, +18`).

### Cenários fixos da Cidade (Bloco 2, etapa 2 — `logic/CityEncounters`)

- **Escola Abandonada:** prédio `x -108..-86 × z -54..-34`, 3 andares de 5 blocos (laje a 15), corredor central `z -45..-43`, salas com divisórias em `x -101/-94`, escada de mão em `(-107, -53)`; ginásio `x -108..-86 × z -30..-15`, altura 10; passarela `x -99..-95`; portões a leste em `z -46..-42` e `-25..-20`.
- **Gatilhos (AABB, checados no passo de 20 ticks do jogador dentro da Cidade):** térreo do prédio → 5 maldições (Grau 3); ginásio → chefe + 2 (chefe Grau 2); arena do Metrô (`x 74..110`, `z -10..10`, piso −8) → chefe + 3.
- **Números:** maldição comum `40` de vida / `6` de dano; chefe de cenário `160` / `11` (escala e resistência a repulsão do chefe de missão). Recarga por cenário `COOLDOWN_TICKS = 6000` (5 min) e não desperta de novo enquanto houver maldição do cenário viva na AABB. Contam como hostis comuns (XP, Karma +1, missões do quadro/secundárias), não como alvos das missões principais.

### Facção Renegada (Bloco 2, etapa 3)

- **NPCs (só na Cidade):** Junpei Yoshino (`NPC_JUNPEI = 13`, pátio da Escola Abandonada `-80, -40`), Daigo Kurogane (`14`, posto `+8, +20`) e Mio Nezumi (`15`, plataforma oeste do Metrô `-49, +7`, piso −7). Marcador `!` **roxo**.
- **Acesso:** `MentorQuests.RENEGADE_KARMA_MAX = 40` (e Karma aplicável: nunca Maldição Desperta). Entregar custa `Karma.VILLAIN_SIDE_QUEST = −8`; renegados não dão Fama.
- **8 missões (ids 26..33):** Junpei 10 hostis / 8 combos / 4 hostis Grau 2+ (nv 16); Kurogane 12 ataques fortes / 10 aparadas perfeitas / 20 técnicas (nv 18); Nezumi 10 esquivas perfeitas / 3 hostis Grau 1+ (nv 24). Cadeias em sequência e cada missão é única (sem repetição = sem farm).
- **Reações e economia por alinhamento (etapa 5):** faixa extrema baixa = Maligno (0–19), alta = Herói (80–100); Shoko recusa Tratamento (cura total, perto dela) e missões ao Maligno. Preço da Maki (`ArsenalShop.priceModPct`): Karma Maligno +25 / Delinquente +12 / Neutro 0 / Íntegro −5 / Herói −10 (%), Fama Respeitado −5 / Renomado −8 / Lendário −10; soma limitada a **−20% .. +25%** (vale também para a reforja). Sem alinhamento (Maldição Desperta) só a Fama pesa.
- **Contratos de elite (Fama Renomado, nível 25, Cap. 1):** Yaga (Karma > 40) e Kurogane (Karma ≤ 40), 4 hostis Grau 1+ cada; **1.800 XP · 300 TP · 3.000 ¥** (Yaga +100 Fama; Kurogane 0 Fama e −8 Karma). Fica acima do treino de Domínio (1.500 XP) e abaixo do dobro.
- **Recompensa total = caminho heroico de referência** (Gojo, Megumi, Nobara, Yuji, Maki, Toge, Panda, Nanami 1): **4.000 XP · 795 TP · 4.100 ¥** (JUnit `RenegadeQuestsTest`).

### Custo de EA com Controle (atualização)

- **Controle não reduz mais o custo das técnicas** (redução de custo vem apenas da árvore de classe).
- Fórmula: `custo × mín(3,5, 1 + máx(0, escalaDeDano − 1) × 0,85 + CTL_efetivo × 0,02)` (exceto Reforço e Esquiva).
- Exemplo: Pulso com CTL 20 → `× 2,42` (antes `× 1,60`); técnicas de dano com CTL 50 chegam ao teto `× 3,5` (antes `× 2,0`).

### Mobs do Quadro

| Mob / Modificador | Atributos / Efeito |
|---|---|
| Maldição Marcada (Caçada, grau g) | Vida `40 × (1 + 0,8g)`, dano `5 + 2g`, escala 1,3 |
| Modificador Veloz | Velocidade × 1,35 |
| Modificador Blindada | Armadura `8 + 2g`, resistência a empurrão 0,5 |
| Modificador Vampírica | Cura 25% do dano causado |
| Modificador Explosiva | Explode ao morrer com potência `2 + 0,3g` sem quebrar blocos (`ExplosionInteraction.NONE`) |
| Resto de Maldição (Purificação, grau g) | Vida `20 × (1 + 0,5g)`, dano `3 + 1,5g` |

## Fase 10: Árvore de Habilidades Completa (`logic/SkillTree.java`)

- **Moeda própria:** `1 Ponto de Habilidade` a cada **3 níveis** (`level / 3 + bonusSkillPoints`), independente de classe ou origem (33 pontos até o nível 100). **Respec no Survival:** redistribui todos os pontos das árvores por **250 TP** (limpando automaticamente slots de ativas que deixaram de ser conhecidas).
- **Custo em TP por camada:** Raiz/Tronco `0 TP`, Galho tier 1 `60 TP`, Galho tier 2 `140 TP`, Ápice `300 TP` (além de 1 Ponto de Habilidade).
- **5 árvores × 16 nós = 80 nós (15 galhos de build + 11 pré-requisitos cross-tree):**
  - **Controle e Leitura** (sem atributo mínimo, todas as raças): *Leitura* (**Leitura Vital** — libera barra de vida e grau no Lock-on e 3D acima de hostis ≤20 blocos; **Pulso Sensorial** ativa), *Corpo* (velocidade, alcance corpo a corpo, velocidade de ataque, vida máxima) e *Fluxo* (reserva de EA, corte de custo de técnicas, regen fora de combate, eficiência de estamina).
  - **Foco** (`PER ≥ 10` ou `CTL ≥ 10`, todas as raças): *Ressonância* (janela/mult./devolução do Impacto + duração do Foco), *Precisão* (**Passo Fantasma** ativa, **Rajada de Golpes** ativa, chance/dano crítico, combos), *Mente Serena* (**Postura de Contra-Golpe** ativa com requisito cross-tree em Auras, Concentração, regen em combate, Ímpeto Transcendente +15% potência).
  - **Auras** (`FOR ≥ 10` ou `RES ≥ 10`, todas as raças): *Vanguarda* (**Punho Divergente** movido da história para cá, **Impacto Sísmico** ativa, **Avanço Rompedor** ativa, +FOR/RES/AGI no Reforço, Ataque Forte, Investida), *Bastião* (**Punho Vampírico** ativa com requisito cross-tree em Energia Reversa, bloqueio, Aparada, −8% dano recebido), *Presença* (Aura Passiva de Grupo a 10→16 blocos: Resistência, regen de vida/EA e dano físico para aliados).
  - **Energia Reversa** (`CTL ≥ 30`, exceto Corpo Restringido e Maldição; raiz exige `RCT_LEARNED`): *Vitalidade* (cura/s, bônus vida baixa, auto-cura), *Purificação* (limpa debuffs, projeção em aliados, corte de Sobrecarga), *Energia Positiva* (dano/pulso/atordoamento anti-maldição).
  - **Domínio & Barreiras** (`RSV ≥ 20`, exceto Corpo Restringido): *Domínio Simples* (exige `SIMPLE_DOMAIN_LEARNED`, duração/redução), *Supremacia* (Expansão exige `DOMAIN_LEARNED`, poder em Choque, +4 blocos de raio), *Sustentação* (duração de domínios/zonas, recarga/poder de Votos, −50% Sobrecarga pós-domínio).

### Habilidades Ativas das Árvores (`technique/SkillActiveTechniques.java`)

| Habilidade | Árvore | Custo (EA / Estamina CR) | Recarga | Efeito principal |
|---|---|---|---|---|
| Punho Divergente (`divergent_fist`) | Auras | 15 EA | 5 s | Prepara próximo soco com 2º impacto de energia atrasado (80% ATQ) |
| Impacto Sísmico (`aura_slam`) | Auras | 20 EA / 24 Est. | 6 s | Golpe físico em área (r 4,5–5,5), empurrão radial e Lentidão II (2 s) |
| Avanço Rompedor (`crimson_rush`) | Auras | 22 EA / 26 Est. | 7 s | Investida frontal (6,5 blocos) perfurando inimigos + Fraqueza II (2 s) |
| Punho Vampírico (`siphon_strike`) | Auras (req. Reversa) | 26 EA | 10 s | Próximo golpe (4 s) cura 15% do dano e marca 6 s; abate drena 20% da vida máx. (teto 24 HP) |
| Passo Fantasma (`phantom_step`) | Foco | 16 EA / 20 Est. | 5 s | Deslocamento instantâneo seguro até 6,5–8,5 blocos + 6 ticks i-frames + arma Investida |
| Rajada de Golpes (`keen_barrage`) | Foco | 18 EA / 22 Est. | 6 s | 3 golpes rápidos no alvo à frente com chance de crítico dobrada |
| Postura de Contra-Golpe (`focused_counter`) | Foco (req. Auras) | 20 EA / 24 Est. | 9 s | Postura de 2 s: anula o próximo golpe corpo a corpo e devolve contra-ataque ×1,8 + Lentidão IV |
| Pulso Sensorial (`sense_wave`) | Controle e Leitura | 12 EA / 14 Est. | 8 s | Revela todos os hostis em 24–40 blocos com Glowing (6 s) |

## Fase 6.5 (Bloco A): Barreira Simples, Técnica Reversa (`F`) e Votos Vinculantes

- **Barreira Simples (`ApexLogic`, slot `Z X C V`):** custo base 30 EA, recarga 16 s, raio `3,5` (`4,25` na Maestria IV+), duração `6 s + 0,75 s × (Maestria − 1) + SIMPLE_DOMAIN_DURATION`, redução `20% + 3% × (Maestria − 1) + SIMPLE_DOMAIN_REDUCTION` (teto 55%; metade contra melee comum). Sem *Barreira Móvel*, desfaz ao sair do anel.
- **Técnica Reversa (`ApexLogic`, tecla `F`):**
  - **Canalização (segurar `F`, ou toque único com *Fluxo Constante*):** base `3,0 HP/s` (`+12%` por Maestria + `RCT_HEAL_RATE` + `RCT_LOW_HP_BONUS` abaixo de 40% HP), razão base `2 EA → 1 HP` (`−10%` na Maestria III e até `−55%` com `RCT_COST`).
  - **Fluxo Constante (ápice de *Vitalidade*, Nível 65, Maestria IV, 280 TP):** liga/desliga no `F`, **desativa a regeneração de EA enquanto ativo**, cura `×1,75` a `×2,35` (Maestria I→V), gasta `×1,70` a `×1,22` EA/HP (+ manutenção `4,0→2,08 EA/s`) e, durante a **exaustão pós-Domínio**, acelera a sobrecarga (**3×**) e a recarga do Domínio (**4×**) gastando `18,4→11,2 EA/s` (antes de descontos). Limpa Veneno/Wither/Lentidão/Fraqueza com `RCT_CLEANSE`; cura aliados em `5–10` blocos com `RCT_ALLY_RANGE` (`85%` da taxa).
  - **Corpo Imortal (`RCT_AUTO_HEAL`):** cura automática de `+25% HP máx.` (mín. 4 HP) ao cair abaixo de 25% de vida, pagando 60% do custo normal de EA, recarga de 45 s.
  - **Pulso Positivo (`Shift + F`):** custo base 28 EA, recarga 7 s, raio `3,5 + RCT_PULSE_RADIUS`, dano `(9 + 0,25 × CTL) × Maestria × (1,6 + RCT_CURSE_DAMAGE)` em maldições/mortos-vivos (`×0,45` em vivos comuns), + atordoamento 1,5 s com `RCT_CURSE_STUN`.
- **Votos Vinculantes (`BindingVows`, Grau 2+, máx. 2 ativos, escala `1 + VOW_POWER`):**
  - *Revelar a Técnica:* `+15%` dano em habilidades inatas (anuncia técnica em ≤24 blocos ao entrar em combate).
  - *Juramento de Distância:* `+20%` dano a >8 blocos, `−20%` dano a <4 blocos.
  - *Pacto do Último Fôlego:* abaixo de 30% HP, `+30%` dano e `−25%` custo de EA (teto −45%).
  - *Voto do Silêncio:* bloqueia habilidades inatas durante o voto; concede `+22%` dano físico/fundamental e `−25%` custo de estamina corpo a corpo.
  - *Pacto da Barreira Aberta (requer Domínio aprendido):* desativa a contenção de saída do Domínio; concede `+6` blocos de raio (teto `26`) e `+20%` dano de acerto garantido.
  - Quebrar/desativar qualquer voto em combate dispara **Sobrecarga imediata** (reduzida em até 35% por *Restauração Plena*).

## Fase 6.5 (Bloco B): Expansão de Domínio (`B`) e 3 Professores NPC

- **Expansão de Domínio (`DomainLogic`, `ActiveDomains`, tecla `B`):**
  - **Requisitos:** nó *Expansão de Domínio* (`DOMAIN_LEARNED`, Nível 50+, RSV 20+), técnica inata desperta, fora de Sobrecarga e não Corpo Restringido.
  - **Custo:** `60%` da EA máxima (mín. `80 EA`, `−10%` na Maestria III, reduzido por *Pacto do Último Fôlego*).
  - **Raio / Duração / Recarga:** raio `12 + DOMAIN_RADIUS` (teto `20` blocos), duração `10 s + 1 s × (Maestria − 1) + DOMAIN_DURATION`, recarga `120 s` (`−20%` na Maestria V, reduzida por `DOMAIN_COOLDOWN` e árvore de classe).
  - **Acerto garantido (1×/s para as 15 famílias inatas):** dano base `(4,5 + 0,14 × CTL + 0,04 × RSV) × Maestria × (1 + BARRIER_POWER)` + efeito temático da família. **Anulado** por *Barreira Simples* ativa e pela **imunidade natural de Corpo Restringido**.
  - **Choque de Domínios:** `Refinamento = Maestria + CTL/25 + DOMAIN_CLASH × 4 + Ímpeto/1000`; diferença `≥ 10%` esmaga o domínio rival (Sobrecarga no perdedor); diferença `< 10%` anula os acertos garantidos de ambos.
  - **Pós-domínio:** Sobrecarga reduzida em até `50%` por *Mente Inabalável* (`DOMAIN_OVERLOAD_CUT`) + corte de *Restauração Plena*.
- **10 Side-Quests da Escola Jujutsu (`MentorQuests`, exibem `!` azul acima do NPC e aparecem em Missões → `Secundárias`):**
  - *Atsuya Kusakabe (Barreira Simples):* Nível 25 + RSV 20 → 10 bloqueios/aparadas → `SIMPLE_DOMAIN_LEARNED` (+400 XP, +80 TP, +20 Fama).
  - *Shoko Ieiri (Técnica Reversa):* Nível 35 + CTL 30 (humanos/receptáculos) → 10 abates Grau 3+ → `RCT_LEARNED` (+800 XP, +150 TP, +35 Fama).
  - *Yuki Tsukumo (Expansão de Domínio):* Nível 50 + RSV 20 + Maestria IV na inata → 3 abates Grau 1+ → `DOMAIN_LEARNED` (+1.500 XP, +300 TP, +60 Fama).
  - *Satoru Gojo (pós-Cap. 1 + Nível 12):* 20 técnicas em combate → +600 XP, +120 TP, +40 Fama.
  - *Megumi Fushiguro (pós-Cap. 1):* 8 abates Grau 3+ → +450 XP, +90 TP, +30 Fama.
  - *Nobara Kugisaki (pós-Cap. 1):* 12 hostis exorcizados → +400 XP, +80 TP, +25 Fama.
  - *Yuji Itadori (pós-Cap. 1):* 25 golpes reforçados → +400 XP, +80 TP, +25 Fama.
  - *Maki Zenin (pós-Cap. 1):* 15 bloqueios/aparadas → +450 XP, +95 TP, +30 Fama.
  - *Toge Inumaki (pós-Cap. 1):* 25 técnicas em combate → +450 XP, +90 TP, +30 Fama.
  - *Panda (pós-Cap. 1):* 10 hostis exorcizados → +450 XP, +90 TP, +30 Fama.

## Sugestões da Fase 5 (revisão)

### Escolhas de diálogo com Karma (`DialogChoices`)

| Escolha | Onde | A (Escola) | B (renegado) |
|---|---|---|---|
| `megumi_civilians` | `ch1_q05`, falar com Megumi | +6 | −6 |
| `nanami_mahito` | `ch2_q10`, falar com Nanami | +6 | −6 |
| `kurogane_offer` | livre, depois do Cap. 1 | +8 | −10 |
| `junpei_first` | `jp_q02`, falar com Junpei | +5 | −5 |
| `junpei_final` | `jp_q06`, falar com Junpei | +12 (`junpei_redeemed`) | −12 (`junpei_fallen`) |

Cada escolha vale uma vez por personagem. A conclusão da missão ainda soma o `Karma.STORY_QUEST` (+8) de sempre.

### Interlúdio — Arco do Junpei (`jp_q01..jp_q06`, depois de `ch2_q12`)

| Missão | Objetivos | XP | Pontos |
|---|---|---|---|
| `jp_q01` Rumores na Escola Abandonada | falar com Nanami; chegar ao pátio (r 10) | 900 | 2 |
| `jp_q02` O Garoto do Pátio | falar com Junpei (escolha) | 700 | 1 |
| `jp_q03` Corredores Infestados | chegar ao corredor (r 8); 8 maldições | 1.100 | 2 |
| `jp_q04` Treino no Pátio | falar com Junpei; 12 técnicas; 6 esquivas | 1.000 | 2 |
| `jp_q05` A Maldição do Ginásio | falar com Junpei; chegar ao ginásio (r 8); chefe | 1.800 | 6 |
| `jp_q06` A Escolha de Junpei | falar com Junpei (escolha final); falar com Nanami | 1.200 | 3 |

- **Maldição do Ginásio (`QuestWorld.GYM_BOSS_*`):** 320 HP, 13 de dano, escala 1,8, Grau 1, barra de chefe. As maldições do corredor usam os números das missões urbanas do Cap. 2 (65 HP, 8,5 de dano, armadura 4, Grau 2).
- Durante o Arco, os cenários fixos da Escola Abandonada não despertam (a missão povoa o prédio); a arena do Metrô continua normal.

### Maldições de cenário e navegação

- **Abandono:** maldição de cenário sem jogador a **48 blocos** por **3.600 ticks (3 min)** some (`CityEncounters.IDLE_*`); checagem a cada **100 ticks** por maldição. A recarga do cenário continua em 5 min.
- **Placas:** 9 cruzamentos (eixos −64, 0, +64), na esquina sudeste; direção em 8 setores de 45° (`CityNav`).

## Fase 5 — Bloco 3 (Capítulo 3: Evento de Intercâmbio de Kyoto + Pista de Corrida)

### Delegação de Kyoto (`SparringEvents` — Pista de Corrida a Leste da Escola)

| NPC | HP | Dano | XP | TP | Ienes | Golpe Assinatura |
|---|---|---|---|---|---|---|
| Kasumi Miwa (`NPC_MIWA`) | 165 | 9,5 | 280 | 60 | ¥ 380 | Saque Rápido (Novo Estilo Sombra) |
| Mai Zenin (`NPC_MAI`) | 185 | 10,5 | 330 | 70 | ¥ 440 | Disparo Amaldiçoado à distância |
| Noritoshi Kamo (`NPC_KAMO`) | 210 | 11,5 | 380 | 82 | ¥ 520 | Sangue Perfurante (média distância + Fraqueza) |
| Aoi Todo (`NPC_TODO`) | 260 | 13,5 | 460 | 100 | ¥ 640 | *Boogie Woogie* (troca de posição + impacto pesado) |

### Capítulo 3 (`ch3_q01..ch3_q10`, depois de `jp_q06`)

| Missão | Objetivos | XP | Pontos |
|---|---|---|---|
| `ch3_q01` Chegada de Kyoto | falar com Yaga; falar com Todo (escolha `todo_question` ±5 Karma) | 1.000 | 2 |
| `ch3_q02` Ecos da Escola Abandonada | falar com Nanami; falar com Yuji (diálogo reativo ao desfecho do Junpei) | 900 | 2 |
| `ch3_q03` Abertura: Lâmina de Kyoto | falar com Miwa; vencer Sparring contra Miwa | 1.200 | 3 |
| `ch3_q04` Orgulho dos Zenin | falar com Maki (escolha `zenin_pride` ±6 Karma); vencer Sparring contra Mai | 1.300 | 3 |
| `ch3_q05` Prova de Exorcismo em Equipe | chegar ao norte da Pista; 10 maldições Grau 2/1 | 1.400 | 3 |
| `ch3_q06` Sangue e Disciplina | falar com Kamo; vencer Sparring contra Kamo (`major`) | 1.600 | 6 |
| `ch3_q07` Irmão de Combate | falar com Todo; vencer Sparring contra Todo (`major`) | 1.800 | 6 |
| `ch3_q08` A Cortina sobre a Escola | falar com Gojo; perímetro sul da Pista; 8 invasores (+2 se `junpei_fallen`) | 1.600 | 3 |
| `ch3_q09` Invasor da Floresta: Hanami | falar com Todo; clareira a leste da Pista; derrotar **Hanami** (`major`) | 2.200 | 6 |
| `ch3_q10` Recomendação a Grau 1 | Nível 30; falar com Diretor Yaga (`major` — Promoção a **Grau 1**) | 2.400 | 6 |

- **Pontos de história do Capítulo 3:** **40** pontos (total da história inteira: **115** pontos — Cap. 1: 19, Cap. 2: 40, Interlúdio: 16, Cap. 3: 40).
- **Consequência do desfecho do Junpei em `ch3_q08`:** com `junpei_redeemed`, aviso prévio restaura HP/EA, aplica Resistência I (15 s) e concede `+25 Fama` extra; com `junpei_fallen`, a emboscada recebe `+2` maldições extras e concede `+300 XP` e `+¥ 400` adicionais.
- **Chefe Hanami (`QuestWorld.HANAMI_*`):** `620 HP`, `16` de dano, armadura `8`, escala `1,35`, Grau Especial, Boss Bar, **Raízes Amaldiçoadas** (enraizamento + impacto), **Feixe do Botão Floral** (longa distância + Veneno) e **Expansão de Domínio Inimiga** abaixo de 45% HP.
- **Promoção a Grau 1 (`ch3_q10`):** `StoryFlags.CHAPTER_3_COMPLETED`, `Grade.GRADE_1`, `+¥ 3.500` e `+120 Fama`.

## Fase 6A (Etapas 1 e 2) — Clãs Canônicos, Origens de Receptáculo, Árvore de Técnica e DR PvP

### Clãs Canônicos e Origens de Receptáculo (`Origins`)

| Origem / Clã | Raça | Pontos iniciais | Técnica | Bônus exclusivos |
|---|---|---|---|---|
| `Inumaki` | Humano | +1 RSV, +3 CTL, +2 PER | Fala Amaldiçoada | +10% controle, +0,5 s silêncio, −15% recuo vocal |
| `Zenin` | Humano | +2 FOR, +3 AGI, +1 CTL | Projeção | +10% dano físico c/ Reforço, −15% estamina na Esquiva |
| `Gojo` | Humano | +2 RSV, +3 CTL, +1 PER | Ilimitado | −12% custo de EA, Seis Olhos (contorno a 32 blocos) |
| `Kamo` | Humano | +1 FOR, +3 RES, +2 CTL | Manipulação de Sangue | +12% cura/regeneração, −50% dano de veneno |
| `Maldição Especial` (`VESSEL_SPECIAL_CURSE`) | Receptáculo | +3 pontos livres | Pool humana (sem Santuário) | Aceita Dado do Destino; Selo < 30% HP (×1,20) |
| `Receptáculo do Sukuna` (`VESSEL_SUKUNA`) | Receptáculo | +2 FOR, +1 RES, +2 RSV, +1 CTL | **Santuário** (exclusivo) | Imune a Veneno; +10% golpe físico c/ Reforço; Selo < 30% HP (×1,22); +5% custo de EA; Sobrecarga 125% |

- `Santuário` (`SHRINE`) não faz parte do pool aleatório dos humanos nem das maldições (`ROLL[SHRINE] = 2`), sendo exclusivo do `Receptáculo do Sukuna`.
- `POOL_CURSE` (Maldição Sem Tipo) sorteia 70% comuns (`Boneco de Palha`, `Proporção`, `Construção`) e 30% raras (`Chamas da Calamidade`, `Plantas da Calamidade`, sem bônus elemental de Desastre).
- **PvP / Sparring XP:** acertos contra jogadores adversários ou NPCs de Sparring rendem **×1,5 XP** de técnica/maestria (`PVP_SPARRING_XP_MULT`).

### Árvore da Técnica por Pontos (`TechniqueTree`)

- Substitui Ranks I–V nas **técnicas inatas** (fundamentos, Barreira Simples, Reversa e Domínio mantêm maestria I–V).
- **Níveis de Técnica:** **1 a 16** (XP total acumulado até Nv 16 = `4.500`). Cada nível acima de 1 concede **+1 Ponto de Técnica** (máximo **15 pontos**) e **+1,5% de potência** (teto **×1,225** no Nv 16).
- **9 Nós (15 pontos no total):**
  - **Ativas (6):** Nó 0 inicial (`0 PT`) → Nó 1 e Nó 2 (`1 PT` cada) → Nó 3 e Nó 4 (`2 PT` cada) → Nó 5 / Técnica Máxima (`3 PT`, requer Nó 3 ou Nó 4 + **Grau 2+**).
  - **Passivas (3):** Passiva Base (`1 PT`, requer Nó 0 — ativa efeitos da Passiva I de cada uma das 11 famílias), Passiva II — Eficiência de Fluxo (`2 PT`, −10% custo e −10% recarga na inata), Passiva III — Despertar da Técnica (`3 PT`, +12% potência na inata e +15% duração de controle).
- **Passivas Base (Nó 6) das 11 famílias:** Fala (`+15%` em alvos atordoados/silenciados), Projeção (`+8%` velocidade), Ilimitado (`−8%` dano de projéteis), Manipulação de Sangue (`+10%` regeneração), Boneco de Palha (`+15%` em alvos marcados), Santuário (`+10%` em alvos <50% HP), Proporção (`+10%` corpo a corpo em alvos com Fraqueza ou em Crítico/Impacto), Construção (`−8%` dano direto corpo a corpo), Boogie Woogie (Fuga Instintiva `<25% HP` c/ recarga 60 s), Chamas (`+15%` em alvos em chamas), Plantas (Fotossíntese sob o céu de dia).
- **Redistribuição (`RESPEC`):** `100 TP` no Survival (gratuito no Criativo). Máscaras desbloqueadas são preservadas por família inata (`techniqueTreeMasks`).
- **Barras duplas:** 2 barras de 4 slots (`Z X C V`), alternáveis com a tecla `H` (`SWITCH_BAR`) ou botão na aba **Técnicas**, com indicadores de recarga da barra inativa no HUD.

### Retornos Decrescentes (DR) em PvP (`CrowdControlLogic`)

- Categorias independentes: **Atordoamento (`STUN`)**, **Enraizamento (`ROOT`)** e **Silêncio/Cegueira (`SILENCE`)**, em janela de **15 s (`300 ticks`)** aplicável a alvos `ServerPlayer` (mobs PvE sofrem 100%).
- **Duração por aplicação dentro da janela:** 1ª `100%` → 2ª `50%` → 3ª `25%` → 4ª+ **Imune (`0 ticks`)** até a janela de 15 s expirar.

## Fase 6A (Etapa 3) — Identidade PvP das 4 famílias reaproveitadas (`logic/InnateKits`)

| Família | Recurso | Regras |
|---|---|---|
| Fala Amaldiçoada | **Eco** (marca, máx. 3, 8 s) | Comandos em cone exigem **linha de visão**; cada acerto +1 Eco. *Torça!* (alvo único, 10 blocos) e *Morra!* consomem: **+20%/Eco**. |
| Boogie Woogie | **Ritmo** (no conjurador, máx. 3, some em 5 s) | +1 por troca, Pedra ou Finta. *Vibraslap* consome: troca com até **1 + Ritmo** inimigos (raio 8), **+25%/Ritmo**. |
| Chamas da Calamidade | **Calor** (marca, máx. 5, 6 s, **some na água/chuva**) | +1 por acerto de chama (Brasa, Erupção, Gêiser, pulso da Muralha); Meteoro +2. *Pira* (raio 8) detona: `50% dano base + 2,5 × Calor × escala`. Sem Calor não fere. |
| Plantas da Calamidade | **Semente Parasita** (marca, máx. 3) | *Botões* +1; floresce em **3 s**: `2,5 × acúmulos × escala` de dano e cura o dono em **50%** do dano causado. |

| Técnica | Antes | Agora |
|---|---|---|
| Pare! | silêncio 2 s | **atordoa 1,5 s** (`controlTicks`) + Eco |
| Exploda! | dano em cone | + empurrão 0,9 + Eco (recuo vocal 1,5) |
| Despenque! | dano em cone | **×1,5 em alvos no ar**, crava no chão (vel. −1,4) |
| Torça! | cone | **alvo único** 10 blocos, consome Eco, recuo 2 |
| Durma! | silêncio 2 s | **sono 3 s** (cegueira + parado + silêncio; DR de atordoamento); jogador **acorda ao sofrer dano** |
| Morra! | recuo 4 | recuo **4 + 1,5 por jogador atingido** (×0,85 Inumaki), consome Eco, **voz rouca 2 s** (auto-silêncio) |
| Troca Cruzada | troca + dano | vira o conjurador de frente; **jogador atingido fica de costas** (mobs: atordoados 1 s) |
| Combo da Troca | troca + dano | lança o alvo (vel. +0,75) |
| Palma Finta | crítico +40% | + palma falsa audível (som/brilho) e Ritmo |
| Vibraslap | troca + dano | trocas em cadeia (ver Ritmo) |
| Erupção | instantânea | **aviso de 0,75 s**, dano ×1,25, lança (vel. +0,55) |
| Gêiser | AoE no ponto | AoE raio 3 **em volta de si** + lançamento vertical 1,15 + queda lenta 2,5 s (fuga) |
| Muralha de Chamas | zona em si | zona raio 4,5 **no ponto mirado** (12 blocos), pulso aplica Calor |
| Meteoro Máximo | instantâneo | **aviso de 1,5 s**, raio 6, alcance 20, dano ×1,25, +2 Calor |
| Raízes | instantâneas | **brotam após 0,5 s** (aviso no chão) |
| Campo de Flores | fraqueza | + lentidão I nos inimigos; **dono cura 1 HP/pulso** dentro |
| Esfera de Madeira | AoE raio 4,5 | raio 2,5, **×1,3 em alvos presos/lentos**, empurrão 1,3 |
| Muralha de Madeira | −30% dano | + **rompe raízes/atordoamento**, mas lentidão I própria por 4 s |
| Feixe Solar | AoE no ponto | **linha de 20 blocos** (largura 1,5) que atravessa; ×1,25 de dia sob o céu |

**Polimento da Etapa 3:** Eco com Passiva I = 320 ticks (16 s); Calor inicial 2 (Passiva I, só na 1ª aplicação); Semente com Passiva I sob o sol = 40 ticks; Fuga Instintiva +1 Ritmo; imunidade pós-sono 60 ticks (`InnateKits.SLEEP_IMMUNITY_TICKS`). Teto de teste: Morra! com Eco ×3 < 70 e Pira com Calor ×5 < 70 (escala 3,0).

## Fase 6A (Etapa 4) — Técnicas de clã (`logic/InnateKits`)

| Família | Recurso | Regras |
|---|---|---|
| Projeção | **Quadros** (conjurador, máx. 3, 5 s / 8 s Passiva I) | +1 por avanço que acerta; avanço que erra: raiz própria 0,5 s. Congelar: `15 + 10 × Quadros` ticks (÷2 em jogador com Reforço). Ricochete +15%/Quadro; Mach +25%/Quadro (gasta). |
| Ilimitado | Infinito (4 s) | Dano direto ×0,5; custo `1,5 EA × vida bloqueada` (×0,75 Passiva I); sem EA o Infinito cai. Azul marca 3 s; Vermelho ×1,4 em marcado. Azul, Vermelho e Roxo físicos: ver seção "Ilimitado físico"; Azul Máximo: ver "Técnicas máximas físicas". |
| Manipulação de Sangue | **Sangramento** (marca, máx. 5) | Tique 1 s: `0,6 × acúmulos × escala`, −1 acúmulo por tique (total máx. 15 × 0,6 × escala). Convergência −2 vida, Escala −3 vida; sangue comprimido ×1,35 por 5 s. Passiva I: cura 20% do dano do sangramento. |

## Fase 6A (Etapa 5) — Sem clã e Receptáculo (`logic/InnateKits`)

| Família | Recurso | Regras |
|---|---|---|
| Boneco de Palha | **Pregos** (marca, máx. 5) | 10 s (15 s Passiva I); expirar explode a 50%. Ressonância: alcance 32, `×(1 + 0,25 × Pregos)`. Máxima: +silêncio 20 ticks. |
| Santuário | — | Clivar `+6% vida máx. (teto +12)`; Investida ×1,3 abaixo de 30% de vida; Fuga aviso 15 ticks ×1,25; Malha 60 ticks (raio 3,5); Sukuna ×1,15. |
| Proporção | **Ponto 7:3** (marca, 1) | 100 ticks (160 Passiva I); técnica/golpe no marcado = crítico ×1,5 e consome. |
| Construção | — | Bala Oculta ×1,5 em flanco; Barricada 80 ticks (120 Passiva I); Estrepes 100 ticks (raio 3, lentidão I); Perfurador 24 blocos. |

## Áudio (Fase 6B): perfil por tipo de som (`SfxLogic`)

| Tipo | Volume (alcance = 16 × volume, em blocos) | Variação de pitch (±) |
|---|---|---|
| UI | 1,0 (16) | 0,02 |
| Leve | 0,9 (14) | 0,12 |
| Pesado | 1,2 (19) | 0,07 |
| Conjuração | 1,0 (16) | 0,06 |
| Ambiente | 0,6 (10) | 0,03 |
| Explosão | 1,8 (29) | 0,08 |
| Grande (Black Flash) | 2,0 (32) | 0,04 |

Se o pitch sortear quase o mesmo valor da reprodução anterior do mesmo som (menos de 30% da variação), o desvio é espelhado, evitando repetição audível em combos rápidos.

### SFX sintetizados do Ilimitado e do Kokusen (`tools/sfx_producer`)

| Som | Tipo | Duração | Onde toca | Multiplicador de volume |
|---|---|---|---|---|
| `limitless_blue_charge` | Conjuração | 0,9 s | Azul nasce (×1,2; Máximo ×2,0) e implode (×1,6; Máximo ×2,4) | ver coluna anterior |
| `limitless_blue_loop` | Ambiente | laço 2,0 s | enquanto o Azul existe (entrada em 5 ticks); Máximo ×1,6 e pitch ×0,84 | 1,0 |
| `limitless_red_charge` | Conjuração | 0,8 s | início da carga do Vermelho (15 ticks) | 1,0 |
| `limitless_red_impact` | Explosão | 1,7 s | impacto do Vermelho | 2,0 |
| `limitless_purple_charge` | Conjuração | 1,5 s | carga do Roxo Oco (30 ticks) | 1,4 |
| `limitless_purple_fire` | Explosão | 2,6 s | disparo do Roxo Oco | 2,0 |
| `black_flash` | Grande | 1,3 s | Kokusen (cliente, `VfxFeel.impact`, + camada grave) | 1,0 |

Todos: Vorbis mono 44100 Hz, pico -1 dBFS, ≥3 camadas, sem silêncio no início.

### Sons por técnica (`logic/TechSounds`)

| Item | Valor |
|---|---|
| Conjuração | 1 som por (família, habilidade), no peito do conjurador (y + 0,6), volume do tipo; Azul, Vermelho, Azul Máximo, Roxo, Supernova, Fuga e Meteoro ficam com o som da própria entidade |
| Impacto | 1 som por técnica e tick no alvo (área com 10 alvos não empilha), volume × 0,8; famílias com impacto próprio: Fala, Projeção, Sangue, Boneco de Palha e Plantas |
| Produção | 39 presets de família em `tools/sfx_producer/presets_families.py` (46 sons no total, mono 44,1 kHz, pico ≈ −1 dBFS) |

## Treino guiado no Boneco (Fase 6B)

| Desafio | Meta | Tempo limite | S / A / B (s) | TP (1ª vez) |
|---|---|---|---|---|
| 1 Ritmo | 15 golpes | 40 s | 10 / 14 / 20 | 10 |
| 2 Força | 4 golpes pesados/críticos | 45 s | 10 / 16 / 24 | 15 |
| 3 Kokusen | 1 Raio Negro | 90 s | 15 / 30 / 50 | 25 |

## Animações e auras (Fase 6B, Etapa 3)

| Item | Valor |
|---|---|
| Intervalo mínimo entre animações de corpo | 5 ticks (Domínio ignora) |
| Duração: conjurar / selo / carga / Domínio | 0,5 s / 0,6 s / 0,7 s / 1,6 s |
| Duração: recuo (frente, esquerda, direita) / esquiva / vitória | 0,4 s / 0,4 s / 1,2 s |
| Duração: jab / gancho / pesado / finalizador | 0,3 s / 0,4 s / 0,45 s / 0,6 s |
| Frame de impacto (VFX dispara nele) | conjurar e selos 2 t · carga 10 t · Domínio 4 t · vitória 6 t · jab 2 t · gancho 3 t · pesado 4 t · finalizador 5 t |
| Transição entre animações | 3 ticks |
| Força da aura pela EA | 45% (vazia) a 100% (cheia), em quartos |
| Pulso ao ligar o reforço | +90% decaindo em 450 ms |

### VFX em camadas (padrão do projeto)

| Efeito | Duração | Tremor (0 bloco) | Alcance do tremor/FOV | FOV no pico | Som |
|---|---|---|---|---|---|
| Selo / conjurar | 500 / 380 ms | — | — | — | — |
| Golpe pesado (crítico ×0,7) | 420 ms | 1,1 | 18 blocos | +4° | CE pesado + grave |
| Kokusen | 700 ms | 2,2 | 28 blocos | +7° | Kokusen + grave |
| Punho Divergente | 650 ms (2º impacto a 30%) | 0,5 → 1,0 | 12 → 16 blocos | +3° | CE leve → CE pesado |
| Expansão de Domínio | 1500 ms | 2,4 | 40 blocos | +10° | ativação + grave |
| Esquiva | 320 ms | — | — | — | — |
| Vitória | 1200 ms | — | 16 blocos | +2° | desbloqueio |
| Fim de combo | 450 ms | 0,7 | 14 blocos | +3° | CE leve + grave |

- Queda pela distância: `1 - easeInQuad(dist/alcance)`. FOV abre em 20% do tempo (easeOutBack) e volta em easeOutExpo (520 ms); desligado com reduzir movimento.
- Limites: 48 efeitos e 384 partículas próprias ao mesmo tempo; envio só a até 64 blocos; partículas contínuas de aura a até 32 blocos, escaladas pela opção de partículas.

### Polimentos de impacto e técnicas no VFX novo (Etapa 4)

| Item | Valor |
|---|---|
| Hitstop pelo VFX (a até 16–24 blocos) | pesado 60 ms · Divergente 60 ms · fim de combo 70 ms · Kokusen 140 ms |
| Quadro negativo do Kokusen | 35 ms branco + 55 ms preto/vermelho (a até 16 blocos) |
| Recuo lateral | golpe a mais de ~53° da frente ou das costas |
| Rachaduras no chão | 3,2 s; brilho nos primeiros 0,9 s; procura chão até 3 blocos abaixo; 12 ao mesmo tempo |
| Rastro do soco | some 220 ms depois do impacto |
| Linhas de velocidade | 220 ms |
| Câmera do Domínio | 1,4 s, raio 4,6 → 3,4 blocos, giro de 60° |
| Intensidade dos efeitos | baixa 45% · média 75% · alta 100% (tremor, FOV, partículas próprias, camadas extras) |
| Vanilla nas técnicas antigas | ~40% da contagem anterior |
| Modelo GeckoLib por conjuração | 1, por 14 ticks (30 no Gêiser/Pira e Campo de Flores); Azul, Azul Máximo, Vermelho, Roxo, Meteoro, Fuga e Supernova usam renderer próprio |

## Ilimitado físico: Vazio Roxo (`logic/HollowPurpleLogic`, `HollowPurpleEntity`)

| Item | Valor |
|---|---|
| Carga | 30 ticks a 3 blocos dos olhos, seguindo a mira; Lentidão II leve (amplificador 1, −30%) no conjurador |
| Voo | 100 ticks a 0,9 bloco/tick (90 blocos), linha reta na mira do fim da carga |
| Hitbox | 5×5×5 (raio 2,5 a partir do centro) |
| Dano | pulso a cada 2 ticks: 0,4167 × dano da técnica (área) = `TELEGRAPH_MULT / 3`; no máximo 3 pulsos por alvo (`MAX_HITS_PER_TARGET`, até 48 alvos por disparo), total 1,25 × dano. Antes: 1,0 a cada 4 ticks sem teto (5 a 8 pulsos num alvo lento = 5× a 8×) |
| Túnel | esfera de raio 3; só a casca frontal (dentro da esfera atual e fora da anterior); `setBlock(AIR, 2)`, sem drop; pula ar e indestrutíveis; teto 256 blocos/tick; some se a frente entrar em chunk não carregado; nunca quebra dentro da Escola Jujutsu nem da Pista (vale também para o Vermelho) |
| Visual (cliente) | raio 2,6 com easeOutBack ao nascer e easeInQuad nos 10 ticks finais; tremor 3,5 no disparo e 1,1 a cada 2 ticks de voo, zerando a 48 blocos |

## Ilimitado físico: Azul e Vermelho (`logic/LimitlessOrbLogic`, `BlueOrbEntity`, `RedOrbEntity`)

| Item | Valor |
|---|---|
| Azul: posição e duração | ponto da mira (16 blocos × alcance), 1 bloco acima; 80 ticks |
| Azul: atração | hostis num raio de 10; puxão 0,06 → 0,55 bloco/tick com (1 − d/10)², nunca passa do centro; 55% da velocidade antiga fica |
| Azul: esmagamento | núcleo de raio 1,8; a cada 5 ticks 0,2 × dano (área) e marca do Azul (3 s); o tick da conjuração já esmaga |
| Azul: implosão | tick 75: 0,8 × dano em raio 4 e puxão de 0,9 bloco/tick |
| Vermelho: carga | 15 ticks presa à frente da mão (1,1 à frente, 0,35 à direita) |
| Vermelho: voo | 2,4 blocos/tick, até 40 ticks; colisão amostrada a cada 0,5 bloco (blocos sólidos e hostis, folga 0,6) |
| Vermelho: explosão | 1 × dano (×1,4 se consumir a marca do Azul) em raio 5; empurrão 2,2 na origem (metade na borda) + 0,45 para cima; blocos em raio 4 (`setBlock(AIR, 2)`, sem drop) |
| Vermelho: parede | até 12 ticks depois do empurrão, bater numa parede dá 0,4 × dano (uma vez por alvo; era 0,6) |
| Visual (cliente) | Azul: tremor 2,2 na implosão; Vermelho: FOV kick 2,5 na carga e 5 no disparo, tremor 5 no impacto (alcance 44) e 3 anéis de choque escalonados em 2 ticks |

## Técnicas máximas físicas (`logic/CataclysmLogic`, `LimitlessOrbLogic`, entidades em `technique/`)

| Item | Valor |
|---|---|
| Azul Máximo (`BlueOrbEntity`, Máximo) | ponto da mira (16 × alcance), 1,5 acima; 60 ticks; atração em raio 14 (puxão 0,06 → 0,7); núcleo 4,5 esmaga a cada 10 ticks com 0,75 × o dano do pulso (era 1,0); implosão no tick 54: 2,0 × pulso em raio 6 e cratera de raio 3; visual ×2,2 |
| Meteoro (`MeteorEntity`) | nasce 28 blocos acima e 10 atrás do ponto mirado; cai em 30 ticks (easeInQuad); explosão igual à antiga (raio 6, ×1,25, +2 Calor) e cratera de raio 3,5 |
| Fuga (`FugaArrowEntity`) | carga de 15 ticks na mão; flecha a 2,5 blocos/tick até o ponto mirado (teto 24 ticks), colisão a cada 0,5 bloco (folga 0,5); explosão igual à antiga (raio 5,5, ×1,25, fogo 5 s); não quebra blocos |
| Supernova (`SupernovaEntity`) | 6 orbes giram em volta do conjurador por 10 ticks e explodem onde ele estiver: dano × (1,35 se comprimido) em raio 5 × alcance, 3 de Sangramento |
| Visual (cliente) | Meteoro: tremor crescendo nos últimos 10 ticks, tremor 6 e FOV 9 no impacto (alcance 56); Fuga: FOV 2 na carga, 5 no disparo, tremor 4,5 no impacto; Supernova: tremor 3,2; Azul Máximo: tremor 4,5 e FOV 7 na implosão |

## Revisão do balanceamento 6B (`PvpBalanceTest.physicalTechniquesStayOnTheCurve`)

Dano total de um alvo que recebe a técnica inteira, em múltiplos do dano base da técnica (Maestria e atributos à parte). A regra da curva: finalizadoras (habilidade 5) ≤ 18 e a maior no máximo 1,25 × a menor; Azul ≤ 8, Vermelho ≤ 13, Azul Máximo ≤ 14.

| Técnica | Antes | Agora | Mudança |
|---|---|---|---|
| Vazio Roxo | 14 × N pulsos, sem teto | 17,5 (1,25 × 14) | pulso a cada 2 ticks, 0,4167× por pulso, 3 pulsos por alvo |
| Meteoro | 16,25 | 16,25 | nenhuma |
| Fuga | 16,25 | 16,25 | nenhuma |
| Supernova | ≈ 15,75 (12,15 + Sangramento 3,6) | ≈ 15,75 | nenhuma |
| Azul Máximo | 16,0 (6 × 1,0 + 2,0) × 2 | 13,0 (6 × 0,75 + 2,0) × 2 | esmagamento do núcleo 1,0 → 0,75 × pulso |
| Azul | 7,6 | 7,6 | nenhuma |
| Vermelho | 14,0 ((1,4 + 0,6) × 7) | 12,6 ((1,4 + 0,4) × 7) | parede 0,6 → 0,4 × dano |
| Convergência | dentro da curva | dentro da curva | nenhuma (o problema era o crash) |

## Regra de servidor e desempenho

| Item | Valor |
|---|---|
| `/gamerule sorcerersBlockBreaking` | padrão `true`; `false` desliga toda quebra de blocos das técnicas (túnel do Roxo, crateras do Vermelho, Meteoro e Azul Máximo) |
| Orçamento da arena (GameTest) | 4 Gojos com Azul + Vermelho + Roxo e 40 zumbis: média de tick < 50 ms (medido: 10 a 17 ms com os outros testes rodando juntos) |

## Fase Final — Etapa 1

### Lote A: HUD e sons
| Item | Valor |
|---|---|
| Título de região (`WorldSites.REGION_TITLE_COOLDOWN`) | 600 ticks (30 s) por região; em combate só a linha da action bar |
| Histerese ao sair da Escola (`SiteLayout.INSTITUTE_EXIT_MARGIN`) | 3 blocos |
| Som do desafio concluído | toast só em missão que promove (`grade != NONE`); secundárias, Quadro, Cortina e Sparring usam o som leve (orbe de XP) |
| Pilha vertical sob a mira (`HudAnchor`) | Kokusen +19, Perigo +27, Lock-on +36 px |

### Lote B e C: XP, dificuldade e Talismã
| Dificuldade (`Difficulty`) | XP | Yen (ganhos) | Fama | Vida inimiga | Dano inimigo | Itens do mod |
|---|---|---|---|---|---|---|
| Calouro | ×1,5 | ×1,5 | ×1,25 | ×0,7 | ×0,6 | ×1,5 |
| Feiticeiro (padrão) | ×1,0 | ×1,0 | ×1,0 | ×1,0 | ×1,0 | ×1,0 |
| Veterano | ×0,8 | ×0,75 | ×0,85 | ×1,4 | ×1,35 | ×0,75 |
| O Mais Honrado | ×0,8 | ×0,75 | ×0,85 | ×1,4 | ×1,35 | ×0,75 + Permadeath |

- Pontos de atributo da história: ×1 em todas as dificuldades. Itens: a fração vira chance (`Difficulty.scaleCount`), mínimo 1.
- XP final = `max(1, round(base × XP da dificuldade × 2 com o Talismã ativo))` (`Progression.grantXp`).
- Talismã da Fortuna (`FortuneLogic`): +12.000 ticks (10 min) de XP ×2 por uso, acumula, só corre com o jogador no mundo. Fontes: Mahito e Hanami (1 vez cada) e o Quadro (2% Grau 2 ou menor, 3% Grau 1, 4% Semi-Especial+).
- Tempo de campanha: `campaignTicks` somado a cada passo de 5 ticks; mostrado na Ficha em HH:MM:SS.

### Lote D: nível recomendado (`logic/RecommendedLevel`)
Nível recomendado = menor L com **TTD ≥ 1,5 × TTK**. Tabela calculada uma vez na carga da classe (4 dificuldades × história, side-quests e graus do Quadro).

| Modelo | Valor |
|---|---|
| Pontos do jogador de referência | `defaultPoints(L, grau) + pontos de história anteriores`, ÷3 em FOR/RES/AGI (com retornos decrescentes) |
| Vida / armadura | 20 + RES × 1,5 / 2 + 4 × grau + RES × 0,15 |
| Golpe | arma 6 + 4 × grau + FOR × 0,22, ritmo 1,6 × (1 + AGI × 0,014), 80% de acerto |
| Técnica de referência | 10 × escala física, a cada 4 s |
| Inimigo | 15% dos golpes acertam (até 3 ao mesmo tempo); especial telegrafado 50%; Domínio = dano × duração / (duração + recarga) |
| Ondas | dano em área: DPS do jogador ×1,5 |
| Hostis naturais | zumbi 20 HP / 3 ATQ / 2 armadura × grau (`MobGrades`) × `levelHealthScale`/`levelDamageScale` |
| Missão sem combate | herda a anterior na história ou o objetivo LEVEL; side-quest usa o nível mínimo dela; Quadro usa o nível em que a história dá o grau |
| Cor do rótulo | verde ≥ recomendado; amarelo até 3 abaixo; vermelho abaixo disso |

| Missão (Feiticeiro) | Nv. rec. | Calouro | Veterano/Honrado |
|---|---|---|---|
| ch1_q04 (4 maldições) | 1 | 1 | 5 |
| ch1_q05 Portador de Dedo | 5 | 1 | 13 |
| ch1_q06 Promoção Grau 3 | 6 | 6 | 13 |
| ch2_q02 / q05 / q08 (ondas) | 11 / 13 / 14 | 6 | 24 / 26 / 28 |
| ch2_q10 Mahito | 18 | 6 | 35 |
| ch2_q12 Promoção Grau 2 | 20 | 20 | 35 |
| jp_q05 ginásio | 20 | 20 | 50 |
| ch3_q09 Hanami | 28 | 20 | 71 |
| ch3_q10 Promoção Grau 1 | 30 | 30 | 71 |
| Quadro Grau 4 / 3 / 2 / 1 / Semi / Especial | 1 / 6 / 20 / 30 / 70 / 90 | igual | 1 / 13 / 35 / 71 / 71 / 90 |

### Lote D: chefes (`logic/EnemyStats`, fonte única com `QuestWorld`)
| Chefe | Antes | Agora |
|---|---|---|
| Portador de Dedo (`ch1_q05`) | 220 HP / 11 ATQ / vel. 0,26; onda ×1,15; aviso 16 ticks | **150 HP / 7 ATQ / vel. 0,23; onda de choque ×0,9; aviso 21 ticks (+30%)**; rajada ×1,1 mantida |
| `ch1_q04` | 5 maldições | **4 maldições** (`Quests.CURSES_SPAWNED`) |
| Mahito (`ch2_q10`) | 480 HP; Domínio 4,5 dano, 200 ticks, Wither II, recarga 360 | **380 HP; Domínio 3,0 dano, 140 ticks, Wither I, recarga 600** |
| Chefe do ginásio (`jp_q05`) | 320 HP / 13 ATQ | **760 HP / 22 ATQ** (ajustado à trava de nível 20 que vem antes dele) |
| Hanami (`ch3_q09`) | 620 HP / 16 ATQ | **860 HP / 18 ATQ** |

- A Cortina reaproveita a variante do Portador (vida 90 + 45 × grau, dano 6 + 2 × grau): ganhou o aviso de 21 ticks e a onda de choque ×0,9.

### Lote D: escala física e XP das side-quests
| Item | Antes | Agora |
|---|---|---|
| Proporção e Boogie Woogie | 1 + FOR × 0,015 + CTL × 0,006 | **1 + FOR × 0,035 + AGI × 0,012** |
| Projeção | idem | **1 + FOR × 0,025 + AGI × 0,022** |
| Custo de EA das físicas | + CTL × 0,02 | + atributo de escala × 0,02 (FOR; AGI na Projeção) |
| Punho Divergente | + CTL × 0,015 | **+ FOR × 0,015** (`FIST_PER_FOR`) |
| Refinamento do Domínio (famílias físicas) | CTL / 25 | atributo de escala / 25 |
| XP das side-quests (`MentorQuests.REWARD_XP`) | — | **×1,75**, arredondado a 5 (Nezumi 1 = 795 para o caminho renegado pagar igual ao heroico) |

### Lote E: spawn e conquistas
| Item | Valor |
|---|---|
| Teto natural de hostis (`MonsterCapMixin`, `SpawnBoost.MONSTER_CAP_MULT`) | ×1,4 (MONSTER 70 → 98 por chunk); outras categorias intactas |
| Passe extra (`world/ExtraSpawns`) | a cada 200 ticks por jogador, só no Overworld, fora da Escola, sem Pacífico e com `doMobSpawning` |
| Gatilho | menos de 5 hostis num raio de 40 blocos (contagem para no 5º, lista reaproveitada) |
| Ponto | 24–40 blocos do jogador, 4 tentativas, só em chunk já carregado, luz de bloco dentro do limite vanilla |
| O que nasce | 50% Espírito Amaldiçoado comum (grau sorteado por `MobGradeEvents`), 50% hostil do bioma com as regras vanilla |

- 13 conquistas novas (total 24): Capítulos 2 e 3, Mahito, Hanami, primeiro Domínio, Choque vencido, primeiro Kokusen, primeiro Voto, primeira cura com Técnica Reversa, primeira Cortina, os 3 Mestres, Fama Lendária e história no O Mais Honrado. As de estado são concedidas também de forma retroativa ao entrar (`SorcererAdvancements.syncState`).

### Valores a rever (após o teste manual)
- **Veterano / O Mais Honrado:** vida ×1,4 e dano ×1,35 deixam o Nv. rec. dos chefes em 35–71 (contra 18–28 no Feiticeiro). Altos demais; candidatos a ×1,2–1,25.
- **Chefe do ginásio (`jp_q05`):** o alvo era Nv. 12, mas a missão vem depois da trava de nível 20, então 760 HP / 22 ATQ deixa o Nv. rec. em 20. Rever junto com a posição da missão na história.
