# Sorcerers and Curses: contexto essencial
<!-- Mantenha este arquivo CURTO (< 80 linhas). Ele é carregado automaticamente em toda conversa. -->

Mod RPG inspirado em Jujutsu Kaisen (sem transformações), com progressão no estilo Dragon Mine Z: questline, modo história, técnicas, raças/clãs, classes. Responder sempre em português.

## Stack
- Minecraft 1.21.1 | Fabric (Loom), mapeamentos Mojang | Java 21
- Mod ID: `sorcerers` | Pacote raiz: `com.sorcerersandcurses`
- Fontes separadas: `src/main` (servidor + comum) e `src/client` (só cliente)

## Mapa do código
- `logic/` — lógica PURA, sem Minecraft, com JUnit (Origins, Techniques, EnergyLogic, Progression, SorcererData, TechniqueDamage, ClassTree)
- `technique/` — técnicas, Pulso, marcas, zonas, entidades (InnateTechniques, PlayerTechniques)
- `player/` — attachment do jogador, eventos, regras de raça/clã/classe, invocações (OriginRules, Summons, ServerEvents)
- `item/` — ferramentas amaldiçoadas e itens de admin
- `net/` — payloads (Action C2S; Sheet/Energy/Fx/etc. S2C); PROTOCOL_VERSION em ModNetworking
- `command/` — comandos `/sc` de teste
- `mixin/` — mixins de servidor; `client/mixin/` — de cliente
- `client/` — HUD, telas (ficha, criação, técnicas), renderers
- `gametest/` — testes em jogo (`.\gradlew.bat runGametest`)
- `assets/sorcerers/` (lang pt_br/en_us, models, textures) e `data/sorcerers/`
- `docs/BALANCEAMENTO.md` — todos os números do jogo; `README.md` — estado e como testar

## Prioridade constante: desempenho
- Nenhuma alocação no tick nem por quadro de HUD; laços indexados, arrays de tamanho fixo, textos em cache.
- Lógica por eventos (dano, morte, ataque), não por polling; passo de 5 ticks por jogador.
- Buscas de área com listas reaproveitadas; nada pesado na thread do cliente.
- Lógica de jogo no servidor; cliente só exibe. Payloads sem String.

## Regras de trabalho (economia de tokens)
- NÃO explore o projeto inteiro. Use o mapa acima e abra só os arquivos necessários.
- NÃO leia arquivos em `build/`, `run/`, `.gradle/`, `out/`, `bin/`, `logs/`, nem binários (`.png`, `.ogg`, `.jar`).
- Localizar código: subagente `explorador`. Compilar/testar: `verificador-build` (nunca leia o log do Gradle inteiro).
- JSON repetitivo (models, lang, recipes, tags) → `gerador-json`.
- Decisões arquiteturais difíceis ou bugs que falharam 2 vezes → `arquiteto`.
- Edite com mudanças pequenas; preserve CRLF nos arquivos que já são CRLF.
- Respostas curtas: mostre o que mudou.
- Gradle no Windows PowerShell: `.\gradlew.bat build -q --console=plain 2>&1 | Select-Object -Last 60` e `.\gradlew.bat runGametest -q --console=plain 2>&1 | Select-Object -Last 60`.

## Convenções
- Ids de registro em snake_case; classes em PascalCase; ids de técnica/raça/clã são formato salvo: NUNCA reordene, só acrescente (e suba FORMAT_VERSION / PROTOCOL_VERSION quando mudar).
- Textos sempre via lang em `pt_br.json` e `en_us.json` (o LangTest exige as mesmas chaves).
- Números novos entram em `docs/BALANCEAMENTO.md`; todo comportamento de lógica ganha teste JUnit; o que roda no mundo ganha gametest.
- Nomes, textos e visuais ORIGINAIS: nada de nomes de personagens ou técnicas do anime.
- Não criar PR nem commit sem o usuário pedir.

# Compact instructions
Ao compactar, preserve: decisões de design, arquivos alterados e erros pendentes. Descarte logs e saídas de ferramentas.
