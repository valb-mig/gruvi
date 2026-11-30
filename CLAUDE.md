# gruvi

Personal Android YouTube Music player. Single user, never distributed. Reference apps: SimpMusic and Metrolist (both GPL-3); extraction comes from InnerTubeX (GPL-3, JitPack).

## Modules

- `core/` pure Kotlin (JVM), no Android. Domains: `track`, `source` (pick/resolve/streams port), `play` (health state machine + recovery steps), `catalog` (port), `lib` (port), `lyric`, `event` (raw listening events), `time`, `util`.
- `jvm/` pure JVM adapters: `yt` (InnerTubeX + JSON parsers), `lyric` (LRCLIB), `tag` (Last.fm), `kv` (port + settings), `net`, `codec`, `media/Line` (stream resolution). No Android here.
- `infra/` Android adapters behind the core ports: `db` (Room), `media` (Media3 service, cached data source, health watcher, events diary, endless radio, Auto tree), `kv/Prefs`, `token`, `job`. `Infra.kt` is the facade the app builds from.
- `app/` Compose UI (foundation only, own kit in `ui/kit`) and the composition root (`app/Graph.kt`, manual DI).

## Code standards

- English identifiers, short names; meaning comes from package and file paths.
- No comments in code.
- Abstraction first: core never imports Android or libraries other than coroutines; UI components derive from the kit roots (`tap`, `Btn`, `Line`, `Card`, `Shelf`, `Sheet`).
- UI strings live in `res/values/strings.xml` (pt-BR).
- Anything that is not code is gitignored or removed.

## Commands

Use JDK 17 for Gradle (`JAVA_HOME=/usr/lib/jvm/java-17-openjdk`). Gradle is capped at 4 workers and 3 GB; keep it that way.

- Core tests: `./gradlew :core:test`
- Live YouTube smoke test on the PC JVM: `./gradlew :jvm:test --tests gruvi.jvm.yt.LiveTest -Plive=1 --rerun` (runs on a Java 27 test launcher because InnerTubeX ships Java 21 bytecode)
- Lint: `./gradlew ktlintFormat ktlintCheck`
- Release APK (R8, signed with the debug key): `./gradlew :app:assembleRelease`
- Install: `adb install -r app/build/outputs/apk/release/app-release.apk`

## Release

Version lives in `version=` in `gradle.properties` (`versionCode` = major*10000 + minor*100 + patch). Pushing to the `release` branch runs `.github/workflows/release.yml`, which signs with the `ANDROID_*` secrets (locally from the gitignored `keystore.properties`, a copy lives in `~/.config/gruvi/`) and publishes `gruvi.apk`. Bump the version before pushing to `release`.

## Device

Never start an emulator on the PC. Ask the user to plug the phone (Moto G24, Android 14, 4 GB RAM, 720p) over USB debugging, then use `adb`. Measure performance on release builds only.
