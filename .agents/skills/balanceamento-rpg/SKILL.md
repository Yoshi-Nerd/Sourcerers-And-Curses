---
name: balanceamento-rpg
description: Regras de balanceamento do mod (atributos, dano das técnicas, custos de EA, recargas, maestria, XP). Use ao criar ou ajustar números de técnicas, classes, raças, itens ou mobs.
---

# Balanceamento

A fonte de verdade dos números é `docs/BALANCEAMENTO.md` (leia só a seção do assunto). Fórmulas de dano das técnicas ficam em `logic/TechniqueDamage.java`; constantes de raça/clã/classe em `logic/Origins.java`.

Regras de ouro:
- Maestria I a V: +5% de potência por nível, III = custo -10%, V = recarga -20%. Extensão IV exige maestria IV; extensão V exige maestria V e Grau 2.
- Multiplicador mágico das técnicas inatas: 1 + CTL x 0,03 + RSV x 0,008; físico: 1 + FOR x 0,015 + CTL x 0,004.
- Bônus de classe e de ranque da árvore: pequenos (3% a 10% por ranque).
- Controle (prisão, silêncio, atordoar) dura pouco e passa por Origins.controlTicks / rootTicks.
- Habilidades da mesma família precisam ter papéis diferentes (mobilidade, controle, zona, marca, buff, invocação, projétil, contra-ataque).
- Depois de mudar um número: atualizar `docs/BALANCEAMENTO.md` e o teste JUnit que o cobre.
