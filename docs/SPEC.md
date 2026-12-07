# XO — Especificação do jogo

Versão de 24/11/2026. Fonte original (editável): documento "XO — Especificação do jogo" no Claude.
Design de todas as telas: canvas "XO — Core screens" (https://claude.ai/artifact/LNYhd3ZmHjAKbyzexLvoHa).

## Visão geral

XO é um jogo da velha online e multiplataforma feito em Kotlin Multiplatform para um concurso de KMP. O diferencial é o **cross-play**: quem está no Android joga contra quem está na web, sem diferença de regras.

- **Público:** qualquer pessoa, sem cadastro obrigatório. Entra como convidado em segundos.
- **Tom:** divertido e leve, com tipografia arredondada e animações curtas.
- **Idioma da interface:** inglês por padrão, com português (pt-PT, tratando o jogador por "você") escolhido em Settings.

## Escopo da entrega (7 de dezembro de 2026)

O projeto concorre a uma vaga para a KotlinConf 2027 e é feito por uma pessoa, com ajuda de IA. O foco é mostrar Kotlin Multiplatform de ponta a ponta: as mesmas regras rodam no Android, na web e no servidor.

**Entra na entrega:**

- Motor do jogo compartilhado (regras, detecção de vitória, bot) com testes
- vs Bot e Local, offline, no Android e na web
- Sala privada com código, Android × web, validada pelo servidor
- Quick match simples: fila que junta dois jogadores numa sala
- Convidado (nome + avatar), estatísticas básicas e histórico
- 15 s por jogada, revanche, reações fixas, reconexão de 30 s

O resto (login Google, rating, ranking e outros) está em **Fica para depois**. Esses itens NÃO devem ser implementados nesta entrega.

## Plataformas e direção visual

Android e Web têm as mesmas funcionalidades; só o layout muda. Sem iOS (sem Mac para compilar).

| Item | Android | Web |
| --- | --- | --- |
| Navegação | Barra inferior: Play · Ranking · Profile | Barra lateral fixa: Play · Ranking · Profile · Settings |
| Partida | Tabuleiro central, adversário em cima, você embaixo | Tabuleiro + painel lateral (tempo, jogadas, reações) |
| Ações rápidas | Telas e bottom sheets | Modais sobre a Home |
| Extras | Vibração, compartilhamento nativo, modo tabletop no Local | Teclas 1–9, Ctrl+Z no Local |

**Bottom sheets (mobile, também na web em tela estreita):**

- Todo sheet tem a barra no topo. Arrastar para baixo (ou tocar na barra ou fora do sheet) fecha; um arraste curto volta ao lugar.
- Setup do vs Bot: fecha pela barra, pelo X, pelo voltar ou arrastando para baixo.
- Resultado da partida (vs Bot e Local): arrastar para baixo recolhe o sheet numa faixa no rodapé ("<resultado> · Show result") e mostra o tabuleiro final. Tocar na faixa ou arrastá-la para cima reabre o resultado.

**Vibração (Android):** curta e só onde informa algo, inspirada no chess.com, que vibra nas jogadas e no aviso de tempo baixo, mas não nos botões. Usa o `LocalHapticFeedback` do Compose, que respeita a configuração de vibração do aparelho; na web não faz nada. Pode ser desligada em Settings ("Vibration", só no Android).

| Evento | Vibração |
| --- | --- |
| Sua jogada no tabuleiro | Toque leve, no momento do toque |
| Jogada do adversário (online e bot) | Nenhuma |
| Tempo da jogada entra nos últimos 5 s | Um pulso |
| Fim da partida | Vitória: confirmação; derrota: rejeição; empate: nenhuma |
| Notificação de revanche chega | Um pulso |
| Botões e navegação | Nenhuma |

**Som:** efeitos curtos, ligados por padrão, com o interruptor "Sound effects" em Settings (guardado no aparelho). Os arquivos são sintetizados por `tools/generate_sounds.py` (sem licença de terceiros). Android usa SoundPool; a web usa Web Audio, que só toca depois do primeiro toque na página. Vibração e som saem do mesmo evento de jogo (`GameCue`), que o online também vai emitir.

| Evento | Som |
| --- | --- |
| Jogada (qualquer jogador, inclusive a aleatória por estouro) | Clique: um para X, outro mais grave para O |
| Tempo da jogada nos últimos 5 s | Aviso duplo aos 5 s, depois um tique por segundo |
| Fim do jogo | Vitória: arpejo subindo; derrota: duas notas descendo; empate: nota neutra |
| Notificação de revanche chega | Duas notas curtas |
| Botões e navegação | Nenhum |

**Settings:** no mobile abre pela engrenagem no topo da Home; na web, pela barra lateral (em qualquer página). Tudo fica guardado no aparelho:

- **Account:** "Name & avatar" abre o mesmo formulário da entrada; o novo nome vai para o servidor no próximo `Hello` (o servidor mantém o nome único).
- **Game:** "Sound effects"; "Vibration" (Android); "Browser notifications" (web: partida iniciada, alguém entrou na sua sala e pedido de revanche, só com a aba em segundo plano; pede a permissão do navegador ao ligar); "Highlight winning moves" (marca as casas que ganham na hora, só em vs Bot e Local).
- **Theme:** Light, Dark ou System. O escuro usa uma paleta própria (`DarkXoColors`) com os mesmos papéis de cor do claro.
- **Language:** English ou Português.
- **About:** How to play, Keyboard shortcuts (web), Privacy policy e a versão do app.
- "Delete guest data & sign out" (com confirmação).

**Orientação:** celulares Android ficam em retrato; tablets giram. Em telas com menos de 560 dp de altura (web em paisagem no celular), a partida rola com o tabuleiro em tamanho fixo.

**Cross-play:** web × mobile, mobile × mobile e web × web. Um ícone de plataforma (celular ou computador) aparece ao lado do nome do adversário.

**Visual (tema claro):**

| Token | Valor |
| --- | --- |
| Peça X | `#2F74D0` (azul) |
| Peça O | `#0FA3A8` (turquesa); texto turquesa sobre branco usar `#0B8A8E` |
| Ação principal | `#FFC531`, sombra sólida `#D9A200` (offset y 4–5 px) |
| Ações secundárias | Também com sombra sólida sem desfoque, 4 px abaixo (3 px em botões com altura ≤ 40 px), num tom mais escuro da cor do botão: contorno ou fundo azul `#2F74D0` → `#1F5AA8`; contorno cinza `#D6E2EC` → `#C9D6E1`; contorno vermelho `#F3C6BA` → `#E8B2A4`; fundo escuro `#2E4A62` → `#1B2E3F`. Sem sombra: links de texto, botões só de ícone, seletores, chips de reação e botões desativados |
| Texto | `#2E4A62`; texto secundário `#5E7387` |
| Fundo | `#F3F8FB`; superfícies `#FFFFFF`; bordas `#D6E2EC` / `#DCE6EE` |
| Erro / perigo | `#B4432A`, fundo `#FDE6E0` |
| Sucesso | `#1C6B3F`, fundo `#DDF5E7` |
| Destaque da linha vencedora | `#FFF1C2` |
| Fontes | Fredoka (títulos, 600/700) e Nunito (textos, 700/800) |
| Cantos | botões 14–16, cartões 18–24, casas do tabuleiro 18–22 |

Tabuleiro: 9 casas brancas arredondadas, separadas por 8–10 px, sobre um fundo `#D6E2EC` com cantos 26–30. Avatares: círculo colorido com "carinha" branca (dois olhos + sorriso). O tema escuro troca só as cores neutras e de superfície; X, O e o amarelo de ação continuam reconhecíveis.

## Entrada e contas

Nesta entrega só existe **convidado**.

- Entra com nome (sugestão aleatória, ex. `Fox#4821`, botão de dado para sortear outro) + avatar (5 cores).
- O `#tag` de 4 dígitos garante nomes únicos.
- O perfil é criado no servidor; o aparelho guarda um token anônimo (Multiplatform Settings).
- Convidado aparece como "Guest · Unrated".
- Online, convidado só joga contra convidado (quick match e salas). Nesta entrega todos são convidados; a regra passa a separar filas e salas quando o login Google existir.
- Settings tem "Delete guest data & sign out" (com confirmação).

Depois (não implementar agora): login Google, tela "Almost there!" para confirmar nome/foto, migração do progresso de convidado para a conta Google.

## Modos de jogo

| Modo | Como funciona | Online | Nesta entrega |
| --- | --- | --- | --- |
| Quick match | Fila que junta dois jogadores, qualquer plataforma | Sim | Sim |
| vs Bot | Easy, Medium ou Impossible; jogador escolhe X ou O | Não | Sim |
| Create room | Sala privada com regras próprias e código de 6 caracteres | Sim | Sim |
| Join room | Entrar numa sala pelo código | Sim | Sim |
| Local | 2 jogadores no mesmo aparelho | Não | Sim |

**Quick match:**

1. Tela de busca com tempo decorrido e botão Cancel.
2. Depois de 20 s sem adversário, aparece a sugestão "Play vs Bot meanwhile". A busca continua.
3. Adversário encontrado: tela "Match found!" com os dois jogadores, quem começa e contagem 3–2–1.

**Níveis do bot:**

- **Easy:** jogadas aleatórias.
- **Medium:** completa a própria linha se puder, senão bloqueia a do jogador, senão aleatório.
- **Impossible:** minimax, nunca perde.

**Local:**

- Nomes dos dois jogadores e botão para trocar quem fica com X.
- Duração (1 jogo, melhor de 3 ou de 5) e tempo por jogada (Off, 10 s, 15 s), desligado por padrão.
- **Tabletop (mobile):** a carta do jogador de cima fica girada 180°.
- **Undo:** desfaz a última jogada; "Restart game" reinicia a partida atual.
- "Play again" inverte as peças, então quem começa também troca. Partidas locais não contam em nada.

## Regras da partida

Tabuleiro 3×3; vence quem completar uma linha, coluna ou diagonal. Tabuleiro cheio sem linha é empate. X sempre joga primeiro, como as brancas no xadrez: o que muda é quem fica com X.

| Regra | Padrão | Onde muda |
| --- | --- | --- |
| Tempo por jogada | 15 s | Sala: 10 s, 15 s, 30 s ou Off. Local: Off, 10 s ou 15 s |
| Tempo esgotado | O jogo faz uma jogada aleatória pelo jogador | — |
| Dois estouros seguidos | Derrota de quem estourou | — |
| Peça no 1º jogo | Aleatória na quick match | vs Bot: jogador escolhe X ou O. Sala: anfitrião escolhe X, O ou Random. Local: botão para trocar os lados |
| Peça nos jogos seguintes | As peças se invertem a cada jogo da série e na revanche | — |
| Duração | 1 jogo | Sala e Local: melhor de 3 ou de 5 (no máximo N jogos; ver abaixo) |
| Desistir ("Resign") | Perde o jogo atual, com confirmação; a série segue para o próximo jogo | — |
| Sair da partida ("Leave match") | Perde a série inteira, com confirmação. Vale para a seta de voltar, o voltar do Android, o menu "⋯", fechar o app ou não voltar em 30 s | — |

- **Linha vencedora:** as três casas são destacadas no fim.
- **Reações:** cinco frases fixas: GG, Nice!, Oops, Haha, Wow. Sem chat livre.
- **Fim da partida:** resultado, placar (você · empates · adversário), "Rematch", "New match", "Back to home".
- **Série (melhor de 3 ou de 5):** joga no máximo N jogos e termina antes quando o resultado já está decidido (quem lidera não pode mais ser alcançado). Ao fim dos N jogos vence quem tem mais vitórias; com vitórias iguais, a série termina empatada. Empates contam como jogos disputados.
- **Dois estouros seguidos** do mesmo jogador, no mesmo jogo, fazem ele perder esse jogo.
- **Revanche:** os dois precisam aceitar; na revanche, as peças se invertem em relação ao último jogo.

## Salas privadas e convites

Uma sala tem dois lugares: o anfitrião (cria e inicia) e um convidado. Só entra quem tem o código.

1. O anfitrião define as regras (duração, sua peça no 1º jogo e tempo por jogada) e toca em "Create room".
2. A sala ganha um código de 6 caracteres alfanuméricos (exibido como `K7Q 4ZP`), com "Copy code" e "Share invite".
3. Enquanto o segundo lugar está vazio, "Start match" fica desativado.
4. O convidado entra digitando o código (6 campos, com "Paste code").
5. Com 2/2, o convidado aparece como "Ready" e o anfitrião pode iniciar. O convidado vê "Waiting for <host> to start…".
6. A sala fecha depois de 10 minutos sem segundo jogador.

**Erro ao entrar:** código inexistente ou sala cheia mostram "Room not found, or it's already full. Check the code and try again."

**Notificação de revanche** (componente reutilizável no topo da tela):

- Avatar, nome, mensagem e dois botões redondos: ✕ recusar (contorno) e ✓ aceitar (amarelo).
- Barra mostra o tempo para responder; expira em 15 s.
- Uso nesta entrega: "wants a rematch" no fim da partida.

## Conexão e desconexão

Quem cai tem 30 s para voltar. Durante esse tempo o relógio da jogada fica pausado; se não voltar, o outro vence por W.O.

- **Adversário caiu:** aviso "<nome> lost connection", contagem de 30 s, botão "Leave match".
- **Você caiu:** o mesmo aviso como "Reconnecting…", mesmos 30 s.
- **Voltou a tempo:** a partida continua de onde parou, com o tempo da jogada retomado.
- **Sem internet:** vs Bot e Local continuam; modos online mostram aviso e ficam indisponíveis.

## Progressão

| O que | Conta quais partidas |
| --- | --- |
| Jogos, vitórias, empates, derrotas, % de vitória | Só online (quick match e salas) |
| Melhor sequência e sequência atual | Só online |
| Histórico (adversário, modo, aparelho dele, quando, resultado) | Online e vs Bot |

- Partidas **Local** não contam em nada.
- **Perfil:** avatar, nome, selos (Guest · Unrated), números, barra de resultados (vitórias/empates/derrotas) e histórico.

## Telas desta entrega

Mobile e web, conforme o canvas:

- Sign in (convidado), Home
- Quick match: Searching, Match found
- vs Bot: setup (bottom sheet no mobile, modal na web)
- Create room, Waiting room (host / guest), Join room (código + estado de erro)
- Local: setup, partida, resultado
- Match, Match end (com notificação de revanche), Opponent disconnected
- Profile, Settings (conta, jogo, tema, idioma, sobre, apagar dados)

Navegação:

```
Sign in ──(guest)──> Home
Home ──> Quick match ──> Searching ──> Match found ──┐
     │                      └─(after 20 s)─> vs Bot  │
     ├─> vs Bot ─────────────────────────────────────┤
     ├─> Create room ──> Host lobby ──(host starts)──┼──> Match ──> Match end ──(rematch)──> Match
     ├─> Join room ───> Guest lobby ─────────────────┘
     └─> Local setup ──> Local match ──> Local result ──(play again)──> Local match
```

## Fica para depois (não implementar nesta entrega)

| Item | Por que fica para depois | Design pronto? |
| --- | --- | --- |
| Login com Google (Android e web) | Maior risco técnico na web (Wasm + JavaScript) | Sim |
| Confirmar perfil + migrar progresso de convidado | Depende do login Google | Sim |
| Rating estilo ELO | Só faz sentido com contas Google | Sim |
| Ranking semanal e geral | Depende do rating | Sim |
| Link de convite e deep link no Android | O código de 6 caracteres já resolve | Sim |
| Notificação de convite fora da partida | Precisa de presença online e amigos | Sim |
| Amigos e jogadores recentes | Fora do escopo | Não |
| Conquistas | Fora do escopo | Não |
| Replay jogada a jogada | Fora do escopo | Não |
| iOS | Precisa de um Mac | Não |
| Chat livre | Reações fixas evitam moderação | — |

Regras já decididas para depois: rating ELO com início 1200 e K = 32 (desistência e W.O. contam como derrota); ranking semanal reinicia segunda-feira 00:00 UTC.

## Arquitetura e decisões

Kotlin de ponta a ponta: um módulo compartilhado com as regras do jogo é usado pelo app Android, pelo app web e pelo servidor. O servidor é a autoridade nas partidas online; offline, o app usa o mesmo motor.

```
 Android app ◄──── WebSocket · JSON ────► Server (JVM, Ktor)
 Web app (Wasm) ◄─────────────────────────►   rooms, queue, 15 s clock, DB
      │ plays offline                      │ validates every move
      └──────────────► core ◄──────────────┘
         game engine · rules · win check · bot · protocol models
```

| Ponto | Decisão |
| --- | --- |
| Backend | Servidor próprio em Kotlin com Ktor e WebSockets |
| Autoridade da partida | Servidor valida cada jogada e controla o relógio, usando o módulo `core` |
| Interface | Compose Multiplatform para Android e web (Wasm), uma única base de UI |
| Perfil de convidado | Criado no servidor; o aparelho guarda um token anônimo |
| Matchmaking | Ordem de chegada (FIFO), sem rating |
| Partidas simultâneas | Uma partida online por jogador de cada vez |
| Salas e filas | Em memória no servidor; convidados, partidas e estatísticas num arquivo SQLite (`xo.db`), sem instalação |
| Avaliação | Sem deploy: quem avalia roda servidor, web e Android localmente seguindo o README |

### Módulos do projeto (estrutura gerada pelo KMP Wizard)

| Módulo | Alvos | Conteúdo |
| --- | --- | --- |
| `core` | Android, Wasm, JVM | Motor do jogo, regras, bot minimax, modelos, mensagens do protocolo. Sem dependência de UI |
| `app/shared` | Android, Wasm | Telas Compose, tema, ViewModels, navegação, cliente de rede, armazenamento local |
| `app/androidApp` | Android | Ponto de entrada Android |
| `app/webApp` | Wasm | Ponto de entrada web |
| `server` | JVM | Ktor, WebSockets, salas, fila, relógio, banco de dados |

O que depende de plataforma fica atrás de `expect`/`actual` ou de uma interface com implementação por plataforma (vibração, compartilhar código da sala). O objetivo é manter essa lista mínima e mostrar no README a porcentagem de código compartilhado.

### Mensagens do protocolo (WebSocket, JSON, kotlinx.serialization)

- **Cliente → servidor:** `Hello(token, name, avatar, platform, version)`, `CreateRoom(settings)`, `JoinRoom(code)`, `QuickMatch`, `CancelQueue`, `StartMatch`, `Move(cell)`, `Resign`, `Rematch(accept)`, `Emote(emote)`, `GetProfile`, `Leave` (sai do lobby ou da partida; na partida vale como "Leave match")
- **Servidor → cliente:** `Welcome(token, profile, serverTime)`, `RoomState(room)`, `RoomClosed(reason)`, `MatchStarted(match)`, `MatchState(state)`, `OpponentDisconnected(deadline)`, `OpponentReconnected`, `MatchEnded(result)`, `RematchOffer(from, deadline)`, `RematchDeclined`, `EmoteReceived(emote)`, `Profile(profile)`, `Error(code)`
- Cada mensagem é um objeto JSON com o campo `type`. O `Hello` sem token cria um convidado; com token válido, retoma o perfil. Uma `version` diferente da do servidor recebe `Error(UPDATE_REQUIRED)`.
- Código de sala: 6 caracteres sem os ambíguos 0, O, 1 e I.

O `deadline` é um horário do servidor; o cliente só desenha a contagem. Quem decide o fim do tempo é o servidor.

## Tecnologias e bibliotecas

Versões geradas pelo KMP Wizard (24/11/2026): Kotlin 2.4.21 · Compose Multiplatform 1.12.2 · Material 3 1.12.0-alpha03 · Ktor 3.6.1 · AGP 9.1.1 · Lifecycle (JetBrains) 2.11.0 · Logback 1.6.7 · compileSdk/targetSdk 37 · minSdk 24. Bibliotecas da Ktor usam `version.ref = "ktor"`; o plugin de serialização usa `version.ref = "kotlin"`. As demais entram com a versão estável mais recente (conferir suporte a Wasm em klibs.io).

| Área | Tecnologia ou biblioteca | Módulo |
| --- | --- | --- |
| Interface | Compose Multiplatform (Android + `wasmJs`) | app/shared |
| Recursos | Compose Multiplatform Resources (Fredoka, Nunito, sons) | app/shared |
| Navegação | Navigation Compose da JetBrains (`org.jetbrains.androidx.navigation`) | app/shared |
| Estado | Lifecycle ViewModel da JetBrains + StateFlow | app/shared |
| Concorrência | kotlinx.coroutines | todos |
| Serialização | kotlinx.serialization (JSON) | core |
| Rede (cliente) | Ktor Client + WebSockets; engine OkHttp (Android) e Js (web) | app/shared |
| Armazenamento local | Multiplatform Settings (`multiplatform-settings-no-arg`) | app/shared |
| Servidor | Ktor Server (Netty) + WebSockets | server |
| Banco | SQLite via `sqlite-jdbc` (arquivo `xo.db`, criado sozinho) | server |
| Logs | Logback (servidor) | server |
| Testes | kotlin.test, kotlinx-coroutines-test, Ktor test host | core, app/shared, server |
| CI | GitHub Actions (build + testes); release por tag com APK e web | — |

Requisito da web: navegador recente com suporte a Wasm GC.

## Plano até 7 de dezembro

Marcos: em 28/11 o jogo funciona offline nas duas plataformas; em 2/12, Android × web online.

### 24–25 nov · Base e motor
- [x] Projeto gerado no KMP Wizard e no GitHub
- [x] GitHub Actions rodando build e testes
- [x] Motor do jogo em `core`: tabuleiro, jogada, vitória, empate
- [x] Bot Easy, Medium e Impossible (minimax)
- [x] Testes do motor e do bot (o Impossible nunca perde)

### 26–28 nov · Interface offline
- [x] Tema: cores, Fredoka e Nunito, componentes (botões, cartões, tabuleiro)
- [x] Telas: Sign in (convidado), Home, partida, fim de partida
- [x] vs Bot: dificuldade e peça
- [x] Local: nomes, trocar lados, desfazer, tabletop no mobile
- [x] Layout web com barra lateral e atalhos 1–9
- [x] **Marco: jogo completo offline no Android e na web**

### 29 nov–2 dez · Online
- [x] Servidor Ktor com WebSocket e as mensagens do protocolo
- [x] Perfil de convidado com token
- [x] Criar sala, entrar com código, lobby do anfitrião e do convidado
- [x] Partida validada no servidor com o motor de `core`
- [x] Relógio de 15 s, jogada aleatória no estouro, derrota após dois
- [x] Desconexão: 30 s para voltar, depois W.O.
- [x] **Marco: Android × web jogando online**

### 3–4 dez · Quick match e perfil
- [x] Fila de quick match + sugestão de bot após 20 s
- [x] Revanche com a notificação aceitar/recusar
- [x] Reações fixas
- [x] Banco de dados: estatísticas e histórico
- [x] Tela de perfil
- [x] Settings completo: nome e avatar, vibração, destacar jogadas vencedoras, notificações do navegador, tema escuro, português

### 5 dez · Entrega local
Sem deploy: a avaliação roda tudo localmente (servidor, web e Android) a partir do README.
- [ ] APK assinado no GitHub Releases (tag `v1.0.0`)
- [ ] Teste completo Android × web a partir de um clone limpo

### 6 dez · Apresentação
- [ ] README: o que é, como rodar, diagrama da arquitetura, prints, links
- [ ] Porcentagem de código compartilhado
- [ ] Como a IA foi usada
- [ ] Vídeo curto de uma partida Android × web

### 7 dez · Entrega
- [ ] Folga para imprevistos
- [ ] Conferir o regulamento e enviar

## Ainda em aberto

- [ ] Ler o regulamento da KotlinConf 2027 (requisitos, repositório público, regras sobre IA)
- [x] Confirmar suporte a Wasm de cada biblioteca na versão escolhida