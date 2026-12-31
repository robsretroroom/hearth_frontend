# Status

Up to date on 31 December 2026. How we work is in `CLAUDE.md`; rules of the design are in `firelight_kit/FIRELIGHT.md` and not repeated here.

**Newest test version: 0.3.0-rc28** (`d49a3ca`, a pre-release), versionCode 55, kit 41 (`d5612c8`). Newest full version: 0.2.2.

## 0.3.0-rc29: built and tested, not released
31 December 2026. **It waits for Paul's answer.** `release-0.3.0` is still at `d49a3ca` (rc28), `main` at `81dd3fb`. The task is `docs/rc29-message.md`, kit 42 (`cbb11ad`), versionCode 56.
Commit `551623f`, run 52986855925: 654 tests, 0 failed, 0 skipped. Every changed picture was looked at. The pictures are not saved in `docs/firelight-pictures` yet.

**What Paul is asked** (his rule: stop when something overlaps, is cut off or scrolls that didn't before):
1. The Start menu in a platform has six rows now and scrolls sideways, on 4:3 and square; five are in view, and nothing shows that "Add platform" follows. The same with the last row of a game's
   menu on 16:9. Suggested: where a menu scrolls, its lower edge goes through the middle of a row.
2. Tour of the quick menu, card 4 on 4:3: the card covers most of the tab it marks (the old card "This game" was at the same place). Suggested: the card at the lower edge there.
3. Search on a square screen: one row of results is in view, and its lower edge fades, also with the focus. The size comes from the kit.

**Then:** build what he picks, test, save the pictures, release steps from `CLAUDE.md`, empty this section, report in ten lines.

**Faults found and fixed since the handover**
- A window over a list or a row of tiles that was moved on: the focus went to the first item for a moment, the list went back, and the focus could not return (`DialogHost`; `windowPark` between two windows).
- Behind the Start menu the hint "X Options" on Home went away and the others jumped.

**Already so before, for the report:** each key of a hint had its own tap; "Back" and "Skip tour" were quiet buttons; the ember and coal in the question for the letter.

**Choices Paul has not seen:** a list of hidden games without one says "Games you hide show up here."; "Accounts and keys" opens a window; "Learn the confirm button" in Settings, Controls keeps its name, because
the message's "row below Hearth's rows" is about the other apps' setup. With "X Options" the bar on Home has no room for "B Library" on 4:3, nor for "Y Search" on a phone and a square screen: the
guide's order. Not part of the message: on 4:3 the tour card "Your platforms" covers part of the card Continue; the tour says that the Start menu has the app switcher, which is only so with root and without the quick menu.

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
- GitHub sorts releases by day and then by name, so versions are always compared.
