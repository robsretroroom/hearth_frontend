# Status

Up to date on 31 December 2026. How we work is in `CLAUDE.md`; rules of the design are in `firelight_kit/FIRELIGHT.md` and not repeated here.

**Newest test version: 0.3.0-rc28** (`d49a3ca`, a pre-release), versionCode 55, kit 41 (`d5612c8`). Newest full version: 0.2.2.

## Handover
31 December 2026: 0.3.0-rc29 is unfinished. Paul said "start" and then asked for a handover, because another Claude account finishes it. **Nothing of rc29 is released**,
`release-0.3.0` is still at `d49a3ca` (rc28) and `main` at `81dd3fb`. No release was running. The version is still rc28 in `app/build.gradle.kts`, and `CHANGELOG.md` has no rc29 section yet.

**The task:** `docs/rc29-message.md`, Paul's whole message with every decision, word for word. Read it first, then "Kit 42" in `firelight_kit/CHANGES.md` and the newest `FIRELIGHT.md` on the
kit's `main`. The submodule stands at kit 42 (`cbb11ad`). I compared the message with the guide and found no contradiction. The app code is all in `a5077b2`.

**Done, code written and its test passed**
- "Every action can be reached" (`reach…`, 18 tests, `FirelightShotsTest.kt`): passed on rc28's menus (`2986c0b`) and passes on the new ones. Since then two things in the test itself changed: it
  counts the tab "Running apps" as the way to them, and it opens "Notification access". That last form has not run on the old menus. Actions of the device (Android settings, Reboot, tiles …) are
  only asked for while the quick menu is on, because they were never anywhere else.
- Start menu (`Beacon.kt`), "Sort by" keeping the focus on its game, "Switch apps" only without the quick menu.
- Small windows of a game's menu open and draw, "Launch method" leaves them, the focus after a game left the list (`AfterMenu` in `ScreensMain.kt`), in all four views.
- Last rows of Quick settings; notification window; order of Library; "Platforms" and "Library"; words for empty lists and the search; search on a square screen.
- Tours: Start only ends them, on every card, forwards and back; hint or button "Skip tour", never both; "After the tour, Start opens the menu"; that card covers nothing in any shape.
- "Confirm button", its card and its window. Drawn lines in licences: the kit does it, the word test stays.
- An older fault, fixed in `Dialogs.kt` (`DialogHost`): a window that closed soon after opening could take the focus away from its row again.

**Half done: 100 new tests ran, 69 passed, 31 failed.** Nothing was changed after that run.
- *Fault in the app:* `setupSpaces…`, `setupMessageTwoRows`: a message in the setup stands about 6 above the large buttons, not 12. `SetupPage` in `ScreensMain.kt` (`above`) subtracts too much. The 12 and
  24 between the cards are right.
- *Fault in the app:* `homeHeld…`: holding Recent or Favorites on Home opens it when the finger lets go. Nothing should happen. `options()` in `PlatformsNormal`, `ScreensMain.kt`.
- *Fault in the test:* `gameMenu…`: `rows()` counts the window's title "How it plays" as a row. What comes after that line in the test has not been checked yet.
- *Cause not known:* `homeMenu`, `…Light`, `…Amoled`, `…Side`: after B in a platform's menu the focus is on Continue, not on the platform. `homeMenuList`: the walk found no platform.
- *To look at:* `homeMenu43`, `…Phone`, `…Square`: with "X Options" the bar has no room for "B Library" (4:3) or for Search and Library (phone, square).
- *Cause not known:* `keysWindow…` (not on the phone): the walk down stops at "Get details for new games". `quickTabs…`: after a tab went away, R1 finds only "Quick settings".
- *Probably the test:* `noFavoritesPrinted`: I guessed which letter is printed.

**Left**
1. The points above, then the whole suite. Its last whole run was before the new tests: 549 tests, 8 failed, all because of names, tabs and windows that changed. Those 8 are adapted, not run again.
2. Look at every picture; none of rc29 has been compared or saved in `docs/firelight-pictures`. The message lists the shapes and themes. Large letters change nothing: Hearth fixes its letter size (`AppRoot.kt`).
3. Kit icons: `FireIcons.jump` and `FireShortcutTile` are not used here any more. Check for others that nothing uses.
4. Version, changelog, release steps from `CLAUDE.md`, this page, the report in ten lines.

**Pictures expected to change:** quick menu, Start menu, a game's menu, Home (hint "X Options"), lists (hint "Platforms"), empty lists, search, Settings (Library, Artwork, System, Home and layout), both tours, setup, licences,
the update window and "What changed" (kit), the sample boards of the quick menu and of "Sort by". Gone: `hearth_qam_game`, `hearth_qam_shortcuts`, `real_qam_game`, `real_qam_shortcuts`, `real_qam_power`, `real_qam_power_light`.

**Already so before, for the report:** each key of a hint had its own tap; "Back" and "Skip tour" were quiet buttons; the ember and coal in the question for the letter.

**Choices of mine that Paul has not seen:** a list of hidden games without one says "Games you hide show up here."; "Accounts and keys" opens a window; "Learn the confirm button" in Settings, Controls keeps its name, because
the message's "row below Hearth's rows" is about the other apps' setup. Not part of the message, seen in a picture of rc28: on 4:3 the tour card "Your platforms" covers part of the card Continue.

**Not in the repo:** Gradle, the SDK and my small helper scripts were only in my workspace. `.kotlin/` is a build folder and isn't committed.

## List for the next version
Both points are part of rc29 now (Paul said "start"); see "Handover".
- **Start only ends the tour,** in both tours, on every card, also after going back to one. The page behind must not hear the same press, so the menu never opens
  with it. Cause: a page that began to listen after the tour hears the press when the tour is already over. Test it on every card of both tours, forwards and
  after going back, with a controller (`startSkipsTheTour` so far only checks that the first tour ends).
- **"Scan again" on a platform without games** becomes "Look for new games", in the list (`ScreensMain.kt`) and in Showcase (`ScreensShowcase.kt`). What it does
  stays the same. The sentences above the button say "then scan again": they follow the button's new name.

## Open faults
- The test pictures `real_touch_phone_side`, `flare_showcase_light` and `real_set_update` can wobble by a few pixels. Only watch it, never loosen the check.

## What only Paul can try (not reported back yet)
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
- **This page** may always be pushed to `firelight-kit` without asking, with `[skip ci]`. Only this page: everything else waits for Paul's word.
- **The final 0.3.0** goes from `release-0.3.0` into `main`: version name `0.3.0`, one changelog section that sums up the test versions, README checked,
  and `CLAUDE.md` and this file come along. Until then a new chat is told the branch. When: only Paul's word.
- **Order of the full versions of 0.3.0:** Ember, Wildfire and Woodpile first, then Cauldron and Skewer, then Hearth, Roost last. Each one only when Paul
  says so.
- **Google's check of developers from 2027 on** concerns all seven apps. The guide chat takes care of it; nothing to do here.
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
- **One name for scanning:** "Look for new games". "Scan again" on a platform without games follows with the next version.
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
- GitHub sorts releases by day and then by name, so versions are always compared.
