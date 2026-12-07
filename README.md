# XO

Online tic-tac-toe for Android and the web, written in Kotlin end to end. The same game rules run in the Android app, in the browser (Kotlin/Wasm) and on the Ktor server, which referees every online match.

**Latest release: [XO 1.0.0](https://github.com/joelfombe/xo-game/releases/tag/v1.0.0)**, with a signed Android APK and the production web build. Both still need the server from step 1 of [Running it locally](#running-it-locally) for online play; Bot and Local games work offline.

## Features

- **Bot** (Easy, Medium, Impossible) and **Local** two-player games, fully offline
- **Quick match**: a queue pairs two players on any platform, with a "Match found!" intro and a bot suggestion after 20 s
- **Private rooms** with a 6-character code, best of 1, 3 or 5, and a move timer
- **Server-side clock**: 15 s per move, a random move on timeout, two timeouts in a row lose the game
- **Reconnection**: 30 s to come back before the match is lost by forfeit
- **Rematch** offers with accept/decline, and five fixed **reactions** (GG, Nice!, Oops, Haha, Wow)
- **Profile** with online stats (games, win rate, streaks) and match history, kept in SQLite on the server
- Guest accounts only: pick a name and an avatar and play (both can be changed later)
- **Settings**: sound, vibration (Android), browser notifications (web), winning-move hints for Bot and Local games, light/dark/system theme, English or Portuguese

## Screenshots

### Android

| | | |
| --- | --- | --- |
| <img src="screenshots/android-home.png" alt="Home screen on Android" width="220"> | <img src="screenshots/android-online.png" alt="Quick match on Android against a web player" width="220"> | <img src="screenshots/android-rematch.png" alt="Rematch offer from a web player" width="220"> |
| Home | Quick match: Android against a web player | Rematch offer from the other player |
| <img src="screenshots/android-bot.png" alt="Match against the bot on Android" width="220"> | <img src="screenshots/android-profile.png" alt="Profile with stats and match history on Android" width="220"> | <img src="screenshots/android-home-dark.png" alt="Home screen in dark theme on Android" width="220"> |
| Playing the bot | Profile: stats and match history | Dark theme |

### Web

| | |
| --- | --- |
| <img src="screenshots/web-home.png" alt="Home screen" width="420"> | <img src="screenshots/web-online.png" alt="Online match in a private room" width="420"> |
| Home: quick match, bot, local game and private rooms | Online match, refereed by the server, with a 15 s move clock |
| <img src="screenshots/web-room.png" alt="Private room with its code" width="420"> | <img src="screenshots/web-disconnect.png" alt="Opponent lost connection" width="420"> |
| Private room: share the 6-character code | Reconnection: 30 s for the opponent to come back |
| <img src="screenshots/web-bot.png" alt="Match against the bot" width="420"> | <img src="screenshots/web-profile.png" alt="Profile with stats and match history" width="420"> |
| Playing the bot, with the move list | Profile: stats and match history |
| <img src="screenshots/web-signin.png" alt="Guest sign-in" width="420"> | <img src="screenshots/web-home-dark.png" alt="Home screen in dark theme" width="420"> |
| Guest sign-in: a name and an avatar | Dark theme |

## Architecture

Both clients are thin entry points over the same `app/shared` module: Compose Multiplatform screens driven by ViewModels that expose `StateFlow`s of UI state. Bot and Local games run entirely on the device with the rules from `core`. Online games go through a single WebSocket client to the Ktor server, which uses the very same `core` to validate every move and is the only authority on wins, timeouts and forfeits.

```mermaid
flowchart TB
    subgraph Clients
        android["<b>app/androidApp</b><br/>Android · Compose"]
        web["<b>app/webApp</b><br/>Kotlin/Wasm · Compose"]
    end

    subgraph shared["app/shared (Compose Multiplatform)"]
        ui["Compose UI<br/><i>screens · theme · navigation</i><br/>(expect/actual: clipboard, share,<br/>sound, notifications, server URL)"]
        vm["ViewModels<br/><i>BotMatch · LocalMatch · OnlineMatch</i><br/>StateFlow"]
        client["OnlineClient<br/><i>Ktor client WebSocket</i><br/>reconnect · session"]
        prefs[("Preferences / ProfileStore<br/><i>multiplatform-settings</i>")]
    end

    subgraph core["core (Kotlin Multiplatform: Android · Wasm · JVM)"]
        engine["Game engine<br/><i>Board · GameState · win lines</i>"]
        series["Series rules<br/><i>best of 1/3/5 · move time limit</i>"]
        bot["Bot<br/><i>Easy · Medium · Impossible (negamax)</i>"]
        protocol["Protocol<br/><i>ClientMessage · ServerMessage</i><br/>kotlinx.serialization JSON"]
    end

    subgraph server["server (JVM · Ktor / Netty)"]
        ws["WebSocket endpoint /ws<br/><i>Connection · Guests</i>"]
        game["GameServer<br/><i>quick match queue · private rooms</i>"]
        session["MatchSession<br/><i>15 s move clock · reconnection · rematch</i>"]
        db[("SQLite<br/><i>xo.db: guests, stats, history</i>")]
    end

    android --> ui
    web --> ui
    ui --> vm
    vm --> prefs
    vm --> client
    vm -->|"offline games"| engine
    vm --> bot
    engine --> series
    bot --> engine
    client --> protocol
    client <-->|"WebSocket · JSON"| ws
    ws --> protocol
    ws --> game
    game --> session
    session -->|"validates every move"| engine
    session --> db
```

| Module | Targets | Contents |
| --- | --- | --- |
| `core` | Android, Wasm, JVM | Game engine, series rules, minimax bot, protocol messages |
| `app/shared` | Android, Wasm | Compose Multiplatform UI, ViewModels, navigation, WebSocket client |
| `app/androidApp` | Android | Android entry point |
| `app/webApp` | Wasm | Web entry point |
| `server` | JVM | Ktor WebSockets, rooms, quick match queue, clock, SQLite store |

About 97 % of the client code lives in `commonMain`; only clipboard, sharing, sounds, settings storage and the server address are platform specific.

## Running it locally

Requirements: JDK 17 or newer (21 recommended). The Android app also needs the Android SDK (Android Studio is the easiest way). The web app needs a recent browser with Wasm GC support (Chrome, Firefox, Edge or Safari 18.2+).

On Windows, use `gradlew.bat` instead of `./gradlew`.

### 1. Server

```bash
./gradlew :server:run
```

It listens on port 8081 and creates `xo.db` (SQLite) in the `server` folder on first run. Set `PORT` or `XO_DB` to change them.

### 2. Web

```bash
./gradlew :app:webApp:wasmJsBrowserDevelopmentRun
```

The app opens at <http://localhost:8080> and connects to `ws://<page host>:8081/ws`.

That is the development build: quick to compile, but large and slow to start. To try the optimized build, which loads much faster, run:

```bash
./gradlew :app:webApp:wasmJsBrowserProductionRun
```

It takes longer to compile and serves the same address. `./gradlew :app:webApp:wasmJsBrowserDistribution` writes the static files to `app/webApp/build/dist/wasmJs/productionExecutable` for any web server.

### 3. Android

Start an emulator (or plug in a phone with USB debugging), then:

```bash
adb reverse tcp:8081 tcp:8081
./gradlew :app:androidApp:installDebug
```

The app tries `ws://127.0.0.1:8081/ws` first (works through `adb reverse`, on an emulator or a USB phone) and falls back to `ws://10.0.2.2:8081/ws` (the emulator's address for the host). On Android 17 the app asks for the *nearby devices* (local network) permission on first launch: allow it, or the emulator address is blocked. With `adb reverse` the app goes through localhost and works either way. You can also run the `androidApp` configuration from Android Studio. To point a build at another server, add `-Pxo.serverUrl=ws://<host>:8081/ws`.

To skip the build, install the signed APK from the [1.0.0 release](https://github.com/joelfombe/xo-game/releases/tag/v1.0.0) instead: `adb install xo-1.0.0-release.apk` (keep the `adb reverse` above).

### Playing online with yourself

Each browser profile keeps its own guest, so open the game twice as two different players:

- <http://localhost:8080> in one tab and <http://127.0.0.1:8080> in another (different addresses keep separate guests), or a private window, or
- the web app and the Android app.

Then press **Play now** on both for a quick match, or create a room on one and join it with the code on the other.

## Tests

```bash
./gradlew check
```

Runs the engine and bot tests (`core`), the server tests (rooms, matches, clock, quick match, rematch, reactions, SQLite) and the shared UI tests. Individual suites:

- `./gradlew :server:test`
- `./gradlew :app:shared:testAndroidHostTest`
- `./gradlew :app:shared:wasmJsTest`

## Releases

The version comes from the latest `vMAJOR.MINOR.PATCH` git tag: the tagged commit gets the tag without the `v`, later commits get `-dev.N`. Pushing a tag such as `v1.0.0` runs the `Release` workflow, which builds a signed APK and the production web app and attaches both to a GitHub release. The current one is [v1.0.0](https://github.com/joelfombe/xo-game/releases/tag/v1.0.0).

## Languages, libraries and tools used

- [Kotlin](https://kotlinlang.org/) and [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html) (Android, Kotlin/Wasm and JVM targets)
- [Kotlin Coroutines](https://github.com/Kotlin/kotlinx.coroutines)
- [Kotlinx Serialization](https://github.com/Kotlin/kotlinx.serialization) (JSON protocol between clients and server)
- [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/) and [Compose Multiplatform resources](https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-multiplatform-resources.html) (UI, fonts, sounds, English and Portuguese strings)
- [Jetpack Compose](https://developer.android.com/jetpack/compose) and [Material 3](https://m3.material.io/)
- [Android Architecture Components](https://developer.android.com/topic/architecture): ViewModel and Lifecycle (multiplatform)
- [Navigation Compose](https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-navigation.html) (multiplatform), with browser history support on the web
- [Ktor client](https://ktor.io/docs/client-create-and-configure.html) (WebSockets, OkHttp on Android, JS engine on the web)
- [Ktor server](https://ktor.io/docs/server-create-a-new-project.html) (Netty, WebSockets)
- [SQLite](https://www.sqlite.org/) through [sqlite-jdbc](https://github.com/xerial/sqlite-jdbc) on the server
- [Multiplatform Settings](https://github.com/russhwolf/multiplatform-settings) (preferences and guest profile on the device)
- [Logback](https://logback.qos.ch/) (server logs)
- [kotlin.test](https://kotlinlang.org/api/latest/kotlin.test/), [kotlinx-coroutines-test](https://github.com/Kotlin/kotlinx.coroutines/tree/master/kotlinx-coroutines-test) and [Ktor test host](https://ktor.io/docs/server-testing.html)
- [Gradle](https://gradle.org/) with a version catalog, and [GitHub Actions](https://github.com/features/actions) for signed releases

## Platforms

XO runs on Android and on the web, with a Ktor server in between. iOS was part of the original idea, since Compose Multiplatform supports it and almost all of the code already lives in shared modules. I left it out because I don't have a Mac: building, signing and testing an iOS app needs Xcode, and shipping something I could not run on a real device or simulator was not an option. So I focused on the two platforms I could build, test and polish end to end. Adding an `iosApp` entry point on top of `app/shared` is the natural next step.
