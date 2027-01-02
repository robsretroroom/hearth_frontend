# Hearth

[![Latest release](https://img.shields.io/github/v/release/robsretroroom/hearth_frontend?include_prereleases&label=release)](../../releases)
[![Build](https://img.shields.io/github/actions/workflow/status/robsretroroom/hearth_frontend/build.yml?branch=main&label=build)](../../actions)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue.svg)](LICENSE)
![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84)

A controller-first launcher and library for retro games on Android handhelds.
Hearth starts your emulators and keeps your collection tidy. It contains no games, firmware or keys.

> **Test versions.** 0.3.0 "Firelight" is out as test versions, and this page describes them. Make a backup first (Settings, Backup): to go back to 0.2.2, the last full version, you have to uninstall Hearth. Cauldron, RetroArch and a few other launches are tested; many others are written from the emulators' documentation and marked "not verified" in the app. Please report what works and what does not.

## What it does

- **One library for every platform.** Point Hearth at your games folder and it adds each platform folder it recognises (`snes`, `psx`, `switch` and so on). "Create a Hearth folder" makes the whole tree, including `Roms/bios`. It is the one folder for every Hearth app: games, backups and shared favorites.
- **Built for a handheld.** Everything works with a controller, on 16:9 first and any other aspect ratio too. Home, Showcase and list views, favorites, hidden games and collections.
- **Artwork.** Covers, heroes and logos from SteamGridDB, TheGamesDB and other sources, with your own pictures as an override.
- **Starts your emulators.** Launch commands become an Android intent, never a shell command. You can edit the command of every platform.
- **Cauldron.** The companion emulator (a Lemuroid fork) starts with a seamless handover in Hearth's colours, and favorites and hidden games are shared between the two apps through small files in the Hearth folder (`Hearth/Shared`).
- **Switch games.** Hearth can install Skewer, finds the games it has built and hands its Starting screen over to it.
- **Firelight.** One warm look and one set of sounds, in Dark, Light and AMOLED, with an accent colour that colours all of it. Held sideways or upright.
- **Everything together.** The other Firelight apps can follow Hearth's look with their "Match Hearth" switch.
- **PC and Android games.** GameNative, Winlator, DroidDeck, Peanuts Native and installed apps can sit beside your other games.
- **Two editions.** *Standard*, and *QAM* with the quick menu for handhelds that need it (extra permissions: write settings, notification policy, Wi-Fi state).
- **Backups.** One JSON file in `Hearth/Backups`, and the pictures you chose yourself beside it in `Artwork/hearth`; API keys are left out unless you turn that on.

## Install

1. Open the [Releases page](../../releases) and download `Hearth-<version>.apk` (standard) or `Hearth-<version>_QAM.apk`.
2. Check the download against the `.sha256` file next to it.
3. Allow installs from your browser or file manager when Android asks, then install.
4. Follow the setup steps and allow **All files access** so Hearth can read your games.

Hearth needs **Android 12 or newer** (0.2.2: Android 15). It is distributed only through GitHub.

> Coming from a build older than 0.1.5.10? Make a backup in Settings and uninstall the old Hearth once. Those builds used a temporary signing key; from 0.1.5.10 on, updates install normally.

## First steps

1. Pick your games folder. Hearth adds every platform folder it recognises.
2. Settings, Artwork: add a free API key for SteamGridDB or TheGamesDB.
3. Optional: Settings, Home and layout, Home app, to start Hearth when you press Home. Shortcut-based launching (Peanuts Native, DroidDeck, Winlator) only works when Hearth is the home app.

## Emulator support

| Emulator | State |
| --- | --- |
| Cauldron | Supported. Companion app, started through its own intent. |
| Skewer | Supported since 0.3.0, for Switch games. Peanuts Native stays the default. |
| RetroArch | Launch command from the Pegasus documentation. Most likely to work. |
| Azahar, Eden and similar | Found by app name and started with an intent Android resolves at launch. |
| Every other emulator | Written from documentation and **not verified**. Marked as such in the app. |
| Peanuts Native, DroidDeck, Winlator | Shortcut-based; Hearth must be the home app. |
| GameNative | Games come from its frontend export folder. |

RetroArch's private folder is not visible to Hearth, so it cannot warn about a missing core or BIOS.

When a game does not start: Settings, System, **Copy launch log**, and attach it to your bug report.

## Privacy and safety

- No account, no analytics, no tracking. The only network use is artwork lookups, update checks and emulator downloads you ask for.
- Launch commands are parsed into intents. Nothing runs through a shell.
- Launch profiles from the internet are never applied silently; Hearth shows what each one starts and asks first.
- API keys stay in the app's private storage.
- Hearth asks for broad permissions on purpose: *All files access* (read your games, write backups), *query all packages* (find installed emulators), and *install/delete packages* (install or remove emulators you choose). This is why it is not on Google Play.

## The Firelight family

Hearth is one of six Android apps that share one design, Firelight, and all work with a controller. Each one also works without the others.

| App | What it is |
| --- | --- |
| **Hearth** | Launcher and library for retro games |
| [Cauldron](https://github.com/robsretroroom/cauldron_emulator) | Emulator for classic systems |
| [Skewer](https://github.com/robsretroroom/skewer_native) | Runs Switch games you dumped yourself, a fork of Peanuts Native |
| [Ember](https://github.com/robsretroroom/ember_keyboard) | On-screen keyboard |
| [Wildfire](https://github.com/robsretroroom/wildfire_browser) | Web browser |
| [Woodpile](https://github.com/robsretroroom/woodpile_files) | File app |

The design guide and the shared building blocks have their own repository, [firelight_kit](https://github.com/robsretroroom/firelight_kit).

## Build

`main` still holds the last full version. The code of 0.3.0 is on the branch [`release-0.3.0`](../../tree/release-0.3.0). After cloning that branch, fetch the Firelight kit with `git submodule update --init firelight_kit`: the build needs it, and GitHub's ZIP files don't contain it.

Open the folder in Android Studio (Gradle 8.10.2, JDK 17, Android SDK 35). There is no Gradle wrapper.

```
app/src/main/kotlin/app/hearth/home/
  Models.kt  Catalog.kt  Store.kt        data, platform and emulator lists, saving
  LaunchEngine.kt  Installer.kt          intents, command parser, emulator install
  Scanner.kt  Scrapers.kt  Importers.kt  library and artwork
  Backup.kt  SharedGames.kt  Updater.kt  backup, sharing with Cauldron, updates
  ui/                                    Compose screens and UI kit
```

## Contributing

Bug reports, emulator reports and feature requests are welcome; please use the [issue templates](../../issues/new/choose). See [CONTRIBUTING.md](CONTRIBUTING.md) before sending code, and [SECURITY.md](SECURITY.md) for security problems.

## Licence

[GPL-3.0](LICENSE). Versions up to 0.1.5.13 were released under the MIT license. Copyright and third-party notices are in [NOTICE.md](NOTICE.md). Emulators and games are not part of Hearth and have their own licenses.
