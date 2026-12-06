# Coordenação Paralela — Antigravity + Claude Code
<!-- Mantenha este arquivo CURTO (< 50 linhas). Leia antes de começar uma tarefa em paralelo. -->

## Worktrees e branches ativas
| Agente | Pasta | Branch | Pacotes / arquivos reservados | Tarefa atual | Status |
|---|---|---|---|---|---|
| Antigravity | `SorcerersAndCurses` | `main` (ou `feat/ag-...`) | — | Livre | Livre |
| Claude Code | `..\SorcerersAndCurses-claude` | `feat/cc-...` | — | Livre | Livre |

## Arquivos-gargalo (NUNCA editar nos dois ao mesmo tempo)
- `SorcererData.java` (`FORMAT_VERSION`) e `ModNetworking.java` (`PROTOCOL_VERSION`)
- `docs/ESTADO_ATUAL.md` e `docs/BALANCEAMENTO.md`
- `assets/sorcerers/lang/pt_br.json` e `en_us.json` (se ambos precisarem, adicione chaves em bloco novo no final com comentário/prefixo distinto e resolva no merge)
- Registros centrais (`SorcererItems`, `SorcererEntities`, `SorcerersMod`)

**Regra:** quem faz o merge final na `main` é o único que sobe `FORMAT_VERSION` / `PROTOCOL_VERSION`, atualiza `docs/ESTADO_ATUAL.md` e roda `build` + `runGametest`.

## Contratos fechados (preencher antes de bifurcar uma feature conjunta)
- Próximo ID livre (técnica / item / quest): —
- Payloads/assinaturas acordados: —

## Handoff rápido (evite re-exploração)
- _Anote aqui em 3–5 linhas o que terminou, caminhos-chave e se está pronto para merge._

## Fluxo rápido (PowerShell)
1. **Antes de dividir:** garanta que a `main` está commitada; crie/atualize o worktree do Claude Code com `.\tools\setup_worktree.ps1 -Branch feat/cc-nome`.
2. **Durante dev:** rode apenas testes direcionados (`.\gradlew.bat test --tests "com.sorcerersandcurses.logic.*" -q --console=plain`).
3. **Sincronizar instruções:** se editar `CLAUDE.md`, `GEMINI.md` ou skills, rode `.\tools\sync_agents.ps1`.
4. **Integrar:** na `main`, faça `git merge feat/cc-nome`, resolva eventuais conflitos de `lang`, atualize `docs/ESTADO_ATUAL.md` e rode `verificador-build` (`build` + `runGametest`) uma única vez.
