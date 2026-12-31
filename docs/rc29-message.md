# Paul's message for 0.3.0-rc29, word for word (31 December 2026)

Start: the next test version of Hearth, with kit 42.

BEFORE YOU BEGIN
- Set the submodule firelight_kit to commit cbb11addca156a04a7f6a6b69c6b6142d56122ce (kit 42). Read the part "Kit 42" in its CHANGES.md.
- Read the guide, FIRELIGHT.md, in its newest version on the main branch of firelight_kit. It is newer than the kit's commit. Look up every point below there. Where this message and the guide differ, stop and ask me.
- Go through the points one by one. If the app already does one of them, leave it and say so in the report. Do nothing that isn't in this message or on your own list from me.
- Nothing here needs a new saved setting. If you find that one is needed, stop and ask me.

1. FIRST, ON TODAY'S MENUS
Before you move a single row, build the test "every action can be reached". It lists every action of today's menus by name and passes only if each one can be reached sideways, held upright and on 4:3, with a controller and by touch, and also with the quick menu turned off in the settings and in the edition without it. It has to pass on today's menus. Then change the menus. Then the same test has to pass again: no action may be missing, only its place may be new. For a row in the settings it is enough that the row is there.

2. QUICK MENU: FOUR TABS
- Tabs in this order: Quick settings, Running apps (only with root), Activity, Notifications (only with access). "This game" and "Shortcuts" go. L1, R1 and the round buttons go only through the tabs that are there. The menu opens on Quick settings, as today.
- A tab that is only empty stays ("No notifications right now"). A tab that can't work isn't there.
- If a tab goes away while it is open (root or access taken away), the menu moves to Quick settings and the focus stays in the menu.
- Quick settings gets as its last rows: "Android settings", then with root "Reboot" and "Power off", with the same questions as today. "Power off" stays red and last. Theme and Keep awake stay.
- The other rows of the two tabs are in the Start menu, under X or in the settings, see below.
- Tour of the quick menu, card 4 "This game" becomes "Activity" and rings that tab: "Activity shows downloads, searches and your last starts. A game's own options are under X on the game." By touch: "Activity shows downloads, searches and your last starts. Hold a game for its own options."

3. START MENU
- Order: Settings, View, Sort by, Look for new games, Platform settings, Add platform, then Switch apps, Add game, Add apps where they apply. A row that does nothing there is left out.
- "Sort by" (icon FireIcons.sortBy) shows "A to Z", "Last played" or "Most played" and opens the list. It is there on Home too, and it isn't there in Recent and Favorites. In Settings, Library the row is called "Sort by" too, with the same three names. The saved choice stays.
- "Look for new games" (icon FireIcons.lookForGames): on Home, in Recent and in Favorites it scans everything (rescan), in a platform only that one (rescanSystem). It isn't there in the Android platform, which has "Add apps".
- On the page Apps and in a list of hidden games: no "Sort by" and no "Look for new games". The rest there stays as today.
- "Platform settings" only in a platform, as today.
- "Switch apps" (with root) is left out only while the quick menu can really be opened. It stays in the edition without the quick menu and while the quick menu is turned off.

4. X, OR HOLDING, ON A GAME
Rows in this order, each with an icon and with the condition it has today:
Play / Favorite (ember or coal, On or Off) / How it plays (value: the emulator) / Artwork and name / Description / Reset times played (value: the number) / Hide this game, or Show again; for an Android app Remove from Android.
- "How it plays" opens a small window: Emulator, Launch method, Pin a launch shortcut. If only one of them applies, that row stands in the menu itself in place of "How it plays".
- "Artwork and name" opens a small window: Choose artwork, Get again, Rename.
- B in a small window goes back to the menu, on the row it came from. After everything that is opened from a small window you are back in it, on the same row. The exceptions are what starts a game ("Launch method", as today) or another app.
- Favorite leaves the menu open. If the game is gone from the list when the menu closes, the focus goes to the game that took its place, else to the one before it, else to the tab.
- The menu ends above the hint bar and scrolls with the soft fade.

5. X, OR HOLDING, ON A PLATFORM ON HOME (NEW)
- A small menu: Open, Look for new games, Get missing artwork, Platform settings. For the Android platform "Add apps" stands in place of "Look for new games".
- On the card Continue it opens the options of that game. On Recent and Favorites nothing happens.
- The hint "X Options" shows only where X does something, in the order A, X, Y, B, Start. Holding a platform's tab in a list still opens its settings at once.

6. SETTINGS
- Library, order of the groups: View, Folders, Games, Hidden games, Platforms last. No row gets lost.
- Artwork: the rows for accounts and keys go behind one row "Accounts and keys", which says how many are set. The setup keeps its own page for them. The keys themselves are not touched.
- System, Access: a new row "Notification access", "Your notifications in the quick menu", On or Off. It opens a window with the two steps that the tab Notifications has today ("Allow restricted settings", "Turn on Hearth"). Only in the edition with the quick menu, and only while it is turned on. This row has to be there before the tab goes.
- Home and layout: "Start screen" offers "Platforms" and "Library", not "Systems".

7. WORDS
- The hint for B says "Platforms" in every view, not "Systems". "System" stays where it means Android or the settings page.
- "Look for new games" is the one name for scanning: also the button on a platform without games, in the list and in Showcase, and the sentence above it, which says "then press Look for new games". Never "Rescan" or "Scan again".
- Favorites without a game, in every view and in Showcase: "No favorites yet", "Press Y on a game to add it." with the printed letter; by touch "Hold a game, then tap Favorite." Recent: "Nothing played yet", "Games you play show up here." A platform without games keeps "No games found".
- Search without a result: "Nothing found", "No game has "zz" in its name." (zz is what was typed). With Android's keyboard, before anything is typed: "Type above. Results show up here."

8. TOUR (both tours)
- Start only ends the tour, on every card, also after going back a card. The page behind never gets that press.
- With a controller every card shows the hint "Start Skip tour", the first card too, in the bar or on the card. The one exception is a last card whose button only ends the tour: no hint there, but Start still ends it.
- By touch there is a button "Skip tour" only where that hint isn't shown. Never both.
- "Back" and "Skip tour" are quiet buttons (FireButtonStyle.Quiet).
- On your list already: Start sometimes also opened the menu behind the tour. Test it on every card of both tours, forwards and after going back.
- The card "Search and menu" says "After the tour, Start opens the menu ..." instead of "Start opens the menu ...". The card never covers what it points at, on 4:3, square and a phone. If it would, shorten the text and show me.

9. SETUP
- "Confirm button", as a card and as a row below Hearth's rows: before it is learned "Press here, then press the button you use to confirm", after it "A confirms. Press to change", with the printed letter, without an ember, and in the row without a value at the right.
- The window that waits for the button, here and in the settings: title "Press the button you use to confirm", sentence "Then choose the letter on it.", button "Cancel". In the question for the letter a lit ember stands on the current one and a coal on the other.
- A message in the setup stands 12 above the large buttons. Today it lies on their edge.
- Rows of cards stand 12 apart, two cards beside each other 24, in every shape.

10. KIT
- FireHint has onFirst now: L1 and R1 of a hint each do their own thing by touch, in the settings, the licences, the quick menu and with L2/R2 in the text page. Where your own hint already taps each key by itself, keep that.
- The search uses fireSearchBelow for where the results stand and for the way of the focus: on a square screen they are below the keys now.
- Your own code that takes drawn lines out of the licences goes, the kit does it. The test that no word is lost stays.
- FireIcons.jump, FireShortcutTile and your own icons for sorting and scanning go when nothing uses them any more.

TESTS AND PICTURES
- Every point gets a test, or a picture where only the look changes. No old check is loosened.
- Compare every changed screen in 16:9, 4:3, square and on a phone, upright and sideways, also with large letters. If something is cut off, overlaps, or starts to scroll that didn't before, stop and show me the picture.
- Test each changed screen with a controller and by touch. The focus is always visible, also after a window closes.
- Open a window by finger and tap the hint "A": it only ever presses something in that window, never what lies behind it.
- One picture of each changed menu in 16:9, 4:3 and on a phone held upright, one of each also in Light and AMOLED, and both editions.

THE RELEASE
- When every test ran and passed (read the log) and only the expected pictures changed, release it as a pre-release yourself.
- Stop before the release and report to me first if anything changes in backups, restoring, saves, or deleting and moving files, or if data could get lost.
- The report has ten lines at most: version, tests, which pictures changed and why, which points were done already, what only I can try. Update your docs/STATUS.md.

These instructions come on top of the changes I have already decided with you in this chat; those stay. If something here clashes with one of them, stop at that point and ask me before you change anything there.
