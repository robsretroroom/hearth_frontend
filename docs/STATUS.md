# Status

Up to date on 2 January 2027. How we work is in `CLAUDE.md`; rules of the design are in `firelight_kit/FIRELIGHT.md` and not repeated here.

**Newest test version: 0.3.0-rc32** (a pre-release, commit `f20b93e`, 955 tests), versionCode 59, kit beta (`d27003c`, 45 in the code). Newest full version: 0.2.2. A round has the same number in all seven apps.

## List for the next version: 0.3.0-rc33, kit gamma
Build nothing of it before Paul says "start". Kit gamma is commit `a0cf8f71c6be965228ed46d54a8151a32290cded`, 46 in the code. The round is `rounds/rc33.md` on the kit's `main`: "For every app", "The menu on X", "The sign for running
work", "See-through menus follows Match Hearth" and "Hearth"; pictures 29, 33, 36, 37 and 38 there. Here stands only what it means in Hearth's code.
- **The menu on X** (`Dlg.GameMenu`, `PlatformMenu`, `AppMenu` in `DialogHost`): out of `ownBar` and `windowHints`, so the page's bar stays; `FireMenuScrim` with "hint-X" and "key-X" (`MENU_MARKS` in `Tour.kt` lets only the Start menu's
  places through today). X closes it with the sound of going back: `PadEffect` hears nothing while a window is open, so it needs a listener of its own, and the same press must not open it again. The `room` ends at the Start menu's line, on a
  phone used by touch at `MENU_BUTTON_TOP`, also on pages without the row of buttons.
- **The sign:** in `CameraStrip` upright, in `HintBar` with `workRoom` on every page elsewhere, never in the bars of windows and the quick menu; `FireWorkPill` at the bottom left on a square screen used by touch. Out: `spot`, `TabsRoom`,
  `signRoom`, `LocalHeaderRoom` and `fireWorkRoom` in `UiKit.kt`, `workTap` and the strip's own ember in `Beacon.kt`, `longest` in `Work.kt`. The setup keeps its pill. `HeaderClock` stays: L1 and R1 need it.
- **The back button keeps its place** in the header while a window is open, dimmed like the rest, and a tap does nothing then. Out: `BACK_ROOM`, `lent`, and the tabs' way back after a window (`away`, `stood`).
- **The Start menu** stands still from the first picture on, tested with real `SettingRow`s in every shape. The same for the menu on X.
- **`seeThrough`,** 0 or 1, in `SharedLook`, `ThemeShare` and `ThemeProvider`; a saved look without it is read anew from Hearth's own data. Nothing about backups changes.
- **The pill, more exactly** (the round's additions of 2 January, 14:00): on every narrow screen without strip and bar, 4:3 too. A page that scrolls always has its room at the end (`pillRoom`); a page that can't scroll and has something in
  that corner has no sign: a game's page, Showcase, Home with its tiles in a row, "Running apps". The licences and the search have Hearth's own bar with the sign.
- **Paul's answers (2 January):** Start closes the Start menu, as X closes its menu. X, Y, L1, R1 and Start work on a page while games, artwork or details are looked for and during downloads, but not during an import and while files are looked
  at, moved or copied (`padsFree`, `holding`): an import works on a copy of everything and writes it back whole. "How it plays" and "Artwork and details" stand on the menu's line, on a phone upright they stay in the middle. On a phone by touch
  the menu on X keeps its line on pages without the row of buttons too.
- **Built on `firelight-kit`, not released:** the tested commit is `4f07a99`, all 978 tests passed in 12 minutes, the pictures are saved. Nothing about backups, restoring, importing, saves or moving files changed. **Waits for Paul:** on a
  square screen the hints move a little while the ember stands alone, because the kit's bar (`FireBottomBar`) keeps the room only for a sign with its percent. Suggested: release as it is, and the kit puts it right in its next version.
  On Home there "X Options" goes while work runs: the kit's own rule for a bar that is too full. The test `workSquare32` leaves out just these two. After "release": push `4f07a99` to `release-0.3.0`, only `docs/` has changed since.
- **Paul said "start" on 2 January.** Stop before the release if backups, restoring, importing, saves, or deleting and moving files changed.

## Open faults
- During an import a change made by finger can still get lost: `importFrom` works on a copy of everything and writes it back whole (`store.replace`). Paul knows; the import stays as it is in rc33.
- The test pictures `real_touch_phone_side`, `flare_showcase_light`, `real_set_update`, `real_art_square_cover` and `real_pictures_in_use_scrolled` can wobble by a few pixels; once the cover was missing in `real_work_43_home`. Only watch it, never loosen the check.

## What only Paul can try
Nothing open. Only what is new in a version comes here, in five short lines at most.

## Decisions that stand neither in the guide nor in the code
- **Beside the platform tabs (rc32):** where the tabs would get less room because of the sign for running work, only its ember stands there, without a number and without room of its own: in the gap before the time, on a phone upright
  left of the battery. Nothing in the header moves when work begins or ends. A tap on the ember, the time or the battery opens the window of the work. Hearth measures the room, so this also counts for 16:9 with the quick menu's button.
- **L1 and R1 beside the tabs (rc32)** stand there only where every platform has room between them. Decided once for the screen: the longest name, the widest time of the chosen format and a battery of 100%. The buttons always work. On a
  phone upright the signs always stay. A name too long even without them: its beginning can be read, only its end fades.
- **See-through menus (rc32):** menus and lists to choose from are glass, windows with buttons are solid, also "Restore a backup", "Download again", "Emulator", "Add a platform", "Bring something over", "Which letter is on that button?",
  and a list that opens from a window with buttons. The switch goes into the backup.
- **The sign for running work (rc32):** the setup keeps its pill and its download card. "Stop" only where it works, else only "Close".
- **"B Cancel"** in "Set up …" and "Match the sticks". On the tile "Continue" only a name that doesn't fit whole gets smaller letters, then "…".
- **Hearth's text size** stays as it is for 0.3.0, and the tests with large letters don't count for Hearth.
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
