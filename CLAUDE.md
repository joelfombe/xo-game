# XO — instruções do projeto

Jogo da velha online e multiplataforma (Android + Web/Wasm + servidor Ktor) em Kotlin Multiplatform, para o concurso de KMP da KotlinConf 2027. Entrega: **7 de dezembro de 2026**. Desenvolvedor solo com ajuda de IA.

A especificação completa (regras, telas, arquitetura, protocolo, plano) está em @docs/SPEC.md. Leia antes de qualquer tarefa e siga o escopo dela: o que está em "Fica para depois" NÃO deve ser implementado.

## Estrutura

- `core/` — código comum a TODOS os alvos (Android, Wasm, JVM/servidor): motor do jogo, regras, bot, modelos e mensagens do protocolo. Sem Compose, sem Ktor client/server.
- `app/shared/` — UI em Compose Multiplatform (Android + Wasm): tema, telas, ViewModels, navegação, cliente de rede.
- `app/androidApp/`, `app/webApp/` — pontos de entrada.
- `server/` — Ktor (JVM): WebSockets, salas, fila, relógio, banco. Usa `core` para validar jogadas.

## Regras de trabalho

- Coloque lógica no módulo mais compartilhado possível. Regras do jogo existem uma única vez, em `core`.
- O servidor é a autoridade nas partidas online; o cliente nunca decide vitória ou fim do tempo nesses modos.
- Tudo em inglês: texto de interface, código, nomes, mensagens de commit e documentação nova.
- Um commit por funcionalidade, para facilitar a revisão. Trabalhe em branch; o merge para `master` é feito pelo dono do repositório após revisão.
- Sem comentários no código, salvo quando forem realmente necessários.
- O design das telas está no canvas da spec e copiado em `docs/design/`. Use as telas `M-…`/`F-…` (Android) e `W-…`/`WF-…` (web); as "M3 test" foram descartadas.
- Siga as cores, fontes e componentes da seção "Plataformas e direção visual" da spec.
- Dependências pelo version catalog (`gradle/libs.versions.toml`). Não mude versões geradas pelo Wizard sem motivo.
- Escreva testes em `core/src/commonTest` para regras e bot.
- Prefira mudanças pequenas e que compilem; rode os testes antes de concluir uma tarefa.
- Ao terminar um item do plano, marque-o em `docs/SPEC.md`.

## Comandos

- Web (Wasm, dev): `./gradlew :app:webApp:wasmJsBrowserDevelopmentRun`
- Todos os testes: `./gradlew check`
- Servidor: `./gradlew :server:run` (porta 8081, banco SQLite em `server/xo.db`; o app usa `ws://<host>:8081/ws`, ou `-Pxo.serverUrl=...` no build)
- Android: o app tenta `ws://127.0.0.1:8081/ws` (com `adb reverse tcp:8081 tcp:8081`, emulador ou celular USB) e depois `ws://10.0.2.2:8081/ws` (emulador; no Android 17 exige a permissão `ACCESS_LOCAL_NETWORK`, pedida ao abrir o app)
- Testes do servidor: `./gradlew :server:test`
- Testes da UI compartilhada (Android host): `./gradlew :app:shared:testAndroidHostTest`
- Testes Wasm: `./gradlew :app:shared:wasmJsTest`
