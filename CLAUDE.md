# gruvi

Personal YouTube Music player for Android and desktop (Linux and Windows), built for one user and published on GitHub Releases for anyone who wants it. Reference apps: SimpMusic and Metrolist (both GPL-3); extraction comes from InnerTubeX (GPL-3, JitPack).

## Layout

Monorepo with three independent Gradle builds sharing one wrapper (`./gradlew -p <build>`) and one version catalog (`gradle/libs.versions.toml`). The apps reach the core only through `includeBuild("../core")` (coordinates `gruvi:domain`, `gruvi:jvm`, `gruvi:db`).

- `core/` pure JVM, no Android, no UI.
  - `domain/` pure Kotlin, only coroutines. Domains: `track`, `source` (pick/resolve/streams port), `play` (health state machine + recovery steps), `catalog` (port), `lib` (port), `lyric`, `event` (raw listening events), `taste`, `graph`, `mix`, `moods`, `tag`, `time`, `update` (`Version`, `Release`, `Releases` port, `Channel`: `v*` for the phone, `desktop-v*` for the PC), `util`.
  - `jvm/` JVM adapters: `yt` (InnerTubeX + JSON parsers), `lyric` (LRCLIB), `tag` (Last.fm), `kv` (port + settings), `net`, `codec`, `media/Line` (stream resolution), `update` (`Github` releases without a token, `Updater`: checks at start and every 4 h, notes each version once, downloads with progress and cancel).
  - `db/` Room entities, DAOs and stores, annotations only (`room-common`). Each app owns its `@Database` (`gruvi.infra.db.Db`) and runs the Room KSP, so both apps share one schema. Playlists, entries and events carry `uid` + `dev` for the future phone/desktop sync.
- `mobile/` Android app.
  - `infra/` Android adapters: `db/Db` (+ migrations), `media` (Media3 service, cached data source, health watcher, events diary, endless radio, Auto tree), `kv/Prefs`, `token`, `job`. `Infra.kt` is the facade.
  - `app/` Compose UI (foundation only, own kit in `ui/kit`) and the composition root (`app/Graph.kt`, manual DI).
  - `tv/` Android TV app (`app.gruvi.tv`, Android 11+, sized for 1 GB of RAM): own Compose UI for the remote (`ui/kit` draws focus in `tap`; the player has lyrics, song details from `track/Sleeve` and the queue side by side, holding OK on a song opens `Menu`), its own `Graph`, 128 MB audio cache, no WorkManager jobs, no in-app updates. Shares `infra/` with the phone, `infra/media/Deck` included.
- `desktop/` desktop app, Linux first (Arch + Hyprland + quickshell), also Windows x64.
  - `infra/` JVM adapters: `db/Db` (bundled SQLite), `mpv` (libmpv via JNA: system `libmpv` loaded `RTLD_LOCAL` on Linux, bundled `libmpv-2.dll` on Windows), `media` (local HTTP proxy that resolves streams and caches to disk, `Deck` queue, health watcher, diary, endless radio, downloads), `dbus` (MPRIS, notifications; inert on Windows), `win` (tray balloon notifications, `gruvi://` registration in HKCU, `Frame`: the window without the system title bar, see Title bar, `Song`: the current track in `%LOCALAPPDATA%\gruvi\now.json` for machine.cortex, since Windows has no MPRIS), `job` (in-process scheduler), `kv` (properties file), `os` (`Os.windows`, XDG or `%APPDATA%` dirs, AWT clipboard, `Solo` single instance over a local socket, `Toast` port). `Infra.kt` is the facade.
  - `app/` Compose Desktop UI ported from mobile (own kit in `ui/kit`), composition root (`app/Graph.kt`), window, tray, mini player, shortcuts, queue restore (`app/Keep.kt`).

## Code standards

- English identifiers, short names; meaning comes from package and file paths.
- No comments in code.
- Abstraction first: `core/domain` never imports Android or libraries other than coroutines; logic used by both apps lives in `core`; UI components derive from the kit roots (`tap`, `Btn`, `Line`, `Card`, `Shelf`, `Sheet`).
- UI strings in pt-BR: `mobile/app/src/main/res/values/strings.xml` and `desktop/app/src/main/composeResources/values/strings.xml` (`R.string.x` from `gruvi.ui.res`).
- Anything that is not code is gitignored or removed.

## Commands

Use JDK 17 for Gradle (`JAVA_HOME=/usr/lib/jvm/java-17-openjdk`). Gradle is capped at 4 workers and 3 GB in each build's `gradle.properties`; keep it that way. Tests and the desktop app run on JDK 27 because InnerTubeX ships Java 21 bytecode (`-Ptestjdk=` and `GRUVI_JDK` override).

- Core tests: `./gradlew -p core :domain:test`
- Live YouTube smoke test: `./gradlew -p core :jvm:test --tests gruvi.jvm.yt.LiveTest -Plive=1 --rerun`
- Lint: `./gradlew -p <core|mobile|desktop> ktlintFormat ktlintCheck`
- Release APK (R8, signed with the debug key unless `mobile/keystore.properties` exists): `./gradlew -p mobile :app:assembleRelease`
- Install APK: `adb install -r mobile/app/build/outputs/apk/release/app-release.apk`
- TV APK: `./gradlew -p mobile :tv:assembleRelease`, then `adb connect <ip>:5555` and `adb install -r mobile/tv/build/outputs/apk/release/tv-release.apk`
- Desktop run: `./gradlew -p desktop :app:run` (`--args="--tray"` starts hidden)
- Desktop db test: `./gradlew -p desktop :infra:test --tests gruvi.infra.db.DbTest`
- Desktop live player test (plays a few seconds at low volume, uses the real data dirs, close the app first): `./gradlew -p desktop :infra:test --tests gruvi.infra.LiveTest -Plive=1 --rerun`
- Desktop screenshots to `desktop/app/build/shots` (real data dirs, close the app first): `./gradlew -p desktop :app:test -Pshot=1 -Ppages=home,search,queue,full,artist,dock -Pplay=1 --rerun` (`-Pbar=1` draws the Windows caption buttons, `-Pmouse=x,y` hovers a point, `-Pclick=x,y` clicks one first, `-Pflash=pause|play|mute|<volume>` shoots the center flash mid-animation)
- Desktop install to `~/.local` (launcher entry, icon, `gruvi` on PATH): `desktop/dist/install.sh`
- Windows dev build, no installer, straight into the Windows VM (dockur, `~/VMs/windows`, `shared/` is `\\host.lan\Data` inside it): `./gradlew -p desktop :app:windows -Pinto=$HOME/VMs/windows/shared/gruvi-dev` (about 15 s), then open `\\host.lan\Data\gruvi-dev\gruvi.cmd` in the VM; the console shows the log. It runs on the portable JRE 21 in `shared/jre` and needs `libmpv-2.dll` in `desktop/app/build/native/windows-x64/` (`gh release download --repo shinchiro/mpv-winbuild-cmake --pattern 'mpv-dev-x86_64-2*.7z' -O mpv.7z && bsdtar -xOf mpv.7z libmpv-2.dll > desktop/app/build/native/windows-x64/libmpv-2.dll`). It shares data and the single-instance socket with an installed gruvi in the VM, so quit that one first. Samba hands the folder out with directory leases that writes from the host never break, so after writing to `shared/` run `docker exec windows smbcontrol smbd close-share Data` or Explorer keeps showing the old listing. Sound only over RDP: `xfreerdp3 /v:127.0.0.1 /u:valb /sound`.
- Windows installer: Inno Setup 7 script `desktop/dist/gruvi.iss` (per-user in `%LOCALAPPDATA%\Programs\gruvi`, `gruvi://` in HKCU) with the whole window drawn in its Pascal code: borderless 540 x 360 with Windows 11 rounded corners, the logo writing itself (strip `desktop/dist/setup/escrita.png`), our 3 px bar, a log of plain steps, and its own uninstall confirm (with "apagar dados"), progress and done screens (mocha `gruvi-ambiente` v36, option A). The images in `desktop/dist/setup/` are 2x renders of the mocha components. The uninstall entry runs `unins000.exe /SILENT`, which skips Inno's native dialogs but keeps the progress window; `/VERYSILENT` (winget, `install.ps1`) shows nothing. Installer and uninstaller close a running gruvi with `gruvi.exe --quit` (asks the open instance through `Solo` to quit and waits for the socket to go). Pascal Script gotchas: `TBitmapImage` keeps aspect ratio when stretching, `/` between integers truncates (use `div` on `Int64`), and `ModalResult` is not exposed on `TBitmapButton` or `TSetupForm`.
- Windows installer locally, without CI: Inno 7.1.1 in a Wine prefix at `desktop/app/build/wine` (`gh release download is-7_1_1 --repo jrsoftware/issrc --pattern 'innosetup-7.1.1-x64.exe'`, then `wine innosetup-7.1.1-x64.exe /VERYSILENT /CURRENTUSER /DIR='C:\inno'`), the Windows app image extracted from a CI `gruvi-windows.zip` into `desktop/app/build/image` (copy fresh `app-*.jar` and `infra-*.jar` from `:app:windows` over the hashed ones), then from `desktop/dist`: `WINEPREFIX=$PWD/../app/build/wine wine 'C:\inno\ISCC.exe' /Q /DVersion=0.2.0 '/DApp=Z:\...\image\gruvi' '/DOut=Z:\home\valb\VMs\windows\shared' gruvi.iss`. It also runs under Xvfb + Wine for a quick look (no rounded corners or Segoe UI there).

## Release

- In-app updates (#30): both apps hold an `Updater` in `Graph`. A newer release shows the note once per version (PC `shell.note` + `shell.call`, phone `Note` above the mini player in `Root`) and the "Versão nova" card at the top of Ajustes (`ui/settings/Update.kt`, mocha `gruvi-ambiente` v37 option B). Atualizar downloads the asset, checks its SHA-256 against the `digest` GitHub gives for it (no match or no digest deletes the file and fails) and installs: the phone through `PackageInstaller` (`infra/update/Apk.kt`, receiver `Installed`, `REQUEST_INSTALL_PACKAGES`, the Android dialog still confirms), Windows runs the downloaded `gruvi-setup.exe` (it quits gruvi with `--quit`), Linux under `~/.local/opt/gruvi` swaps the folder and restarts (`infra/os/Install.kt`); `.deb`, `.rpm`, AppImage, zip and Scoop installs only open the release page. To see the card locally, run the ShotTest with `-Pversion=0.2.0` and empty `XDG_*` dirs.

- Pushing to `release` runs both workflows; each publishes only when its own version has no release yet and skips with a notice otherwise, so one push can ship the APK, the desktop or both.
- Mobile: version in `mobile/gradle.properties` (`versionCode` = major*10000 + minor*100 + patch). `.github/workflows/release.yml` signs with the `ANDROID_*` secrets (locally from the gitignored `mobile/keystore.properties`, a copy lives in `~/.config/gruvi/`) and publishes `gruvi.apk` as tag `vX.Y.Z` (latest).
- Desktop: version in `desktop/gradle.properties`. `.github/workflows/desktop.yml` builds on Ubuntu (AppImage, `.deb`, `.rpm`, `gruvi-desktop.tar.gz` with `gruvi.desktop` and `gruvi.png` inside, `install.sh`) and on Windows (`gruvi-setup.exe` from Inno Setup 7.1.1, `gruvi-windows.zip`, `install.ps1`, with the latest `libmpv-2.dll` from shinchiro/mpv-winbuild-cmake), then a `publish` job releases all of them as tag `desktop-vX.Y.Z`, bumps the Scoop manifest `bucket/gruvi.json` (version, URL, SHA256) on `main`, and opens the winget PR for `valb-mig.gruvi` when the `WINGET_TOKEN` secret exists (winget-releaser needs the first version already in `microsoft/winget-pkgs`) (never latest, so `releases/latest/download/gruvi.apk` keeps pointing at the APK). Pull requests touching the desktop build the packages as an artifact without publishing.
- Install for users: `install.sh` at the root (`curl -fsSL https://raw.githubusercontent.com/valb-mig/gruvi/main/install.sh | sh`) finds the newest `desktop-v*` release through the GitHub API and installs it in `~/.local/opt/gruvi`; `--remove` uninstalls. `install.ps1` (`irm https://raw.githubusercontent.com/valb-mig/gruvi/main/install.ps1 | iex`) does the same on Windows by running the newest `gruvi-setup.exe` with `/VERYSILENT` (installs to `%LOCALAPPDATA%\Programs\gruvi`); `-Remove` runs `unins000.exe /VERYSILENT`. `desktop/dist/install.sh` builds from source into the same place.

## Device

Never start an emulator on the PC. Ask the user to plug the phone (Moto G24, Android 14, 4 GB RAM, 720p) over USB debugging, then use `adb`. Measure performance on release builds only.

## Title bar

On Windows `Head` (`ui/Root.kt`) is also the title bar, and `Caps` (`ui/Caps.kt`) draws minimize, maximize and close on top of everything. The window stays a normal decorated AWT frame: `infra/win/Frame.kt` replaces its window procedure and the one of Compose's child canvas through JNA, removes only the top of the non-client area (`WM_NCCALCSIZE`) and answers `WM_NCHITTEST` from `Zone`, so borders, snapping, shadow and the Windows 11 layouts menu stay native. The buttons are clicked and hovered through non-client messages, never by Compose: `Zone.hot` and `Zone.zoomed` tell `Caps` how to draw. Anything clickable placed in `Head` needs `Modifier.solid(name)`, or it drags the window instead. With the stage, the search or a sheet open, only the top 24 dp drag. On Linux `LocalZone` is null and nothing of this exists: the environment decides about the bar, and Compose runs there as an X11 client.

## Desktop runtime

Linux needs `mpv` (libmpv) from the system. Data in `~/.local/share/gruvi` (db, vault), config in `~/.config/gruvi/kv.properties`, cache in `~/.cache/gruvi` (2 GB audio LRU, images, covers), single-instance socket in `$XDG_RUNTIME_DIR/gruvi/gruvi.sock`. Windows: data and config in `%APPDATA%\gruvi`, cache and socket in `%LOCALAPPDATA%\gruvi`. Closing the window hides it; quit from the tray, MPRIS or `ctrl+Q`. Launching again raises the running instance. Never kill processes with a pattern that also matches your own shell command (use `pgrep -f '[g]ruvi…'`).
