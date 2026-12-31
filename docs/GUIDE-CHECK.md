# Hearth compared with the guide

31 December 2026. Compared: Hearth 0.3.0-rc29 (`e171f38`, kit 42) with the newest `FIRELIGHT.md` on `main` of `firelight_kit` (`836da9d`).
This is a report only: nothing in the app was changed. Points: A 13, B 60, C 22, D 41.

- Pictures are in `docs/firelight-pictures/`, without ".png" here. Code paths start at `app/src/main/kotlin/app/hearth/home/` unless they begin with `app/` or `kit`.
- "My own decision" means Hearth's work chat, now or earlier, where a reason is written down. "Don't know" means: no reason found in this chat, in `CLAUDE.md`, in `docs/STATUS.md` or in Paul's message for rc29 (`docs/rc29-message.md`).
- "Every shape" is 16:9, 4:3, square and phone, upright and sideways. It says where the code does the same, not that each shape has a picture; what has none is in part D.
- Where a point can only be read from the code, "no picture" stands there.

## A. Different on purpose

### A1. Start menu, X menus and the menu of a platform, when they scroll
- **Where:** Every shape, touch and controller
- **The guide:** A list is cut off at its panel's edge with a soft fade. How high the panel gets then is not said. (Section "The same everywhere, 5; Shared parts, Start menus")
- **Hearth now:** The panel ends right below the words of a row, at 72 % of the row, and that row is half faded, so it is plain that more follows.
- **Why:** Paul decided it, 31 December 2026 (also in docs/STATUS.md). The 72 % is my own decision: at half a row it was too faint.
- **Picture:** real_start_menu, real_menu_game, real_menu_goes_on, real_menu_goes_on_43, real_menu_goes_on_phone
- **Code:** ui/Dialogs.kt: MenuList, menuHeight, MENU_CUT
- **Suggestion:** Change the guide: put it in for all apps.

### A2. Tour of the quick menu, card 4 "Activity"
- **Where:** 4:3 and square, touch and controller
- **The guide:** A card stands beside the item. (Section "Screens, Tours")
- **Hearth now:** The card stands at the top, above the open tab it marks. It covers part of the header, the round tabs and part of the tab's title.
- **Why:** Paul agreed that the card moves, 31 December 2026. He agreed to the lower edge; putting it at the top is my own decision: at the lower edge it would still cover what it marks.
- **Picture:** real_tour_activity_43, real_tour_activity_square, real_tour_activity_touch_43
- **Code:** ui/Tour.kt: QamTourOverlay
- **Suggestion:** Keep it.

### A3. Settings, Artwork: accounts and keys
- **Where:** Every shape, touch and controller
- **The guide:** The page ends with the group ACCOUNTS AND KEYS, with a row for each key. (Section "Shared parts, Artwork and details")
- **Hearth now:** The last group is "Sources" with one row "Accounts and keys", which says how many are set. It opens a window with all of them.
- **Why:** Paul decided it, 31 December 2026 (docs/rc29-message.md, point 6). The name of the group and the window are my own decision: one row under a heading with its own name said the same twice.
- **Picture:** real_keys, real_keys_43, real_keys_phone, real_keys_side, real_keys_square
- **Code:** ui/ScreensSettings.kt: ArtworkPage; ui/Dialogs.kt: KeysDialog
- **Suggestion:** Change the guide.

### A4. Settings, Library: order of the groups
- **Where:** Every shape, touch and controller
- **The guide:** "View" is the first row. The order of the other groups is not said. (Section "Shared parts, View; Further decisions, Same order everywhere")
- **Hearth now:** View, Folders, Games, Hidden games, Platforms.
- **Why:** Paul decided it, 31 December 2026 (docs/rc29-message.md, point 6).
- **Picture:** real_library_order, real_set_library
- **Code:** ui/ScreensSettings.kt: LibraryPage
- **Suggestion:** Keep it.

### A5. Window "Press the button you use to confirm"
- **Where:** Every shape, with a controller; not in the setup
- **The guide:** An open window shows its own hints: only "A Close" where Close is the only button. (Section "Screen layout, 3")
- **Hearth now:** The bar is empty while this window is open.
- **Why:** My own decision: the next press only tells which button confirms, so no hint would be true. The guide's own window has "Cancel" and no word about the hints.
- **Picture:** real_confirm_window
- **Code:** ui/Dialogs.kt: windowHints
- **Suggestion:** Change the guide: name this window as an exception.

### A6. Home: X on Recent and Favorites
- **Where:** Every shape, touch and controller
- **The guide:** X (or holding) is for the focused game, platform or file. (Section "Screens, Each button has one job")
- **Hearth now:** X and holding do nothing there, and the hint "X Options" is gone while one of them has the focus.
- **Why:** Paul decided it, 31 December 2026 (docs/rc29-message.md, point 5).
- **Picture:** real_home_held
- **Code:** ui/ScreensMain.kt: PlatformsNormal
- **Suggestion:** Keep it.

### A7. Home during a tour: the hint X
- **Where:** 16:9, with a controller
- **The guide:** A hint is there while its button does something. Under a tour the page's hints are not described. (Section "Screen layout, 3; Screens, Tours")
- **Hearth now:** While the tour is open the dimmed bar of Home has no "X Options". While the Start menu or the quick menu is open it keeps it.
- **Why:** My own decision: the hint came and went under the first tour when the focus moved to the card, and the bar jumped.
- **Picture:** real_tour_home, real_tour_menu
- **Code:** ui/ScreensMain.kt: PlatformsNormal
- **Suggestion:** Keep it.

### A8. Game page held sideways: the game's logo
- **Where:** 16:9 and 4:3, touch and controller
- **The guide:** A fixed box of 520 x 120, bottom left. It keeps its height with or without a logo. (Section "Screens, Game logos")
- **Hearth now:** The logo is sized by its area (about 30,000 square units, 36 to 150 high), at most as wide as the Play row. Without a logo the name has its own height.
- **Why:** My own decision, reason in the code: a wide wordmark and a tall emblem should look about equally big.
- **Picture:** real_game_page_bright
- **Code:** ui/ScreensShowcase.kt: GamePageScreen, Title
- **Suggestion:** Change the guide, or have the guide chat decide: Hearth and Cauldron should do the same.

### A9. Messages at the bottom that are too long for one line
- **Where:** Every shape, most often on a phone
- **The guide:** One line on a solid pill. (Section "Shared parts, Messages at the bottom")
- **Hearth now:** A long message gets a card with up to four lines instead of the pill.
- **Why:** My own decision, reason in the code: no word may get lost.
- **Picture:** No picture
- **Code:** ui/AppRoot.kt: Overlays
- **Suggestion:** Keep it for errors, and shorten the messages where possible (see B14).

### A10. Empty pages on a low screen
- **Where:** Phone sideways and other screens with less than 300 of room
- **The guide:** An icon or the app's logo, then the title, the sentence, the button. (Section "Shared parts, Empty screens")
- **Hearth now:** The logo is left out where there is less than 300 of height.
- **Why:** My own decision, reason in the code: the text and the buttons need the room.
- **Picture:** No picture
- **Code:** ui/Common.kt: EmptyState
- **Suggestion:** Keep it.

### A11. List of hidden games without a game
- **Where:** Every shape, touch and controller
- **The guide:** Title, one sentence and one button that fixes it. (Section "Shared parts, Empty screens")
- **Hearth now:** "Nothing hidden", "Games you hide show up here.", no button.
- **Why:** My own decision: there is nothing to fix. It was in the report of rc29; docs/STATUS.md says it was not decided against.
- **Picture:** No picture
- **Code:** ui/ScreensMain.kt: GamesScreen
- **Suggestion:** Keep it.

### A12. Page for typing a launch command: which hints go first
- **Where:** 4:3, with a controller
- **The guide:** Hints go in this order: Select, the L and R keys, B, Y, X. (Section "Screen layout, 3 (Not enough room)")
- **Hearth now:** Select, L1 and Y go; "L2 R2 Move" and "B Cancel" stay.
- **Why:** My own decision: moving the caret has no key on the screen, while Shift, Space and Clear do.
- **Picture:** real_text_43_command
- **Code:** ui/TextPage.kt: TextPage, order
- **Suggestion:** Keep it, and name it in the guide.

### A13. Window "Launch method" for one game
- **Where:** Every shape, touch and controller
- **The guide:** A picker sets something and closes. (Section "Shared parts, Pickers")
- **Hearth now:** Choosing a method for one game starts the game at once.
- **Why:** Paul decided it, 31 December 2026 (docs/rc29-message.md, point 4: "what starts a game, as today"). The guide has the same exception under "X on a game".
- **Picture:** No picture
- **Code:** ui/Dialogs.kt: LaunchMethodDialog
- **Suggestion:** Keep it.

## B. Still to correct

### B1. Windows with one button: long texts, Button help, About, "The game did not start", confirm window
- **Where:** Every shape, touch and controller
- **The guide:** Every button that isn't the main action is quiet, also one that stands alone and only closes: Close, Cancel. A window without a main action has no button in the accent. (Section "Shared parts, Dialogs")
- **Hearth now:** "Close" and "Cancel" there are made as a main action. They turn accent as soon as the focus is not on them, or by touch.
- **Why:** Don't know; the rule is newer than rc29
- **Picture:** real_button_help, real_about, real_confirm_window, real_file_gone, real_phone_about
- **Code:** ui/Dialogs.kt: LongText, AboutDialog
- **Suggestion:** Change it.

### B2. Test for the buttons of windows
- **Where:** All windows, tour cards and tips
- **The guide:** Each app has a test that no button there has the glass look. (Section "Shared parts, Dialogs")
- **Hearth now:** There is no such test.
- **Why:** Don't know; the rule is newer than rc29
- **Picture:** No picture
- **Code:** app/src/test/.../FirelightShotsTest.kt: windows
- **Suggestion:** Change it: add the test.

### B3. Windows with a long text (Diagnostics, scan report, Button help)
- **Where:** 16:9 and 4:3
- **The guide:** 640 wide for long texts. (Section "Shared parts, Dialogs")
- **Hearth now:** 520 wide.
- **Why:** Don't know
- **Picture:** real_button_help
- **Code:** ui/Dialogs.kt: DialogHost
- **Suggestion:** Change it.

### B4. Windows Emulator, Launch method, Add a platform
- **Where:** Every shape, touch and controller
- **The guide:** Where choosing closes the window, it has no buttons. (Section "Shared parts, Pickers")
- **Hearth now:** They have a button "Close" below the list.
- **Why:** Don't know
- **Picture:** real_add_platform, real_small_window, real_small_window_upright
- **Code:** ui/Dialogs.kt: EmulatorDialog, LaunchMethodDialog, AddSystemDialog
- **Suggestion:** Change it.

### B5. Windows Emulator and Launch method: the first focus
- **Where:** With a controller
- **The guide:** The focus starts on the current choice. (Section "Shared parts, Pickers")
- **Hearth now:** Emulator for a platform: it starts on "Close". Emulator or method for a game: on the first row. Method for a platform: on the first method, also when another one is set.
- **Why:** Don't know
- **Picture:** real_small_window
- **Code:** ui/Dialogs.kt: EmulatorDialog, LaunchMethodDialog
- **Suggestion:** Change it.

### B6. Window with the details of an emulator that isn't installed
- **Where:** With a controller
- **The guide:** The focus starts on the main action. (Section "Shared parts, Dialogs")
- **Hearth now:** It starts on "Close"; the main action is "Install" or "Google Play".
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/Dialogs.kt: EmuDetailDialog
- **Suggestion:** Change it, unless the text has to be read first.

### B7. Update window: the first focus
- **Where:** With a controller
- **The guide:** The focus starts on Cancel when the text has to be read first, such as something from the internet. (Section "Shared parts, Dialogs")
- **Hearth now:** It starts on "Update", although the points come from GitHub.
- **Why:** Don't know
- **Picture:** real_update_dialog, real_phone_update_dialog
- **Code:** ui/Dialogs.kt: UpdateDialog
- **Suggestion:** Ask the guide chat: all apps with an update have this window (see C15).

### B8. Windows where several can be chosen: Add apps, Replace artwork and details
- **Where:** Every shape, touch and controller
- **The guide:** Cancel and Done, Start does the same as Done, and the number selected stands beside them. (Section "Shared parts, Pickers")
- **Hearth now:** Buttons "Add 3" and "Replace" with the number in the word, "Back" in place of "Cancel" in the second one. Start does nothing.
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/Dialogs.kt: AddAppsDialog, ReplacePlatformsDialog
- **Suggestion:** Change it.

### B9. Windows with a raw error text: Install emulator, artwork sources
- **Where:** Every shape, touch and controller
- **The guide:** The raw error stands only behind a Details button. (Section "Shared parts, Errors")
- **Hearth now:** The text of the error stands in the window itself.
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/Dialogs.kt: InstallEmulatorDialog, CoverDialog
- **Suggestion:** Change it.

### B10. Error windows after an install and messages of failed backups, restores, imports, updates
- **Where:** Every shape, touch and controller
- **The guide:** The title says what happened, the sentence what to do; the raw error only behind Details. (Section "Shared parts, Errors")
- **Hearth now:** "Backup failed: ", "Restore failed: ", "Import failed: " and others are followed by the raw error.
- **Why:** Don't know
- **Picture:** No picture
- **Code:** AppViewModel.kt: fail; ui/AppRoot.kt: Overlays
- **Suggestion:** Change it. The words only, not what backups do.

### B11. Sign for the choice in pickers (only in the code)
- **Where:** Every shape
- **The guide:** Lit ember for the choice, coal for the others. (Section "Embers")
- **Hearth now:** The look is right. In the code the sign is still written as "Selected", "✓" or a box, in the place of the value.
- **Why:** Don't know; left over from the time before the kit
- **Picture:** real_pick, real_which_letter
- **Code:** ui/UiKit.kt: SettingRow; ui/Dialogs.kt: EmuRow
- **Suggestion:** Change it when these windows are touched. Nothing to see.

### B12. Messages: ember and coal
- **Where:** Every shape, touch and controller
- **The guide:** A lit ember for done, a coal for failed. (Section "Shared parts, Messages at the bottom")
- **Hearth now:** No message has a sign; the sound is the only difference.
- **Why:** Don't know
- **Picture:** real_phone_setup_message
- **Code:** ui/AppRoot.kt: Overlays; AppViewModel.kt: say, fail
- **Suggestion:** Change it.

### B13. Messages on a phone without a controller
- **Where:** Upright and other narrow screens, by touch
- **The guide:** 12 above the bar. (Section "Shared parts, Messages at the bottom; The same everywhere, 1")
- **Hearth now:** They stand 68 above the edge, as over the hint bar. The row of touch buttons takes 82 with its room, so by the numbers a message lies about 4 over the buttons themselves.
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/AppRoot.kt: Overlays
- **Suggestion:** Change it: 12 above whatever bar is there.

### B14. Messages that are longer than one line
- **Where:** Every shape, touch and controller
- **The guide:** One line. (Section "Shared parts, Messages at the bottom")
- **Hearth now:** Several texts are longer, for example "Created 12 folders. Copy your games in, then press Look for new games."
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/Dialogs.kt: CreateFolderDialog; AppViewModel.kt: say
- **Suggestion:** Change it: shorter words.

### B15. Platform without games
- **Where:** Every shape and view, touch and controller
- **The guide:** One button that fixes it, optionally a second one. (Section "Shared parts, Empty screens")
- **Hearth now:** Three in the list, grid and cards: Platform settings, Look for new games, Scan report. Showcase has only Look for new games.
- **Why:** Don't know
- **Picture:** real_none_platform, real_games_none
- **Code:** ui/ScreensMain.kt: GamesScreen; ui/ScreensShowcase.kt: ShowcaseScreen
- **Suggestion:** Change it: "Look for new games" first, "Platform settings" second, the same in every view.

### B16. Home without platforms
- **Where:** Every shape, touch and controller
- **The guide:** One button, optionally a second one. (Section "Shared parts, Empty screens")
- **Hearth now:** Three: Look for new games, Add platform, Choose another folder.
- **Why:** Don't know
- **Picture:** real_empty
- **Code:** ui/ScreensMain.kt: PlatformsNormal
- **Suggestion:** Ask Paul which two stay.

### B17. Buttons on empty and error pages
- **Where:** Every shape, touch and controller
- **The guide:** The button takes the focus with Grow. (Section "Shared parts, Empty screens")
- **Hearth now:** They are normal buttons with the ring inside (Dense).
- **Why:** Don't know
- **Picture:** real_empty, real_none_platform, real_showcase_no_art
- **Code:** ui/Common.kt: EmptyState; ui/UiKit.kt: HButton
- **Suggestion:** Change it.

### B18. Running apps: "Root did not answer"
- **Where:** Every shape, with a controller
- **The guide:** Buttons Try again and Back. The first one has the focus. (Section "Shared parts, Errors")
- **Hearth now:** Only "Try again", and the focus is on the back arrow.
- **Why:** Don't know
- **Picture:** real_switcher_no_root
- **Code:** ui/Switcher.kt: SwitcherScreen
- **Suggestion:** Change it.

### B19. Settings of a platform that was removed
- **Where:** Every shape, touch and controller
- **The guide:** Title, sentence, buttons. (Section "Shared parts, Errors")
- **Hearth now:** "Platform removed", "Go back.", without a button and without a header.
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/ScreensMain.kt: SystemEditScreen
- **Suggestion:** Change it.

### B20. "Last played" on covers
- **Where:** Grid and cards in every shape, and the big cover beside the list
- **The guide:** The chip stands at the bottom left on every cover. (Section "The same everywhere, 8")
- **Hearth now:** Only Showcase has it.
- **Why:** Don't know
- **Picture:** real_games_grid, real_games_cards, real_games
- **Code:** ui/ScreensMain.kt: GamesScreen, GameCards
- **Suggestion:** Change it. In the grid the name of the focused game lies at the same place: ask the guide chat (see C6).

### B21. The star on covers
- **Where:** Cards in every shape, and the big cover beside the list
- **The guide:** On every cover, top right, 18 big, 8 from the edges. (Section "The same everywhere, 8")
- **Hearth now:** Not on the cover in the card view and not on the big cover beside the list.
- **Why:** Don't know
- **Picture:** real_games_cards, real_phone_cards, real_menu_game
- **Code:** ui/ScreensMain.kt: GamesScreen, GameCards
- **Suggestion:** Change it.

### B22. The star in a row of the list
- **Where:** Every shape
- **The guide:** One look; 18 on covers. (Section "The same everywhere, 2 and 8")
- **Hearth now:** 15 big, before the name.
- **Why:** Don't know
- **Picture:** real_menu_game
- **Code:** ui/ScreensMain.kt: GamesScreen
- **Suggestion:** Ask the guide chat for the size in a row, then change it.

### B23. Showcase: space between the covers
- **Where:** Sideways and 4:3
- **The guide:** Items that grow need 24 between each other. (Section "Focus")
- **Hearth now:** 20 between the covers. Held upright 14 between the pages.
- **Why:** Don't know
- **Picture:** real_showcase, real_showcase_upright
- **Code:** ui/ScreensShowcase.kt: ShowcaseLandscape, ShowcasePortrait
- **Suggestion:** Change it sideways. Upright the covers don't grow side by side: keep it.

### B24. Corners of the cover on the game page
- **Where:** 16:9 without artwork, and the compact page (4:3 and square)
- **The guide:** 18 for the big cover beside something, 22 for the one big cover held upright. (Section "The same everywhere, 7")
- **Hearth now:** 20 held sideways, 10 on the compact page.
- **Why:** Don't know
- **Picture:** real_game_page_no_art
- **Code:** ui/ScreensShowcase.kt: GamePageScreen; ui/Common.kt: CoverArt
- **Suggestion:** Change it: 18.

### B25. Game page: facts of a game with a long name
- **Where:** 4:3, touch and controller
- **The guide:** The line when it was last played is beside the hints and ends before them. (Section "Screens, Game page")
- **Hearth now:** The facts stand below each other, one per line, so the text gets too long. The line "Played 14 d ago" fades out at the bar and can only be read after scrolling.
- **Why:** Don't know
- **Picture:** real_game_page_full_43
- **Code:** ui/ScreensShowcase.kt: GamePageScreen, Details
- **Suggestion:** Change it: facts side by side or two by two.

### B26. Size of a name on Home as a list and in "Order of platforms"
- **Where:** Every shape
- **The guide:** In a list 21 in the serif with the focus, 17 in the plain font without. (Section "Colours, type and logos (One size for each kind of text)")
- **Hearth now:** 20 in the serif in every row.
- **Why:** Don't know
- **Picture:** real_home_list, real_reorder
- **Code:** ui/ScreensMain.kt: PlatformsNormal, ReorderScreen
- **Suggestion:** Change it, or name rows with two lines in the guide.

### B27. Text sizes the app writes itself
- **Where:** Music card, missing wide picture, glyph buttons, names on Continue and on the upright game page
- **The guide:** An app takes every size from FireType and writes no number of its own. (Section "Colours, type and logos")
- **Hearth now:** 10 (time in the music card), 20 (name on a missing wide picture, glyph), 30 (Continue), 46 (box of the logo held upright).
- **Why:** Don't know
- **Picture:** real_qam_notifications, real_home
- **Code:** ui/Qam.kt: MediaCard; ui/ScreensShowcase.kt: WidePicture, GamePageScreen; ui/UiKit.kt: HButton; ui/ScreensMain.kt: ContinueCard
- **Suggestion:** Change it. The smallest size in the guide is 12.

### B28. Showcase held sideways: the title
- **Where:** 16:9
- **The guide:** Sizes and styles come from the kit; no extra space between letters for plain text. (Section "Colours, type and logos")
- **Hearth now:** The title is drawn with letters 3 % closer together.
- **Why:** Don't know
- **Picture:** real_showcase, real_showcase_long_name
- **Code:** ui/ScreensShowcase.kt: ShowcaseLandscape
- **Suggestion:** Change it: the kit's style alone.

### B29. Tour cards: width
- **Where:** 16:9, 4:3, square
- **The guide:** The card is 400 wide. (Section "Screens, Tours")
- **Hearth now:** 360 in the first tour, 340 in the tour of the quick menu.
- **Why:** Don't know
- **Picture:** real_tour_home, real_tour_qam_steps, real_tour_qam_skip
- **Code:** ui/Tour.kt: TourOverlay, QamTourOverlay
- **Suggestion:** Change it, then look at every card again on 4:3 and square.

### B30. First tour, card "Your platforms"
- **Where:** 4:3, with a controller and by touch
- **The guide:** A card beside the item; the hole takes the whole item. (Section "Screens, Tours")
- **Hearth now:** The card covers the lower part of Continue, which it marks, and half of the bar.
- **Why:** A known fault, on the list in docs/STATUS.md. Paul's message of 31 December 2026 also says that a card never covers what it points at.
- **Picture:** real_tour_home_43
- **Code:** ui/Tour.kt: TourOverlay
- **Suggestion:** Change it, with a picture first.

### B31. First tour, card "Your platforms": what it marks
- **Where:** 16:9, 4:3, list and phone
- **The guide:** The hole takes the element the step names. (Section "Screens, Tours")
- **Hearth now:** The words are about platforms, the ring is round the card Continue, because that is the first entry.
- **Why:** Don't know
- **Picture:** real_tour_home, real_tour_home_list, real_phone_tour
- **Code:** ui/ScreensMain.kt: PlatformsNormal; ui/Tour.kt: TourOverlay
- **Suggestion:** Change it: mark the first platform. That could also solve B30.

### B32. Tour of the quick menu, card 3 "Quick settings"
- **Where:** 4:3 and square
- **The guide:** A card beside the item. (Section "Screens, Tours")
- **Hearth now:** The card covers part of what it marks.
- **Why:** A known fault, on the list in docs/STATUS.md; against the same sentence of Paul's message as B30.
- **Picture:** No picture
- **Code:** ui/Tour.kt: QamTourOverlay
- **Suggestion:** Change it as card 4, with a picture first.

### B33. First tour, card "Search and menu": the words
- **Where:** With a controller
- **The guide:** The words say what is there. (Section "Screens, Tours; Shared parts, Start menus")
- **Hearth now:** It says that the Start menu has the app switcher. That is only so with root and without the quick menu.
- **Why:** A known fault, on the list in docs/STATUS.md
- **Picture:** real_tour_menu, real_tour_skip_43
- **Code:** ui/Tour.kt: TourOverlay
- **Suggestion:** Change it: leave the app switcher out.

### B34. First tour, first card: the button
- **Where:** Every shape, touch and controller
- **The guide:** A is always called "Next", also on the first card. (Section "Screens, Tours")
- **Hearth now:** The button says "Start the tour".
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/Tour.kt: TourOverlay
- **Suggestion:** Change it: "Next".

### B35. Quick menu: the tile Theme
- **Where:** Every shape, with a controller
- **The guide:** A choice of three or more is locked first: A unlocks it, left and right choose, only the second A counts. (Section "Screens, Left and right never change a locked row")
- **Hearth now:** A switches to the next of the four themes at once.
- **Why:** Don't know. Paul's message of 31 December 2026 says only "Theme and Keep awake stay".
- **Picture:** real_qam_end
- **Code:** ui/Qam.kt: quickTab, Tile
- **Suggestion:** Ask Paul, it changes what a button does.

### B36. Quick menu: the upper edge of the list
- **Where:** Every shape
- **The guide:** A list is cut off with a soft fade, never hard. (Section "The same everywhere, 5")
- **Hearth now:** At the lower end it fades, at the top it is cut hard, right under the title, and tiles stand cut in half there.
- **Why:** Don't know
- **Picture:** real_qam_end, real_qam_end_43, real_qam_end_square
- **Code:** ui/Qam.kt: QamContent
- **Suggestion:** Change it.

### B37. Quick menu: air around the row with the focus
- **Where:** Every shape
- **The guide:** 26 above and below while more of the list lies there. (Section "The same everywhere, 5")
- **Hearth now:** 14.
- **Why:** Don't know. The code only says why there is some air.
- **Picture:** real_qam_end
- **Code:** ui/Qam.kt: QamContent
- **Suggestion:** Change it together with B36.

### B38. Quick menu as a sheet
- **Where:** 4:3, square and phone upright, with a controller
- **The guide:** Sheets stop above the hint bar, and the hints show L1, R1, Select and Back. (Section "The same everywhere, 1; Screens, What a quick menu says and does")
- **Hearth now:** The sheet covers the bar and there are no hints, although a controller is in use.
- **Why:** Don't know
- **Picture:** real_qam_tabs_43, real_qam_end_43, real_qam_end_square
- **Code:** ui/Qam.kt: QamPanel
- **Suggestion:** Change it, with a picture first (see C8).

### B39. TalkBack
- **Where:** Every shape, touch and controller
- **The guide:** Every button with only an icon, every tile and hint has a spoken label. (Section "Further decisions, TalkBack")
- **Hearth now:** Back, search, quick menu, star, "...", the X in the quick menu and the music buttons have none in the code. A hint in the bar has no label of its own such as "A, Open".
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/UiKit.kt: HButton, HintItem; ui/Qam.kt: DismissRow
- **Suggestion:** Change it.

### B40. Rows that are only read
- **Where:** Settings of a platform (Status), Backup, launch command; every shape, with a controller
- **The guide:** Every row is a focus stop, also one that is only read. (Section "Lessons from Hearth, Every row of a list is a focus stop")
- **Hearth now:** The status lines, the notes and "No backups found" can't take the focus.
- **Why:** Don't know
- **Picture:** real_platform, real_set_backup, real_command
- **Code:** ui/ScreensMain.kt: SystemEditScreen, CheckLine, LaunchEditScreen; ui/ScreensSettings.kt: BackupPage
- **Suggestion:** Change it.

### B41. First and last row of a list
- **Where:** Settings of a platform, launch command, settings pages; with a controller
- **The guide:** The first stop scrolls to the very top, the last to the very bottom (FireScrollEnds). (Section "Lessons from Hearth, Every row of a list is a focus stop")
- **Hearth now:** The kit's FireScrollEnds is not used. I did not find out by the pictures whether every heading and note comes into view.
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/UiKit.kt: Airy; ui/ScreensSettings.kt: Page
- **Suggestion:** Check it, then change it.

### B42. Settings, Controls: the app's own rows
- **Where:** Every shape
- **The guide:** First "Buttons" with four rows. The app's own groups follow. (Section "Further decisions, Same order everywhere")
- **Hearth now:** Quick Access Menu, Show the menu tour and Button help stand in the group "Buttons".
- **Why:** Don't know
- **Picture:** real_set_controls
- **Code:** ui/ScreensSettings.kt: ControlsPage
- **Suggestion:** Change it: a group of their own.

### B43. Button help: the words
- **Where:** Every shape
- **The guide:** Hearth's own words since rc29 are Home, Library, platform. (Section "Shared parts (one name for a thing)")
- **Hearth now:** It says "platform chooser", "game launcher" and "platform list". The rows "Show Favorites" and "Show Recent" also say "platform chooser".
- **Why:** Don't know
- **Picture:** real_button_help, real_set_views
- **Code:** ui/ScreensSettings.kt: ControlsPage, ViewsPage
- **Suggestion:** Change it.

### B44. Page Apps: the hint X
- **Where:** 16:9, 4:3
- **The guide:** A hint is only there while its button does something. (Section "Screen layout, 3")
- **Hearth now:** "X Options" also stands there while the back arrow or the search has the focus.
- **Why:** Don't know
- **Picture:** real_apps, real_apps_list
- **Code:** ui/ScreensMain.kt: AppsScreen
- **Suggestion:** Change it.

### B45. Page Apps: Y opens the search
- **Where:** With a controller
- **The guide:** A hint for each button that does something, as long as there is room. (Section "Screen layout, 3")
- **Hearth now:** Y works, but there is no hint "Y Search".
- **Why:** Don't know
- **Picture:** real_apps
- **Code:** ui/ScreensMain.kt: AppsScreen
- **Suggestion:** Change it.

### B46. A download over a page
- **Where:** Every shape
- **The guide:** Nothing covers the content; a status stands in the header. (Section "Lessons from Hearth, Nothing covers the content or the hints")
- **Hearth now:** The panel is higher than the header. It covers the upper edge of the tiles, on a phone also the logo, the name and the search.
- **Why:** Don't know
- **Picture:** real_download_unknown, real_download_update, real_phone_download
- **Code:** ui/AppRoot.kt: Overlays
- **Suggestion:** Change it: as high as the header, or one line.

### B47. Rows with a long value on a narrow row
- **Where:** Start menu "Sort by", phone, narrow windows
- **The guide:** The accent means the main action or "on". Quiet lines are quiet. (Section "Focus, Only the item with the focus is cream; Screens, A short choice inside a row")
- **Hearth now:** A long value gets a line of its own under the name, in the accent colour, without the focus. The same row in the same menu shows "A to Z" at the right in the quiet colour.
- **Why:** Don't know
- **Picture:** real_start_menu, real_start_menu_no_root, real_start_menu_end
- **Code:** ui/UiKit.kt: SettingRow
- **Suggestion:** Change it: the quiet colour.

### B48. Setup, step Games: a backup that is found
- **Where:** Every shape, touch and controller
- **The guide:** A backup is offered before anything it would replace is chosen. (Section "Screens, What a setup asks")
- **Hearth now:** The card "Restore a backup" is the last one, after "Games folder" and the Hearth folder.
- **Why:** Don't know
- **Picture:** real_setup_found
- **Code:** ui/ScreensMain.kt: FirstRunScreen
- **Suggestion:** Ask Paul, with a picture. It changes only the order of the cards, not what restoring does.

### B49. Setup, step Extras: notifications
- **Where:** The edition with the quick menu
- **The guide:** Import, root and notifications stand together in this step. (Section "Screens, What a setup asks, 4")
- **Hearth now:** There is no card for notification access.
- **Why:** Don't know
- **Picture:** real_qam_setup_4_extras
- **Code:** ui/ScreensMain.kt: FirstRunScreen
- **Suggestion:** Ask Paul. The row in Settings, System is there.

### B50. Setup, last step: the rows
- **Where:** Every shape
- **The guide:** Tasks are coals until they are done, then lit embers (Cauldron also in the last step). (Section "Screens, Tasks inside a setup step; Embers")
- **Hearth now:** The rows only say "Done" or "Later", without an ember.
- **Why:** Don't know
- **Picture:** real_setup_done, real_phone_setup_6_done, real_setup_line_43
- **Code:** ui/ScreensMain.kt: FirstRunScreen
- **Suggestion:** Change it.

### B51. Setup, last step: the row Extras
- **Where:** Every shape
- **The guide:** It says what is still missing. (Section "Screens, What a setup asks, 6")
- **Hearth now:** It says "Nothing brought over" and "Later" when only root was allowed in that step.
- **Why:** Don't know
- **Picture:** real_setup_done
- **Code:** ui/ScreensMain.kt: FirstRunScreen
- **Suggestion:** Change it.

### B52. After the first tour on a phone
- **Where:** Upright, with a controller
- **The guide:** The focus goes back to the item it came from. (Section "Lessons from Hearth, After a dialog")
- **Hearth now:** When the tour ends from card 4, the focus is on the search button. It was so in rc28 too.
- **Why:** Don't know
- **Picture:** real_phone_tour_start
- **Code:** AppViewModel.kt: endTour; ui/ScreensMain.kt: PlatformsNormal
- **Suggestion:** Find the cause, then change it.

### B53. Long names in windows
- **Where:** Names of files to install, emulators, apps; with the focus
- **The guide:** The focused item shows its full name by scrolling it by. (Section "Further decisions, Long names")
- **Hearth now:** The name is cut with "..." and stays so.
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/UiKit.kt: SettingRow
- **Suggestion:** Change it.

### B54. Small space around lists with a fade at the bar
- **Where:** Grid, Home as a list, Apps, Order of platforms
- **The guide:** The row with the focus stands 26 clear of the fade. (Section "The same everywhere, 5")
- **Hearth now:** Only 12, because these lists use the page's edge and not the 26 of the other lists.
- **Why:** Don't know
- **Picture:** real_games_grid, real_apps, real_reorder
- **Code:** ui/ScreensMain.kt: GamesScreen, AppsScreen, ReorderScreen
- **Suggestion:** Ask the guide chat (see C9).

### B55. Colour of the star
- **Where:** Every shape, touch and controller
- **The guide:** No colour is written into a screen; the star's two colours are named by the guide. (Section "Colours, type and logos")
- **Hearth now:** The two right values are written in the app.
- **Why:** Don't know
- **Picture:** real_games_grid
- **Code:** ui/UiKit.kt: favColor
- **Suggestion:** Keep the look; have the kit give the colour.

### B56. Round button "..." and star on the page of a game and in Showcase
- **Where:** Phone upright, touch
- **The guide:** One row, 56 high. (Section "Screen layout, 3 (Action buttons at the bottom of a page)")
- **Hearth now:** 50 high in Showcase and on the game page, 48 in the card view.
- **Why:** Don't know
- **Picture:** real_phone_showcase, real_phone_game_page, real_phone_cards
- **Code:** ui/ScreensShowcase.kt: GamePageScreen, ShowcasePortrait; ui/ScreensMain.kt: GameCards
- **Suggestion:** Change it: one height for all three. Which one: see C7.

### B57. Drawings nobody uses
- **Where:** No screen
- **The guide:** Icons come from the kit. (Section "The Firelight kit (one shared set of icons)")
- **Hearth now:** Icons.calendar, tag, developer, publisher, battery, QIcons.star and the parameter "logo" of QRow are not used any more.
- **Why:** Don't know; left over
- **Picture:** No picture
- **Code:** ui/Beacon.kt: Icons; ui/Qam.kt: QIcons, QRow
- **Suggestion:** Change it: take them out.

### B58. Test pictures that can wobble
- **Where:** Phone sideways by touch, Flare on Light, settings with an update
- **The guide:** A picture never changes by itself. (Section "Picture comparison; A new or changed screen, Steady pictures")
- **Hearth now:** Three can differ by a few pixels from run to run.
- **Why:** A known fault, in docs/STATUS.md
- **Picture:** real_touch_phone_side, flare_showcase_light, real_set_update
- **Code:** app/src/test/.../FirelightShotsTest.kt
- **Suggestion:** Only watch it, never loosen the check.

### B59. The picture "real_message"
- **Where:** 16:9
- **The guide:** A picture for every part, named after it. (Section "A new or changed screen")
- **Hearth now:** It shows the pill for running work, not a message. No picture shows a normal message outside the setup.
- **Why:** Don't know
- **Picture:** real_message
- **Code:** app/src/test/.../FirelightShotsTest.kt: realMessage
- **Suggestion:** Change it: rename it and add a real one, also for a phone.

### B60. Name for the shape of the covers
- **Where:** Window "Set up a platform" and settings of a platform, every shape
- **The guide:** One setting has one name. (Section "Further decisions, Same setting, same name")
- **Hearth now:** "Cover format" in the window, "Box art shape" on the page.
- **Why:** Don't know
- **Picture:** real_setup_platform, real_phone_quick_button_platform
- **Code:** ui/Dialogs.kt: SetupSystemDialog; ui/ScreensMain.kt: SystemEditScreen
- **Suggestion:** Change it: one name, the same as in Cauldron.

## C. Unclear in the guide

### C1. Menu of a platform on Home (X or holding)
- **Where:** Every shape, touch and controller
- **The guide:** Only the menu of a game is described. (Section "Shared parts, X on a game; Long-press")
- **Hearth now:** Open, Look for new games, Get missing artwork, Platform settings. Android has Add apps in the second place. On Continue it is the menu of that game.
- **Why:** Paul decided it, 31 December 2026 (docs/rc29-message.md, point 5).
- **Picture:** real_menu_home, real_menu_home_43, real_menu_home_square, real_phone_home_held
- **Code:** ui/Dialogs.kt: PlatformMenu
- **Suggestion:** Change the guide: put it in, Cauldron has platforms too.

### C2. A menu that opens beside its item
- **Where:** 4:3, square and phone
- **The guide:** "A small solid card next to the item". For narrow screens nothing is said. (Section "Shared parts, Long-press")
- **Hearth now:** On 16:9 it stands beside the item. On narrow screens it stands in the middle, as wide as a window.
- **Why:** Don't know
- **Picture:** real_menu_home_square, real_phone_home_held, real_menu_game_phone
- **Code:** ui/Dialogs.kt: DialogHost
- **Suggestion:** Change the guide: name the middle for narrow screens.

### C3. Hints on Home that don't fit
- **Where:** 4:3: B; phone and square: Y
- **The guide:** Hints go in the order Select, L and R, B, Y, X. The new "X Options" is stronger than "B Library" and "Y Search". (Section "Screen layout, 3 (Not enough room)")
- **Hearth now:** "B Library" is gone on 4:3, "Y Search" on a phone and on a square screen. The buttons still work.
- **Why:** My own decision: the guide's order. In the report of rc29; docs/STATUS.md says it was not decided against.
- **Picture:** real_home_43, real_menu_home_phone, real_menu_home_square
- **Code:** ui/ScreensMain.kt: PlatformsNormal; kit: FireHintRow
- **Suggestion:** Keep it, or have the guide say that X goes first on Home.

### C4. Search on a square screen
- **Where:** Square
- **The guide:** The results stand below the keys (fireSearchBelow). (Section "Shared parts, Search")
- **Hearth now:** One result fits, and its lower edge fades even though it is a whole row.
- **Why:** Paul decided it, 31 December 2026: it stays so for rc29. The size comes from the kit.
- **Picture:** real_square_search
- **Code:** kit: FireSearchScreen; ui/ScreensMain.kt: SearchScreen
- **Suggestion:** Change the guide or the kit: smaller keys or less space on square screens.

### C5. Names for learning the confirm button
- **Where:** Setup and settings
- **The guide:** The setup calls it "Confirm button", the settings "Learn the confirm button". One rule says that a setting has the same name everywhere. (Section "Screens, The confirm button; Further decisions, Same order everywhere")
- **Hearth now:** Both names, as the two places of the guide say.
- **Why:** My own decision. In the report of rc29; docs/STATUS.md says it was not decided against.
- **Picture:** real_setup_welcome_pad, real_set_controls
- **Code:** ui/ScreensMain.kt: FirstRunScreen; ui/ScreensSettings.kt: ControlsPage
- **Suggestion:** Keep it, and say in the guide that this is meant.

### C6. "Last played" in the grid
- **Where:** Grid, every shape
- **The guide:** The chip stands at the bottom left of every cover. The name of the focused game lies there too. (Section "The same everywhere, 8")
- **Hearth now:** No chip in the grid (see B20).
- **Why:** Don't know
- **Picture:** real_games_grid, real_games_grid_43
- **Code:** kit: FireCover; ui/ScreensMain.kt: GamesScreen
- **Suggestion:** Change the guide: say what happens on the focused cover.

### C7. Height of the row with Play
- **Where:** Phone upright
- **The guide:** The large row is 56 high, and "so does the row of the three game apps" stays as it is. Which height the row with Play, star and menu has is not said. (Section "Screen layout, 3; Screens, Showcase held upright")
- **Hearth now:** 50 and 48 (see B56).
- **Why:** Don't know
- **Picture:** real_phone_showcase, real_phone_cards
- **Code:** ui/ScreensShowcase.kt: GamePageScreen, ShowcasePortrait
- **Suggestion:** Change the guide: name one height.

### C8. Quick menu held upright and the bar
- **Where:** 4:3, square, phone
- **The guide:** Sheets stop above the hint bar, but this panel comes from below and reaches the edge. Where the hints stand then is not said. (Section "The same everywhere, 1; Screens, The quick menu moves; Further decisions, Panels at the screen's edge")
- **Hearth now:** It covers the bar and shows no hints (see B38).
- **Why:** Don't know
- **Picture:** real_qam_tabs_43, real_phone_qam
- **Code:** ui/Qam.kt: QamPanel; kit: FireQuickPanel
- **Suggestion:** Change the guide: hints inside the panel, as held sideways.

### C9. Room at a bar without a band
- **Where:** Grid, Home as a list, Apps
- **The guide:** 12 above the bar in one place, 26 clear of the fade in another. The two can't both hold where the fade is the edge of the page. (Section "Screen layout, 2; Lessons from Hearth, Room to scroll; The same everywhere, 5")
- **Hearth now:** 12 (see B54).
- **Why:** Don't know
- **Picture:** real_games_grid, real_apps
- **Code:** ui/ScreensMain.kt: GamesScreen, AppsScreen
- **Suggestion:** Change the guide: say which one counts with fireBarFade.

### C10. Tips: place, hints and buttons
- **Where:** Every shape, touch and controller
- **The guide:** Only that no button of a tip has the glass look. Where a tip stands, how wide it is and which hints show is not said. (Section "Shared parts, Dialogs")
- **Hearth now:** At the bottom, 72 above the edge (96 by touch), at most 640 wide, "Later" and the main action. The bar keeps the page's hints.
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/Tour.kt: TipBanner
- **Suggestion:** Change the guide: describe the tip.

### C11. Work that runs ("Finding artwork 48 of 112")
- **Where:** Every shape, touch and controller
- **The guide:** A breathing ember means "working on it", and counted jobs have the loading line under the header. Whether a counted job also has the ember is not said. (Section "Embers; Shared parts, A download looks the same; Lessons from Hearth")
- **Hearth now:** The loading line and a pill with the words in the header, without an ember.
- **Why:** Don't know
- **Picture:** real_message
- **Code:** ui/AppRoot.kt: Overlays
- **Suggestion:** Change the guide.

### C12. B while such work runs
- **Where:** Every shape, touch and controller
- **The guide:** B always does the same and goes back one step. (Section "Shared parts, Closing an app")
- **Hearth now:** While artwork is being searched, B stops the search first, on every page. The pill says "Stop (B)", the bar still says "B Back" or "B Library".
- **Why:** Don't know
- **Picture:** real_message
- **Code:** AppViewModel.kt: backOne; ui/AppRoot.kt: Overlays
- **Suggestion:** Ask Paul: stop only by touch and in the quick menu, tab Activity, where "Stop" is already.

### C13. The page's hints under a tour
- **Where:** With a controller
- **The guide:** A window replaces the page's hints; they never stand dimmed behind it. For a tour card, only the marked hint glows. (Section "Screen layout, 3; Screens, Tours")
- **Hearth now:** The bar stays, dimmed, and the marked hints are lit.
- **Why:** Don't know
- **Picture:** real_tour_home, real_tour_menu
- **Code:** ui/Tour.kt: TourOverlay
- **Suggestion:** Change the guide: say that a tour keeps the bar.

### C14. Learning the confirm button: what B does
- **Where:** With a controller
- **The guide:** B always cancels a window. Here the player may press just that button to confirm. (Section "Shared parts, Dialogs; Screens, The confirm button")
- **Hearth now:** A and B are both taken as the answer, so B can't cancel. "Cancel" works by touch.
- **Why:** Don't know
- **Picture:** real_confirm_window
- **Code:** AppViewModel.kt: askConfirmButton; ui/Dialogs.kt: InfoDialog
- **Suggestion:** Change the guide: name the exception.

### C15. First focus of the update window
- **Where:** With a controller
- **The guide:** One place says Cancel first when the text is from the internet, the part "Update" says nothing. (Section "Shared parts, Dialogs; Update")
- **Hearth now:** On "Update" (see B7).
- **Why:** Don't know
- **Picture:** real_update_dialog
- **Code:** ui/Dialogs.kt: UpdateDialog; kit: FireUpdateDialog
- **Suggestion:** Change the guide: say it for this window.

### C16. Running apps: the bar
- **Where:** Every shape
- **The guide:** One button of the app's own at the left, only on the main screen. "Clear all" stands at the bottom of a list. (Section "Screen layout, 3; Lessons from Hearth, Lists of finished things")
- **Hearth now:** "Close all" stands in the middle of the hint bar.
- **Why:** Don't know
- **Picture:** real_switcher
- **Code:** ui/Switcher.kt: SwitcherScreen
- **Suggestion:** Change the guide, or move the button above the bar.

### C17. Page Apps on a phone
- **Where:** Phone upright, touch
- **The guide:** The row is "Apps", "Search", "Menu". For the page Apps itself nothing is said. (Section "Screen layout, 3 (On a phone without a controller)")
- **Hearth now:** Only "Search" and "Menu".
- **Why:** Don't know
- **Picture:** No picture
- **Code:** ui/ScreensMain.kt: AppsScreen; ui/Beacon.kt: MainBar
- **Suggestion:** Keep it, and say so in the guide.

### C18. Action buttons of a page on a phone
- **Where:** Phone upright, touch: Order of platforms, settings of a platform, typing a text, Home
- **The guide:** Large row at the bottom, 56 high. Whether it also counts for buttons that stand elsewhere today is not said. (Section "Screen layout, 3 (Action buttons at the bottom of a page)")
- **Hearth now:** "Done" and "Look for new games" stand in a row under the header, "Done" and "Paste" under the field, "Add platform" and "Reorder" as small buttons above the bar.
- **Why:** Don't know
- **Picture:** real_phone_text_finger_key, real_phone_quick_button_platform, real_phone_home
- **Code:** ui/UiKit.kt: Frame; ui/TextPage.kt: TextPage; ui/ScreensMain.kt: PlatformsNormal
- **Suggestion:** Change the guide: say for which pages it counts.

### C19. Buttons that can't be pressed now
- **Where:** Every shape
- **The guide:** Rows that are locked are at 60 %. For buttons only the word "greyed". (Section "Screen layout, 3; Lessons from Hearth, Every row of a list is a focus stop")
- **Hearth now:** 40 %.
- **Why:** Don't know
- **Picture:** real_two_folders
- **Code:** ui/UiKit.kt: HButton
- **Suggestion:** Change the guide: one value for buttons.

### C20. Name of the quick menu
- **Where:** Settings, setup, tour
- **The guide:** The guide says "quick menu". It names no title for the setting. (Section "Further decisions, Same setting, same name")
- **Hearth now:** "Quick Access Menu" as the title in settings, setup and tour; "quick menu" in some sentences.
- **Why:** Don't know
- **Picture:** real_set_controls, real_tour_qam_steps, real_qam_setup_4_extras
- **Code:** ui/ScreensSettings.kt: ControlsPage; ui/Tour.kt: QamTourOverlay
- **Suggestion:** Change the guide: one name for Hearth and Wildfire.

### C21. Home and layout, Emulators, Backup: Hearth's own settings pages
- **Where:** Every shape
- **The guide:** Which cards Hearth has is only told as "eight". The order of Emulators and of Home and layout is not said. (Section "Further decisions, Same order everywhere; Screens, Settings")
- **Hearth now:** Library, Artwork, Emulators, Home and layout, Backup, then the shared three.
- **Why:** Don't know
- **Picture:** real_settings, real_set_views, real_set_emulators, real_set_backup
- **Code:** ui/ScreensSettings.kt: SettingsScreen, ViewsPage, EmulatorsPage
- **Suggestion:** Keep it, and write it into the guide.

### C22. The one row in the group "Sources"
- **Where:** Every shape
- **The guide:** The guide has a heading ACCOUNTS AND KEYS; Paul's newer message has one row with that name. (Section "Shared parts, Artwork and details")
- **Hearth now:** Heading "Sources", row "Accounts and keys" (see A3).
- **Why:** My own decision for the heading. In the report of rc29; docs/STATUS.md says it was not decided against.
- **Picture:** real_set_keys, real_keys
- **Code:** ui/ScreensSettings.kt: ArtworkPage
- **Suggestion:** Change the guide, the same for Cauldron.

## D. Not checked

In this part the guide counts as for the other shapes of the same screen (Section "A new or changed screen": a picture for every screen).
"Why" is the same for all: no picture was drawn yet, or it needs a real device.

### Screens or shapes without a picture

- **D1. Tips (artwork, no emulator).** Missing: every shape, touch and controller. **Note:** The test opens them but keeps no picture. **Code:** ui/Tour.kt: TipBanner. **Suggestion:** add the pictures.
- **D2. Normal messages at the bottom.** Missing: every shape outside the setup, above all on a phone by touch. **Pictures there are:** Only the setup has a picture (real_phone_setup_message). **Code:** ui/AppRoot.kt: Overlays. **Suggestion:** add the pictures.
- **D3. Settings of a platform.** Missing: 4:3, square, phone sideways; the end of the page (Danger zone) in no shape. **Pictures there are:** real_platform (16:9), real_phone_quick_button_platform (upright, down to Status). **Code:** ui/ScreensMain.kt: SystemEditScreen. **Suggestion:** add the pictures.
- **D4. Launch command.** Missing: 4:3, square, phone. **Pictures there are:** 16:9: real_command. **Code:** ui/ScreensMain.kt: LaunchEditScreen. **Suggestion:** add the pictures.
- **D5. Order of platforms.** Missing: 4:3, square, phone upright and sideways, by touch. **Pictures there are:** 16:9: real_reorder, real_reorder_held. **Code:** ui/ScreensMain.kt: ReorderScreen. **Suggestion:** add the pictures.
- **D6. Apps, as a grid and as a list.** Missing: 4:3, square, phone. **Pictures there are:** 16:9: real_apps, real_apps_list, real_apps_light. **Code:** ui/ScreensMain.kt: AppsScreen. **Suggestion:** add the pictures.
- **D7. Menu of an app on the page Apps.** Missing: every shape. **Note:** No picture. **Code:** ui/Dialogs.kt: AppMenuDialog. **Suggestion:** add the pictures.
- **D8. Windows: Emulator, details of an emulator, Install emulator, Add apps, Set up Android, Replace artwork (both windows), Create a Hearth folder, Add game for PC.** Missing: every shape. **Note:** They open in a test on the smallest screen, which checks the height of every button. No picture of their own. **Code:** ui/Dialogs.kt. **Suggestion:** add the pictures.
- **D9. Window Launch method.** Missing: 4:3, square, and a phone by touch. **Pictures there are:** real_small_window, real_small_window_upright. **Code:** ui/Dialogs.kt: LaunchMethodDialog. **Suggestion:** add the pictures.
- **D10. Window Add a platform and Set up a platform.** Missing: 4:3, square, phone. **Pictures there are:** 16:9: real_add_platform, real_setup_platform. **Code:** ui/Dialogs.kt: AddSystemDialog, SetupSystemDialog. **Suggestion:** add the pictures.
- **D11. Update, What changed, About, two folders.** Missing: 4:3 and square. **Note:** 16:9 and phone have pictures. **Code:** ui/Dialogs.kt. **Suggestion:** add the pictures.
- **D12. Artwork window with the tab of a kind.** Missing: 4:3 and square. **Pictures there are:** Only "In use" on 4:3 (real_pictures_in_use_43). **Code:** ui/Dialogs.kt: CoverDialog. **Suggestion:** add the pictures.
- **D13. Running apps.** Missing: 4:3, square, phone. **Note:** 16:9 has five pictures. **Code:** ui/Switcher.kt: SwitcherScreen. **Suggestion:** add the pictures.
- **D14. Settings pages behind the cards.** Missing: 4:3 and square; upright only Look and sound and Library; the lower rows of most pages. **Pictures there are:** real_set_\*, real_settings_43. **Code:** ui/ScreensSettings.kt. **Suggestion:** add the pictures.
- **D15. Licences.** Missing: square and phone sideways. **Pictures there are:** real_licences, real_licences_43, real_phone_licence. **Code:** ui/Licences.kt. **Suggestion:** add the pictures.
- **D16. Empty pages.** Missing: 4:3, square, phone sideways; Home without platforms and Showcase without artwork only 16:9. **Pictures there are:** real_empty, real_none_\*, real_phone_none_fav. **Code:** ui/Common.kt: EmptyState. **Suggestion:** add the pictures.
- **D17. Error page of the kit and crash page.** Missing: every shape but 16:9. **Pictures there are:** crash is the kit's drawing with Hearth's words. **Code:** ui/Common.kt: EmptyState. **Suggestion:** add the pictures.
- **D18. List of hidden games without a game.** Missing: every shape. **Note:** No picture. **Code:** ui/ScreensMain.kt: GamesScreen. **Suggestion:** add the pictures.
- **D19. Showcase.** Missing: 4:3 and square. **Note:** 16:9, upright and phone have pictures. **Code:** ui/ScreensShowcase.kt: ShowcaseScreen. **Suggestion:** add the pictures.
- **D20. Game page.** Missing: square, and a phone sideways. **Note:** 16:9, 4:3 and upright have pictures. **Code:** ui/ScreensShowcase.kt: GamePageScreen. **Suggestion:** add the pictures.
- **D21. Games as cards.** Missing: 4:3 and square with a controller. **Pictures there are:** By touch: real_touch_43, real_touch_square. **Code:** ui/ScreensMain.kt: GameCards. **Suggestion:** add the pictures.
- **D22. Home, held sideways on a phone, by touch and with a controller.** Missing: phone sideways. **Pictures there are:** Only with a menu open: real_menu_home_side. **Code:** ui/ScreensMain.kt: PlatformsNormal. **Suggestion:** add the pictures.
- **D23. Tour of the quick menu, cards 1, 2, 3 and 5.** Missing: 4:3, square, phone. **Pictures there are:** 16:9: real_tour_qam_steps, real_tour_qam_skip. The words of card 3 on 4:3 were measured by a test only. **Code:** ui/Tour.kt: QamTourOverlay. **Suggestion:** add the pictures.
- **D24. First card and last card of the first tour.** Missing: 4:3, square, phone. **Note:** No picture of the first card in any shape. **Code:** ui/Tour.kt: TourOverlay. **Suggestion:** add the pictures.
- **D25. Search with results and without.** Missing: phone sideways, square with nothing found. **Note:** The other shapes have pictures. **Code:** ui/ScreensMain.kt: SearchScreen. **Suggestion:** add the pictures.
- **D26. Light, AMOLED and Flare.** Missing: most windows, the setup, the tours, the settings pages. **Note:** Home, list, menus, quick menu, a game page and Showcase have pictures in some of them. **Code:** ui/UiKit.kt. **Suggestion:** add the pictures.
- **D27. Large letters.** Missing: every screen. **Note:** Not possible in Hearth: it keeps the font scale at 1.0, as the guide says. **Code:** MainActivity.kt. **Suggestion:** keep it.
- **D28. Movement: focus growing and fading, page changes, quick menu sliding, splash, growing logo, Starting screen.** Missing: every shape. **Note:** Pictures stand still. The end states are checked. **Code:** ui/SetupSplash.kt, ui/Qam.kt. **Suggestion:** keep it.
- **D29. Android's own start screen.** Missing: every device and theme. **Note:** Drawn by Android. The values in themes.xml follow the guide; not seen. **Code:** app/src/main/res/values/themes.xml. **Suggestion:** keep it.
- **D30. Sounds.** Missing: every screen. **Note:** Which sound plays is tested in places; how it sounds is not. Not compared with the guide point by point. **Code:** Sounds.kt. **Suggestion:** keep it.

### What only Paul can try on a device

- **D31. rc29: the new menus on a real handheld, with root and with the quick menu; "Notification access" and the tab coming and going; holding a tile on Home; Start in a tour with a real controller; B in windows over a list that was moved on; the confirm button in the setup.** No picture. **Code:** ui/Dialogs.kt, ui/Qam.kt, ui/Tour.kt. **Suggestion:** try it and tell the work chat.
- **D32. rc28: a tap on the hint "A" right after moving with the D-pad, on a page, in a window and in the quick menu; "Look for new games" for one platform after deleting a game's file.** No picture. **Code:** ui/UiKit.kt: HintItem; AppViewModel.kt: rescanSystem. **Suggestion:** try it and tell the work chat.
- **D33. rc27: the setup on a real phone held upright and on a handheld; hints tapped at the upper edge of the bar; the first backup before an update.** No picture. **Code:** ui/ScreensMain.kt: SetupPage. **Suggestion:** try it and tell the work chat.
- **D34. rc26: "Play" with the SD card out, from Hearth and from Roost.** No picture. **Code:** GameStart.kt. **Suggestion:** try it and tell the work chat.
- **D35. rc25: a start from Roost without a status bar, its card going over into Cauldron's and Skewer's without a gap; the setup on a real phone.** No picture. **Code:** Roost.kt. **Suggestion:** try it and tell the work chat.
- **D36. rc24: a start from Roost with another emulator and right after waking; an SD card with only the games, out and in again.** No picture. **Code:** Roost.kt, Suite.kt. **Suggestion:** try it and tell the work chat.
- **D37. rc23: the Hearth folder on the SD card after a reboot and after the lock screen.** No picture. **Code:** Suite.kt. **Suggestion:** try it and tell the work chat.
- **D38. rc21: L2 and R2 in the launch command; "Paste" from the browser; a real game with .nutshell and .nsp or .xci; a favorite changed while the card is out; a restore in a real setup.** No picture. **Code:** ui/TextPage.kt, Nutshells.kt, SharedGames.kt, Backup.kt. **Suggestion:** try it and tell the work chat.
- **D39. Older: a restore after a new installation or on a second device; the first start with a big library; whether Android's gallery leaves the picture folder out; the setup in the real edition with the quick menu; Flare on the stick lights.** No picture. **Code:** Backup.kt, Scanner.kt, Pictures.kt. **Suggestion:** try it and tell the work chat.
- **D40. How TalkBack reads the screens.** No picture. **Code:** ui/UiKit.kt: HButton. **Suggestion:** try it and tell the work chat.
- **D41. Rounded corners and a camera in the display of a real phone, held sideways both ways.** No picture. **Code:** ui/UiKit.kt: Frame. **Suggestion:** try it and tell the work chat.
