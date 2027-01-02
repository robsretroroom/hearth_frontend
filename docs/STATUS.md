# Status

Up to date on 2 January 2027. How we work is in `CLAUDE.md`; rules of the design are in `firelight_kit/FIRELIGHT.md` and not repeated here.

**Newest test version: 0.3.0-rc32** (a pre-release, commit `f20b93e`, 955 tests), versionCode 59, kit beta (`d27003c`, 45 in the code). Newest full version: 0.2.2. A round has the same number in all seven apps.

## List for the next version
Build nothing of it before Paul says "start".
- **The back button keeps its place (Paul, 2 January)** in the header while a window is open, dimmed like the rest, and a tap on it does nothing then. So nothing in the header moves when a window opens or closes, in every shape, with and
  without L1 and R1, and with work going on. Then take out the code that is only there because the button leaves: the room lent for it (`BACK_ROOM`, `lent` in `Beacon.kt` and `UiKit.kt`), and the tabs' way back after a window (`away`,
  `stood` in `PlatformTabs`).

## Open faults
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
