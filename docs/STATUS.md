# Status

Up to date on 1 January 2027. How we work is in `CLAUDE.md`; rules of the design are in `firelight_kit/FIRELIGHT.md` and not repeated here.

**Newest test version: 0.3.0-rc30** (`e9496ff`, a pre-release), versionCode 57, kit 43 (`e81ab4d`). The guide chat has checked it. Newest full version: 0.2.2.
`docs/GUIDE-CHECK.md` stays until the guide chat's big check of all seven apps is done. Nothing is being built.

## List for the next version
**Agreed with Paul, waits for his "start": clearer words for the artwork of a game.** Hearth and Cauldron get exactly the same; the guide on `main` (`adb102e`) has them.
Only words change: what the rows do, their order, icons, the focus and his own pictures stay.
1. The menu of a game: "Artwork and name" -> "Artwork and details".
2. Its small window: the same title, below it the game's name, small and quiet, one line, "…" where it is too long. Rows: "Choose artwork" -> "Change artwork", below it
   "Cover, background and logo"; "Get again" -> "Download again", below it "Replaces artwork, details or both"; "Rename" -> "Change name", below it "The right name finds
   better artwork", and for a game with a name of its own "Your own name. Clear it to undo".
   "How it plays" has the game's name below its title too, in the same way, so both small windows look alike.
3. The window behind "Download again": that title, below it the game's or the platform's name. "Artwork": "Cover, background and logo". "Details": "Release date, genre,
   description and more". The warning about pictures he chose himself stays, word for word.
4. A platform's page: "Get again" -> "Download again". The rest of the row and "Get missing artwork" stay.
5. "Wide capsule" -> "Wide cover" wherever one can read it: the tab in the window for the artwork, the settings. The README doesn't have it. Names in the code stay.
6. All else that says "Get again", "Rename" or "Choose artwork" for this follows: messages, TalkBack, button help, the tour's card "A game"
   ("artwork, name and emulator"). Hearth's settings have no search, so nothing to do there.
7. Tests: no word cut and no line below a row broken, in 16:9, 4:3, square, on a phone upright and sideways, for the small menu too. New pictures of both windows in every shape.

   Where: `Dialogs.kt` (the menu's row, `GamePart`, the tab in the artwork window), `AppViewModel.kt` (`askAgain`), `ScreensMain.kt` (the platform's page), `ScreensSettings.kt`
   ("Get artwork for new games", twice), `Tour.kt` ("A game", twice), tests in `FirelightShotsTest.kt`: change their words, never loosen them.
   To watch: `MenuRows` and the `Dlg.Pick` of `askAgain` have only a title so far, the line with the name is new. The focus comes back by a row's name (`dlg.at`), so a name is the
   same everywhere. By calculation all lines fit; the tightest is "The right name finds better artwork" (206 of about 214 beside a "›"). Only the pictures prove it.

**Decided by Paul after the big check (1 January), waits for his next message and "start".** The numbers, pictures and exact words are in `firelight_kit`, branch `main`,
`mockups/README.md`: read it at GitHub, the submodule stays. Where a picture and the guide differ, the guide counts.
- **3** Settings: shorter second lines for Start screen, Return to the last game, Icon pack and Interface sounds. The whole text stays in "About this setting".
- **4** View Cards: by touch on 4:3 and square a smaller cover, so the details fit whole; "Play" on a phone gets the filled play sign.
- **5** "Order of platforms": the header of every page (back, time, battery), "Done" stays at the right. B, the arrow and "Done" all keep the order.
- **6** Phone upright: a download is only an ember and its percentage in the header. Wide screens keep the card.
- **7** A game's page on 3:2: the last line gets all the room beside the measured hints, else it stands above them. With a picture on 3:2.
- **15** Rows under "Access": ember or coal, "Allowed" or "Not allowed", "Allow in Android settings" below the name after a no; Hearth's own window says why first.
- **17** Words: a question's button says what happens, not "Confirm"; "Done" for "OK" when a platform is set up, without "B cancels."; "Games folder", "Folder", "Looking for new games".
- **21** The chime is for news: the last column of the table counts.
- **23** The tour's cards: "Back" with "Skip tour" right beside it, "Next" at the far right; where they don't fit, "Next" alone below at the right.
- **The sign after a value:** "›" on every row that opens a choice.

Paul's answers to the questions about them (1 January):
- **15, root:** the row keeps "Lists and closes running apps" below its name, also after a no; its value is "Allowed" or "Not allowed" with the ember or the coal, and "No root found" stays.
  Root is "allowed" everywhere, never "granted" or "grant": the setup's card, the messages, the question "Turn root access off?". Names in the code stay.
- **17, questions the table doesn't name:** "Turn off" (root), "Apply" (launch profiles), "Use SteamGridDB", and "Continue" for allowing Hearth to install emulators. That one gets "Not now" in
  place of "Cancel", and its text says "Continue opens the Android setting". After this no question says only "Confirm"; a test checks it.
- **21:** only the sounds change. Everything else about updates, backups and restoring stays as in rc30.
- **The sign after a value, shorter lines too:** "Button layout": "Which button confirms". "Letter on the button": "The letter printed on the button". The long texts stay in "About this
  setting". Kit 44 brings the same two lines for every app.

**Kit 44** is planned, not built: wait for Paul's message, leave the submodule as it is and build none of this here.
- **1** waits for kit 44: "Starting", a name in two lines is centred.
- **2** waits for kit 44: the kit darkens the accent on Light. Then Hearth's own darkening (22 %, `accentFor` in `UiKit.kt`) goes out, or it is done twice.
- **16** waits for kit 44: the menu on X is the kit's small card, 300 wide, beside the game. It and the Start menu become the same blurred glass, 82 % solid; fully solid on AMOLED and over
  a game. Hearth draws its X menu itself today (`Dialogs.kt`). Paul sees it in Light first.
- **19** waits for kit 44: one second line for each shared setting, from the kit.
- **22** waits for kit 44: a preview of the theme in "Look and sound".
- Also in it: `FireScrollTabs` keeps the open tab whole when its row gets narrower; `FireTile` gets a smaller size for a name (until then `HearthTileSmallName`).

## Open faults
- The test pictures `real_touch_phone_side`, `flare_showcase_light` and `real_set_update` can wobble by a few pixels. Only watch it, never loosen the check.

## What only Paul can try (not reported back yet)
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
