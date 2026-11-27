# iOS plan

iOS is out of scope for the 7 December 2026 delivery (see "Fica para depois" in `docs/SPEC.md`). This document lists what it takes to add it later, so the work can start from a clear checklist. Do it on its own branch (`feat/ios`), one commit per step.

## Goal

Ship an iPhone app from the same codebase, with the same features and rules as Android and web, and cross-play against both through the same server.

The developer works on Linux without a Mac. iOS binaries are therefore built on GitHub Actions macOS runners, and the app is tried in the browser through Appetize.io.

## What is reused

| Part | Reuse | Notes |
| --- | --- | --- |
| `core` (engine, rules, bot, protocol) | As is | Pure Kotlin; only needs the iOS targets |
| `app/shared` (theme, screens, ViewModels, navigation) | As is | Compose Multiplatform is stable on iOS |
| multiplatform-settings, navigation, lifecycle, coroutines, serialization | As is | All publish iOS artifacts |
| Ktor client | Add the Darwin engine | Only once the network client exists |
| `server` | No change | The iOS client speaks the same WebSocket protocol |

## What is missing today

- No iOS targets in `core` or `app/shared`
- No `iosApp` Xcode project
- No iOS implementations of the platform-specific (`expect`) code:
  - `navigation/PlatformNavigation.kt` → `PlatformNavigationEffect` (a no-op on iOS, like Android)
  - The Ktor client engine, once online play exists
- No CI job on macOS

## Steps

### 1. Add the iOS targets (Linux)

- In `core/build.gradle.kts` and `app/shared/build.gradle.kts`, add `iosArm64()` and `iosSimulatorArm64()`.
- In `app/shared`, export a framework for Xcode:

  ```kotlin
  listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
      target.binaries.framework {
          baseName = "Shared"
          isStatic = true
      }
  }
  ```

- Add `iosMain` with the `actual` declarations (`PlatformNavigationEffect` = no-op).
- Add the `MainViewController()` entry point in `app/shared/src/iosMain`:

  ```kotlin
  fun MainViewController() = ComposeUIViewController { App() }
  ```

- On Linux, Kotlin can compile Apple klibs but cannot link the final framework. Check that `./gradlew :core:compileKotlinIosArm64 :app:shared:compileKotlinIosArm64` passes. This catches most errors before using the macOS CI. Confirm that the Kotlin version in use supports klib cross-compilation for Apple targets on Linux.
- Run `core` tests on iOS only in CI (`iosSimulatorArm64Test` needs a Mac).

### 2. Create `iosApp`

- Generate the iOS skeleton with the KMP Wizard (same versions as the project), and copy only `iosApp/` into the repo.
- Keep the Swift side minimal: a SwiftUI `App` that hosts `MainViewController()` through `UIViewControllerRepresentable`, ignoring the safe area so Compose handles insets.
- The Xcode build phase calls Gradle: `./gradlew :app:shared:embedAndSignAppleFrameworkForXcode`.
- Settings:
  - Bundle ID: `com.game.xo_game`
  - Display name: `XO`
  - Minimum iOS version: the one required by the Compose Multiplatform version in use
  - App icon and launch screen in the same colors as Android (`#F3F8FB` background)
- Note the exact scheme name (the Wizard uses `iosApp`); the CI depends on it.

### 3. CI build for the simulator

Create `.github/workflows/ios-simulator-build.yml`. Manual trigger only, because macOS minutes are expensive (free on public repositories; on private ones they count against the quota with a high multiplier).

```yaml
name: Build iOS Simulator App

on:
  workflow_dispatch:

permissions:
  contents: read

jobs:
  build:
    runs-on: macos-latest
    timeout-minutes: 60
    steps:
      - name: Checkout
        uses: actions/checkout@v5

      - name: Set up JDK 21
        uses: actions/setup-java@v5
        with:
          distribution: zulu
          java-version: 21

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v5

      - name: Build for the simulator
        run: |
          xcodebuild \
            -project iosApp/iosApp.xcodeproj \
            -scheme iosApp \
            -configuration Debug \
            -sdk iphonesimulator \
            -arch arm64 \
            -derivedDataPath build \
            CODE_SIGNING_ALLOWED=NO

      - name: Package the app
        run: |
          cd build/Build/Products/Debug-iphonesimulator
          zip -r "$GITHUB_WORKSPACE/iosApp.zip" *.app

      - name: Upload the app
        uses: actions/upload-artifact@v4
        with:
          name: ios-simulator-app
          path: iosApp.zip
          retention-days: 7
```

Match the JDK and action versions to `.github/workflows/ci.yml`. No CocoaPods: the framework is linked directly through the Gradle build phase.

Expect the first runs to fail on Xcode details. Without a Mac, each fix is a commit plus a CI run, so batch fixes when possible.

### 4. Try it in the browser (Appetize.io)

1. Run **Build iOS Simulator App** from the **Actions** tab and download the `ios-simulator-app` artifact (it contains `iosApp.zip`).
2. Upload `iosApp.zip` to Appetize.io (no need to unzip).
3. Open the generated link, pick an iPhone model and iOS version, and start the session.

Check the current free-tier limits on the Appetize.io site before relying on them; they change over time. Validate layouts and rules on Android and web first, and keep Appetize sessions for iOS-specific checks.

### 5. iOS-specific checks

- Safe areas: notch, Dynamic Island, home indicator, landscape
- Back: the swipe-from-edge gesture goes through the same back handlers as Android (quit confirmation during a match)
- Keyboard: name fields, `imeAction` and the keyboard covering the setup sheet
- Haptics: `LocalHapticFeedback` on moves, low time and wins
- Fonts (Fredoka, Nunito) and resources load from `composeResources`
- Local storage: the guest profile survives restarts (multiplatform-settings uses `NSUserDefaults`)
- iPad: the wide layout kicks in at 840 dp, like the web
- Online: WebSocket through the Darwin engine; reconnection after the app goes to background (the 30 s rule)

### 6. Distribution (optional)

- TestFlight or the App Store need an Apple Developer account (US$ 99 per year) and signing in CI (certificates and provisioning profiles stored as GitHub secrets).
- Without it, the simulator build plus Appetize.io is enough for demos.

## Done when

- `core` tests pass on `iosSimulatorArm64` in CI
- The simulator app builds from the manual workflow and runs on Appetize.io
- vs Bot and Local work as on Android
- An iPhone plays online against Android and web through the server
- `docs/SPEC.md` lists iOS as a platform and its plan items are checked
