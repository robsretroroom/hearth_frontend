# Status

Up to date on 2 January 2027. How we work is in `CLAUDE.md`; rules of the design are in `firelight_kit/FIRELIGHT.md` and not repeated here.

**Newest test version: 0.3.0-rc31** (a pre-release, commit `b9b16a7`, 863 tests), versionCode 58, kit alpha (`283e6b6`, 44 in the code). Newest full version: 0.2.2. From now on a round has the same number in all seven apps.

## List for the next version: 0.3.0-rc32
**Built on `firelight-kit`, not released (2 January).** The tested commit is `f20b93e`: all 955 tests passed, the full run took under 12 minutes. The new and changed pictures are saved in `docs/firelight-pictures`. **Now wait:** the
guide chat looks at them, and Paul says "release" ("See-through menus" goes into the backup, so it never goes out by itself). Then push `firelight-kit` to `release-0.3.0`; only `docs/` has changed since the tests. The round is
`rounds/rc32.md` on the kit's `main`, with kit beta (`d27003c`).
- **Beside the platform tabs (Paul, 2 January):** where the tabs would get less room because of the sign, only the ember stands there, without a number and without room of its own: on 4:3 and square in the gap between the last round
  button and the time, on a phone upright in the strip left of the battery. Nothing in the header moves when work begins or ends. A tap on the ember, the time or the battery opens its window. Hearth measures the room, so this also counts for 16:9
  while the quick menu's button is there, if the number doesn't fit beside the tabs.
- **L1 and R1 beside the platform tabs (Paul, 2 January)** stand there only where every platform has room between them. Decided once for the screen: with the longest name in the row, the widest time of the chosen format and a
  battery of 100%, never by the open platform or the moment. The buttons work as before. On a phone upright they always stay. A name too long even without them: its beginning can be read, only its end fades.
- **Quicker tests (Paul, 2 January):** the picture tool comes from the kit's `main`, and only changed and new pictures stand in the log.

Paul's points for Hearth (1 January):
- **One small sign for running work,** in place of the loading line, the pill at the top and the card of a download. The rule stands in the guide (`FIRELIGHT.md` on the kit's `main`).
- **A page after a crash** (Hearth has none today), as the guide has it: "Hearth stopped", one sentence that also says what is safe, "Continue" and "Copy details". Nothing is sent by
  itself, and the details contain no keys or passwords. If Hearth crashes again right away it must not go round in a circle, because it is also the Home app: with a test.
  Paul said yes to its picture, with six points: see `Crash.kt`, `StoppedPage.kt`, `CrashTest.kt`.
- **"Home and layout"** on a square screen with the quick menu: smaller letters where the title doesn't fit.
- **"Simulate screen":** the line is "Shows Hearth as on another screen".

New for Hearth in the round, besides what every app gets:
- **"See-through menus",** a switch, off at first. It goes into the backup like the other settings, so **stop before the release and report.**
  - *Glass:* the Start menu; X on a game, a platform and an app; "How it plays" and "Artwork and details"; "View"; "Launch method"; the lists of `Dlg.Pick` ("Sort by", "Start screen", "Cover shape", "Favorites and
    Recent cover shape", "Icon pack", "Preferred source", "Controller", the letter of the confirm button in Settings, "Simulate screen"); the ground of the quick menu.
  - *Solid:* everything else, also "Restore a backup", "Download again", "Emulator", "Add a platform", "Bring something over", "Which letter is on that button?", and a list that opens from a window with buttons ("Cover shape" in
    "Set up …", "Launch method" from "The game did not start").
  - `FireStillKeep` once in `DialogHost`, for as long as any window is open. Test: a list, a solid window from it, back to the list.
- **The dimmed layer covers the bar too** behind a window and the menu on X. Taps on the bar stay as they are.
- **B counts only when it also went down in Hearth,** and a press is forgotten when Hearth goes to the back. B's way down has to be noted before the branches for the splash and the moving quick menu.
- The cards of the settings take `fireCardHeight`; the first step of the setup is checked on 4:3 and square.

- **Paul's answers (2 January):** the setup keeps today's pill and download card. "Stop" only where it works today, else only "Close". "Set up …" and "Match the sticks" say "B Cancel". On the tile "Continue" only a name that
  doesn't fit whole gets smaller letters, as "Home and layout"; if that isn't enough it ends in "…" as today. The report shows the square screen with "Super Metroid" before and after. Hearth's text size stays as it is for
  0.3.0, and the tests with large letters don't count for Hearth.
- **A and Start** are forgotten too when Hearth goes to the back, where they act when they are let go.

## Open faults
- While a window is open the back button leaves the header behind it, and what is beside it moves over (already in rc31). Suggested to Paul: it keeps its place, without doing anything.
- The test pictures `real_touch_phone_side`, `flare_showcase_light`, `real_set_update`, `real_art_square_cover` and `real_pictures_in_use_scrolled` can wobble by a few pixels; once the cover was missing in `real_work_43_home`. Only watch it, never loosen the check.

## What only Paul can try (not reported back yet)
- **rc31:** the blurred glass of the Start menu and the menu on X, on Light first, and how quickly it is there (in rc32 it is behind a switch); the chime after "Check for updates", after a download and
  when a message comes while a game runs (silent); "All files access" from its row to Android and back; a download on a phone held upright; the last line of a game's page on a 3:2 handheld;
  the window "Artwork for …" on his handheld.
- **rc30:** an update after "Install apps" was turned off in Android: allow it, come back, and it goes on by itself; both tours by finger and with the
  controller; the quick menu from below on 4:3; the list of notifications after allowing it in the setup; TalkBack; the sound of a bar dragged with a finger;
  the confirm window with a real controller (A, B, Start); a game that does not start, from Hearth and from Roost; a game's page with one of his own high logos.
- **rc29:** the new menus on a real handheld, above all with root and with the quick menu; "Notification access" and the tab coming and going; holding a tile on Home;
  Start in a tour with a real controller; B in windows over a list that was moved on; the confirm button in the setup.
- **rc28:** a tap on the hint "A" on a real handheld, right after moving with the D-pad: on a page, in a window and in the quick menu; "Look for new games" for
  one platform after deleting a game's file.
- **rc27:** the setup on a real phone held upright and on a handheld (System, "Run the setup again"); hints tapped at the upper edge of the bar; the update from
  rc26 to rc27 makes the first backup by itself.
- **rc26:** "Play" with the SD card out, from Hearth and from Roost.
- **rc25:** a start from Roost shows no status bar, and Roost's card goes over into Cauldron's and Skewer's without a gap; the setup on a real phone.
- **rc24:** a start from Roost with another emulator and right after waking the device; an SD card with only the games, out and in again.
- **rc23:** the Hearth folder on the SD card after a reboot and after the lock screen: no "not found" when the card only needs a moment.
- **rc21:** L2 and R2 in the launch command; "Paste" from the browser; a real game with `.nutshell` and `.nsp` or `.xci`; the card out, a favorite
  changed, the card in again; a restore in a real setup.
- **Older:** a backup restored after a real new installation or on a second device; the first start with a big library; whether Android's gallery
  leaves the picture folder out; the setup in the real QAM edition; Flare on the stick lights.

## Decisions that stand neither in the guide nor in the code
- **Backups, restoring and updates** stay as they are in rc30: the guide chat has checked them, nothing is changed there any more.
- **Checking the screens (1 January):** all of them to the end first. If something is cut off, overlaps or newly scrolls, stop once and show Paul everything together, with a proposal for each.
- **Setup, Extras, on very low screens** (640 x 320) scrolls with its five cards: Paul leaves it so.
- **The window that waits for the confirm button** has no focus, because A and B are both the answer: Start or a tap on "Cancel" leaves it.
- **"The game did not start"** never shows Android's words: each reason has its own sentence (`NoStart`), the raw error is only in the launch log.
- **A game's page held sideways:** the last line and the buttons are always whole. First the description goes from three lines to two, then the logo down to two thirds, then
  the description to one line and to none.
- **rc30:** B never stops a search for artwork; "Stop" is in the header and in the quick menu, Activity. A backup before an update is made without a Hearth folder
  too (`Documents/Hearth`), and with "Weekly backup" off; only when none can be made Hearth asks "Update anyway" or "Not now". The card "Notification access"
  in the setup opens the window with the two steps, because Android needs both. The cards in Extras have one short line, so that five fit on 16:9.
- **This page** may always be pushed to `firelight-kit` without asking, with `[skip ci]`. Only this page: everything else waits for Paul's word.
- **The final 0.3.0** goes from `release-0.3.0` into `main`: version name `0.3.0`, one changelog section that sums up the test versions, README checked,
  and `CLAUDE.md` and this file come along. Until then a new chat is told the branch. When: only Paul's word.
- **Order of the full versions of 0.3.0:** Ember, Wildfire and Woodpile first, then Cauldron and Skewer, then Hearth, Roost last. Each one only when Paul
  says so.
- **Google's check of developers from 2027 on** concerns all seven apps. Paul decides about it before the full versions; nothing to do here.
- **Icon:** stays as it is. The smaller keys (33) on the page for typing a text stay. No "more" button: holding opens the options.
- **"Include pre-releases"** is on at first with a test version. Whether Paul has set it is kept outside the library file and the backups.
- **A game with its `.nutshell`** is one entry: the picked emulator starts it, else the app that made it, else the platform. Only equal title IDs count, never
  the name. If that app isn't installed and there is no original file, Hearth doesn't switch to another one.
- **Backups:** the second copy in `Documents/Hearth` stays for now, for older versions of Cauldron. While the card with the Hearth folder is out, nothing is
  written there. A new setting must be in the backup or in `Backup.DEVICE`; a test checks it.
- **Peanuts Native** stays the default for Switch for now. Hearth may install Skewer.
- **Roost:** only the real Roost gets an answer, hidden games are never told. `card` names Cauldron from 0.3.0-rc23 and Skewer from 0.3.0-rc11. A start from
  Hearth itself hands nothing new over. Both apps' versions stand in `Roost.kt`.
- **The setup's last step** has "Back", "Use as home app" and "Start Hearth" on every screen. The setup has no hints, and a window in it has none either.
- **A tap on the hint "A"** presses the item that had the focus last, on the layer the hint belongs to (page, quick menu, window). Without one, or when it is
  gone, nothing happens. "A Close" in a window closes it.
- **Seen in the report of rc29, not decided against:** "Games you hide show up here." for a list of hidden games; "Accounts and keys" opens a window; "Learn the confirm button" in Settings
  keeps its name; Home has no room for "B Library" on 4:3 and for "Y Search" on a phone and a square screen (the guide's order).
- **One name for scanning:** "Look for new games".
- An update never starts a search for artwork through the library. "Get again" keeps Paul's own pictures for a platform and replaces them for one game.

- **"Button layout" has no "›":** A switches it directly and opens no list. Only a row that opens a choice has the sign.
- **Rows that Hearth sets** are only in the other apps: A does nothing there, without sound or hint; only a tap with the finger shows the words. Hearth itself has no such row.
- **The window "Artwork for …"** is the only one that may cover the bar: a whole row of pictures is always in view, and the pictures get smaller before any letters do.

## Decided against
- A "hold" animation of Hearth's own when Skewer starts, against the dark moment: Android 14 to 16 ignore it when another app opens and slide instead. Allowing it
  needs a right that only system apps get (`overrideTaskTransition`). Paul agreed: nothing more to do.
- Guessing by a game's name that two files are the same game: it could hide the wrong one.
- Stopping the second backup copy in Hearth alone: older versions of Cauldron read the shared favorites there.
- A button "View" in the bottom bar: the view is in the Start menu and in Settings, Library, as in Cauldron and Skewer.
- A version 0.2.3. The separate app "Hearth Firelight alpha" ends after 0.3.0; the picture check stays.

## Later
- The second copy in `Documents/Hearth` ends, in Hearth and Cauldron together.
- Showing which games are still running: not before 0.3.0, needs a picture first. Exact only if Cauldron tells it.
- **0.3.5 "Bellows", second screen:** the running game's picture or details, else a calm background with the clock; no touch; off at first; in "Home and
  layout". Not in a full version before someone tried it on a real device; Paul has none with two screens.
- **0.4, achievements** on the game page and the upright Showcase: sign in only in Cauldron, its games first. The drawings are wrong in three things: no "14 h played", no
  line on the second screen, "Play" instead of "Continue" and "Start fresh".

## Learned about building and testing
- `gh` works with REST only (`gh api repos/…`). Maven often answers 429: a small local cache that asks again and again helps; else let GitHub build.
- A push to `release-0.3.0` that is refused as "not a fast-forward" from a fresh clone: its history is cut. `git fetch --unshallow`, then push; never force.
- No run after a push: the pull request has a conflict with `main`. Merge `main` into `firelight-kit`.
- Tests: call `Store.forget()` before a second `AppViewModel`, it is like a restart. Outside Compose send `Snapshot.sendApplyNotifications()`. A variable
  `app` hides the package `app.hearth`. Never ask the real internet: `Net.testAnswer`. The kit measures hints it doesn't place: look at `isPlaced`.
- On a machine without `GITHUB_REPOSITORY` four pictures of the System page show OWNER/REPO at the lower edge and count as changed. At GitHub they don't.
- The QAM edition is only imitated in the pictures (`LocalFakeQam`): draw both editions.
- The word "backup" in the changelog's first lines confuses the update window's warning; a test catches it.
- Between two apps Android 15 ignores "no animation"; `LaunchEngine.startQuietly` uses "scale up" and a new `identifier` for each start.
- A window that lets the page's focus go before it has it: Android gives it to the first item, and a list that was moved on goes back. `DialogHost` and `windowPark` avoid it.
- In a test, close the quick menu and open it again in two steps: in one step it never slides open.
- GitHub sorts releases by day and then by name, so versions are always compared.
