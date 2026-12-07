# Roteiro de teste da Fase 6B no runClient (~15 min)

Rode `.\gradlew.bat runClient`, crie um mundo **criativo plano** com cheats e marque cada item. O que não aparecer ou parecer errado: anote o número do item e mande.

## 0. Preparar (1 min)
- `/sc origin human gojo` · `/sc techtree unlockall` · `/sc energy fill`
- `/sc dummy` (Boneco de Treino na frente) e `/schud nova`

## 1. HUD e telas (2 min)
- [ ] 1.1 Barra de EA com segmentos e rastro claro ao gastar; moldura pisca.
- [ ] 1.2 Talismãs mostram a recarga no centro; contorno branco na tecla segurada.
- [ ] 1.3 Barra de Maestria acima dos slots, dentro da tela, na cor da família.
- [ ] 1.4 Ficha (K): botões Clãs e Opções na coluna esquerda; tela de Clãs com 4 cartas; Opções sem desfoque.
- [ ] 1.5 `/schud atual` e `/schud nova` trocam o estilo sem quebrar nada.

## 2. Animações e aura (2 min)
- [ ] 2.1 `/scanim seal`, `/scanim cast`, `/scanim domain`: tocam em 1ª e 3ª pessoa (F5), braços sem travar depois.
- [ ] 2.2 Socos no Boneco: jab esquerdo/direito, gancho, pesado e finalizador com rastro na mão.
- [ ] 2.3 Reforço (R): aura azul do Gojo com faíscas; Concentração (G) com coluna + anel.
- [ ] 2.4 Guarda segue em laço enquanto bloqueia.

## 3. Impacto (2 min)
- [ ] 3.1 Golpe pesado no Boneco: hitstop curto, tremor, rachadura no chão.
- [ ] 3.2 `/scvfx kokusen` (`/scvfx` sozinho lista os efeitos): quadro negativo + preto/vermelho e 黒閃.
- [ ] 3.3 `/scvfx camera`: câmera do Domínio orbita 1,4 s (sabido: atravessa parede).
- [ ] 3.4 Opções > "reduzir movimento" desliga FOV e câmera.

## 4. Ilimitado físico (4 min) — o mais importante
- [ ] 4.1 **Azul**: surge na mira, puxa mobs de até 10 blocos em espiral, núcleo escuro com casca ciano, implode no fim com clarão.
- [ ] 4.2 **Vermelho**: 0,75 s na mão (FOV leve), sai rápido com rastro, explode no bloco/mob com 3 anéis e tremor forte, abre cratera de raio 4, mobs voam; mob jogado contra parede leva dano extra.
- [ ] 4.3 Azul e depois Vermelho no mesmo mob: o Vermelho bate mais forte (marca consumida).
- [ ] 4.4 **Vazio Roxo**: 1,5 s de carga com Azul e Vermelho girando e se juntando (você fica lento), depois esfera gigante abrindo túnel limpo de 90 blocos, sem itens no chão, com anéis ficando para trás e tremor.
- [ ] 4.5 Roxo/Vermelho na Escola Jujutsu: nenhum bloco quebra.
- [ ] 4.6 Roxo atravessando terreno cheio: o jogo não engasga (veja `/sc perf` antes e depois; o máximo em µs não deve explodir).

## 4b. Técnicas máximas físicas (3 min)
- [ ] 4.7 **Azul Máximo** (Ilimitado 5ª técnica): Azul gigante que puxa de longe, solta detritos escuros e implode abrindo cratera.
- [ ] 4.8 **Meteoro** (`/sc innate` Chamas): rocha em chamas cai inclinada do céu com rastro, o chão treme cada vez mais e a explosão deixa cratera.
- [ ] 4.9 **Fuga** (Santuário): arco de chamas na mão por 0,75 s, flecha voa até a mira e explode em coluna de fogo.
- [ ] 4.10 **Supernova** (Sangue): 6 orbes giram em volta e explodem em estilhaços vermelhos.
- [ ] 4.11 `/gamerule sorcerersBlockBreaking false`: Roxo, Vermelho, Meteoro e Azul Máximo não quebram mais nada.

## 5. Outras famílias (2 min)
- [ ] 5.1 `/scvfx tecnica_familia <0..10>` em 3 ou 4 famílias (5 = Santuário, 9 = Chamas, 3 = Sangue): golpe em camadas no estilo da família. Usando as técnicas de verdade (`/sc innate <família>` + `/sc techtree unlockall`) aparece também o modelo GeckoLib (cubo placeholder até a arte chegar).
- [ ] 5.2 Avisos de área (Meteoro, Fuga, Raízes) são anéis aditivos que se fecham.

## 6. Extras (2 min)
- [ ] 6.1 `/sctreino 1` no Boneco: nota S/A/B/C no fim.
- [ ] 6.2 Codex (botão na Ficha) registra o abate de um mob.
- [ ] 6.3 Morrer: tela de morte em mangá com fala de mentor.

**Pendências conhecidas (não precisa anotar):** sons mudos e modelos em cubo (ver `ASSETS_TODO.md`), câmera do Domínio atravessa parede, distorção de calor sem shader, invocações com modelo vanilla.
