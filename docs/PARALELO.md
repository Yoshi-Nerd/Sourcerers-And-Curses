# Coordenação Paralela — Antigravity + Claude Code
<!-- Mantenha este arquivo CURTO (< 50 linhas). Leia antes de começar uma tarefa em paralelo. -->

## Worktrees e branches ativas
| Agente | Pasta | Branch | Pacotes / arquivos reservados | Tarefa atual | Status |
|---|---|---|---|---|---|
| Antigravity | `SorcerersAndCurses` | `main` (ou `feat/ag-...`) | — | Livre | Livre |
| Claude Code | `SorcerersAndCurses` | `claude/project-thread-ngi7eg` (= `claude/project-thread-2nu7ef` + docs; antes `fase-final-etapa1`) | — (versões liberadas: NBT 21, rede 32, `WorldSitesData` 6) | Fase Final — Etapa 1 (Lotes A–E + correções) | Concluído, aguardando integração na `main` |

## Arquivos-gargalo (NUNCA editar nos dois ao mesmo tempo)
- `SorcererData.java` (`FORMAT_VERSION`) e `ModNetworking.java` (`PROTOCOL_VERSION`)
- `docs/ESTADO_ATUAL.md` e `docs/BALANCEAMENTO.md`
- `assets/sorcerers/lang/pt_br.json` e `en_us.json` (se ambos precisarem, adicione chaves em bloco novo no final com comentário/prefixo distinto e resolva no merge)
- Registros centrais (`SorcererItems`, `SorcererEntities`, `SorcerersMod`)

**Regra:** quem faz o merge final na `main` é o único que sobe `FORMAT_VERSION` / `PROTOCOL_VERSION`, atualiza `docs/ESTADO_ATUAL.md` e roda `build` + `runGametest`.

## Contratos fechados (preencher antes de bifurcar uma feature conjunta)
- `SorcererDataNbt.FORMAT_VERSION = 21`, `ModNetworking.PROTOCOL_VERSION = 32`, `WorldSitesData.FORMAT_VERSION = 6`, `Techniques.COUNT = 80` (IDs `0..79` fechados — não reordenar).
- **Pendência de integração:** a Etapa 1 subiu NBT 20→21, rede 31→32 e `WorldSitesData` 5→6. Combine esses números com o Antigravity antes do merge na `main` (se ele também subiu alguma, renumere uma vez só na integração).
- `Origins.INNATE_COUNT = 11` (`0..10`), 4 clãs canônicos (`1..4`: `INUMAKI`, `ZENIN`, `GOJO`, `KAMO`), 2 origens de Receptáculo (`0..1`: `VESSEL_SPECIAL_CURSE`, `VESSEL_SUKUNA`).

## Handoff rápido (evite re-exploração)
- **Antigravity concluiu Fase 6A Etapas 1 e 2 + 10 melhorias de polimento** (working tree sem commit, tudo verde: `182 JUnit`, `build OK`, `72/72 GameTests`).
- Base pronta em `Origins`, `Techniques`, `TechniqueTree`, `CrowdControlLogic`, `SorcererDataNbt`, `InnateTechniques`, `OriginRules`, `PathScreen`, `OriginScreen`, `SorcererHud` e `lang`.
- **Claude Code concluiu a 6A, a 6B e a Fase Final — Etapa 1** (commitadas; JUnit verde, `102/102 GameTests`). Detalhes e pendências em `docs/ESTADO_ATUAL.md`. **Próximo:** integração na `main` e teste manual do Yoshi. Shikigamis fora de escopo; Fase 11 pausada.

## Fluxo rápido (PowerShell)
1. **Antes de dividir:** garanta que a `main` está commitada; crie/atualize o worktree do Claude Code com `.\tools\setup_worktree.ps1 -Branch feat/cc-nome`.
2. **Durante dev:** rode apenas testes direcionados (`.\gradlew.bat test --tests "com.sorcerersandcurses.logic.*" -q --console=plain`).
3. **Sincronizar instruções:** se editar `CLAUDE.md`, `GEMINI.md` ou skills, rode `.\tools\sync_agents.ps1`.
4. **Integrar:** na `main`, faça `git merge feat/cc-nome`, resolva eventuais conflitos de `lang`, atualize `docs/ESTADO_ATUAL.md` e rode `verificador-build` (`build` + `runGametest`) uma única vez.
