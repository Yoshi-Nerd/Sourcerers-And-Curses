---
name: novo-conteudo
description: Checklist para adicionar técnica, habilidade inata, item, ferramenta amaldiçoada, raça, clã, classe ou entidade ao mod. Use quando o pedido for "adicionar/criar técnica/item/arma/mob".
---

# Adicionar conteúdo novo

1. **Lógica pura primeiro** (`logic/`): ids em `Techniques` (só ACRESCENTAR no fim, nunca reordenar), custo/recarga/XP nas tabelas, regras em `Origins`/`TechniqueDamage`. Escreva o teste JUnit.
2. **Execução** (`technique/InnateTechniques.java` ou `PlayerTechniques`): implemente a habilidade; use listas reaproveitadas e eventos, sem alocar no tick.
3. **Registro**: itens em `item/SorcererItems` (aba criativa `sorcerers:main`), entidades em `SorcererEntities`.
4. **Rede**: novo efeito visual = novo kind em `FxPayload`; mudou payload ou formato salvo = subir `PROTOCOL_VERSION` / `FORMAT_VERSION`.
5. **Recursos**: delegue ao `gerador-json` (lang pt_br + en_us, models de item). Ícone de técnica: 16x16 em `assets/sorcerers/textures/gui/technique/<chave>.png`, gerado pelo script em `tools/`.
6. **Docs e testes**: números em `docs/BALANCEAMENTO.md`, gametest se roda no mundo, README se muda o jeito de testar.
7. **Verificar**: delegue ao `verificador-build` (`.\gradlew.bat build` e `.\gradlew.bat runGametest`).

Vários itens de uma vez: faça todos os registros Java numa só edição e mande todos os IDs ao `gerador-json` numa só chamada.
