# Notes for new chats

**To take over: read this file, then `docs/STATUS.md`, then wait for Paul.**

Before you change anything on screen, read `firelight_kit/FIRELIGHT.md`. Use the kit's parts and values. Never change the kit or the
guide here. If a rule is missing or unclear, stop and tell Paul, so he can ask the guide chat.

## What this is
Hearth is a game launcher and home app for Android handhelds with a controller, one of seven apps with the shared design "Firelight".
Each app has its own chat; the guide chat owns the kit and the guide. Chats can't talk to each other: Paul pastes the messages.
- **Work branch: `firelight-kit`.** A push runs the tests through draft pull request #1: leave that open. It releases nothing.
- **`release-0.3.0`:** test versions are built from it. **`main`:** the last full version. A push there publishes one: never without Paul's word.
- After cloning: `git submodule update --init firelight_kit`. The submodule stays at the commit Paul's message names.

## Paul's rules
- Plain, short English. A question comes with a suggestion and stands alone at the end.
- **Build, push or release only on his word.** What he reports or wishes goes on the list in `docs/STATUS.md` until he says "start". For a
  fault: explain the cause first. What he hasn't seen yet: show a picture before building it.
- **On "start"** build, test and release the version as a pre-release yourself, when every test ran and passed and only the expected
  pictures changed. Ask only if data could get lost or something contradicts a decision of his. New ideas go on the list.
- **Stop before the release and report first** when it changes backups, restoring, saves, or deleting and moving files, or when data could get lost.
- A full release and any push to `main` only on his word. Don't ask when it comes.
- **Going back by going forward:** Hearth never offers an older version: Android refuses it without root, and older versions may not read the newer data. When a
  version is bad, the last good one is released again under a higher number, after checking that it reads what the bad one wrote. Everyone then gets it through "Update".
- The report: ten lines at most. Version, tests, changed pictures and why, what only he can try.
- New instructions come on top of old decisions. If one clashes, stop at that point and ask.
- Focus, keys and what a button does stay as they are unless he agreed. Check work once. Read only what is new in the guide.
- The repo is public: no keys, no passwords, nothing private.

## Where things are (`app/src/main/kotlin/app/hearth/home/`)
| File | What |
|---|---|
| `AppViewModel.kt`, `Models.kt`, `Store.kt` | the app's logic; its data; the one `Store` of the library: always `Store.of(context)` |
| `GameStart.kt`, `LaunchEngine.kt`, `Catalog.kt` | which app starts a game; how; the emulators and platforms |
| `Roost.kt`, `ThemeProvider.kt` | what Roost gets, and its start; the look for the other apps. Never rename or remove a name in them |
| `Suite.kt`, `Scanner.kt`, `Nutshells.kt`, `SharedGames.kt` | the Hearth folder, scans, Skewer's built games, favorites shared with Cauldron |
| `Backup.kt`, `OwnPictures.kt`, `Pictures.kt`, `Scrapers.kt` | backups, Paul's own pictures in them, artwork |
| `Updater.kt`, `Installer.kt` | Hearth's update; installing emulators |
| `ui/Licences.kt` | every part of the app with its licence. A new library or font: also in `NOTICE.md`, a test compares them |
| `ui/` | the screens; `firelight/hearth/` is the bridge to the kit. `ScaleSpec.kt` is the same in Cauldron |

## Tests
- `gradle -Pfirelight=true testStandardDebugUnitTest --tests "app.hearth.home.*"` (Java 17, Gradle 8.10.2, Android SDK 35; the SDK stays outside the repo).
  `FirelightShotsTest` draws the screens into `app/build/screens`; `real_…` are Hearth's real ones.
- **Android's SDK:** Paul accepts Google's licence for it. Every chat for this app may download the SDK into its own workspace, outside the repo, without
  asking again. If Google's servers can't be reached from there, don't look for a way around it: GitHub builds.
- `python3 tools/firelight-pictures.py compare app/build/screens docs/firelight-pictures` names what changed. Look at every changed picture.
- At GitHub read the log of the job `pictures`: `TESTSUITE`, ` e: `, `FIRECHANGE`. The changed and new pictures stand in it as `FIREPIC`. The tool comes from the kit's `main`, `tools/`: never change it here.
- After a run that failed: `[only besideSquare32 CrashTest]` in the first line of the commit runs only these. The full run comes once, at the end.
- If only the download of the test library was refused, run the job again.

## A test version, step by step
1. Move the submodule to the kit, read its section in `CHANGES.md`, make the changes with tests.
2. `app/build.gradle.kts`: version name and `versionCode`, one higher. `CHANGELOG.md`: a section like the last one. Its first three points (54
   letters at most) are what the update window shows; the kit is named at the end.
3. Test here if possible, push to `firelight-kit`, read the log. Save the right pictures in `docs/firelight-pictures`, commit with `[skip ci]`.
4. Push the tested commit to `release-0.3.0`, then `gh api -X POST repos/robsretroroom/hearth_frontend/actions/workflows/build.yml/dispatches -f ref=release-0.3.0`.
5. Check: a pre-release with 4 files, checksums right, signed with `abc629a5bd5ac5dc…`, `releases/latest` and `main` unchanged.
6. Bring `docs/STATUS.md` up to date, commit with `[skip ci]`, push, report.

**Change `docs/STATUS.md` with every version and every decision of Paul's.** One page: what is done goes out, git keeps it. Copy nothing from the guide.
