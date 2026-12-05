# Roadmap

O que já existe e o que vem depois, por fase. A ordem pode mudar conforme os testes.

## Feito

- **Fase 0 a 3:** energia amaldiçoada, atributos e progressão, combate (reforço, bloqueio, aparada, combos),
  origens (raças, clãs e tipos de maldição), classes e especializações, técnicas inatas com maestria e passivos,
  ferramentas amaldiçoadas, árvore de classe.
- **Feedback v3:** maldições sem fome e imunes a veneno, famílias elementais, Forma Mutável e Troca.
- **Feedback v4:** 3 tipos de maldição (Desastre Natural, Doença, Sem tipo), 2 famílias de doença, XP de
  personagem por abate com a fumaça do exorcismo, animação da barra de XP e o Boneco de Treino.
- **Fase 4:** sistema de missões e o Capítulo 1 "O Despertar" (6 missões) para Humano, Corpo Restringido e
  Receptáculo: Dedo Amaldiçoado libera `ce_unlocked`, NPCs mentora e diretor, áreas marcadas, chefe e promoção
  a Grau 3; Diário de Missões (N) e objetivo no HUD. Detalhes em [PATCH_NOTES.md](PATCH_NOTES.md).

## Próximo: Fase 4.5, Quadro de Missões

- Quadro de Missões com missões repetíveis (exorcismos por grau) para ganhar XP e TP entre capítulos.
- Estruturas próprias para o prédio da cidade e o Centro de Detenção (hoje são áreas marcadas no terreno).
- Capítulo 2 da história.

## Depois: questline própria das maldições

- **Maldições ainda não fazem as missões de história** (`Origins.canDoStory` devolve falso para a
  Maldição Desperta; `/sc story` mostra o aviso). Elas já nascem com a energia desbloqueada e cheia.
- Questline separada para a Maldição Desperta, com capítulos próprios para cada tipo (Desastre Natural,
  Doença, Sem tipo) e um caminho especial para a Maldição da Humanidade.
- Quando entrar, `canDoStory` passa a separar "história dos feiticeiros" de "história das maldições".

## Ideias em aberto

- XP reduzido para mobs de spawner (precisa marcar o mob na criação; ficou de fora do v4).
- Mais famílias por tipo de maldição.
