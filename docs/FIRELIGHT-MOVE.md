# Moving Hearth to Firelight

The list of Hearth's real screens, the board each one should look like, and the layout or parts of the kit that
draw it, in the order to move them. It belongs to Hearth only; docs/FIRELIGHT.md is the guide for all four apps.

## How to move a screen

1. Read docs/FIRELIGHT.md first: the kit, the rules, and the table that says which layout draws which board.
2. Open the board on the canvas "Kindling UI rework", page "Firelight — all four apps", and the picture of the layout
   (`FirelightShotsTest` writes it to `build/screens/`; the build prints each picture in its log as `FIREPIC name`).
3. Change only what the screen **draws**. Every focus requester, `onFocus`, `focusProperties`, key handler, long press,
   scroll-into-view and the order of focusable items stay exactly as they are. Where a layout of the kit takes
   `itemModifier` / `rowModifier` / `tabModifier` / `cardModifier` / `keyModifier` / `modifierOf`, pass the app's own
   focus and click modifiers through it, unchanged.
4. If a board seems to need a change in behaviour (another focus order, another button), stop and ask first.
5. Check the screen: its picture in the build next to its board. The `real_…` pictures show the real app.
   Then read the step "Compare the Firelight pictures": only this screen's pictures may have changed. Make them the new
   references in the same commit (docs/FIRELIGHT.md, "Picture comparison").
6. Add the moved screen to `FirelightShotsTest` as `real_<screen>`, drawn by the app's own code with sample data, and
   save its picture as a reference (docs/FIRELIGHT.md, "Moving a real screen").
7. A part with no board of its own follows the closest board named in the table below, built only from kit parts and
   `FirePal`. If nothing fits, or it needs a new part, stop and ask first.
8. One screen per commit, so a screen that looks wrong can be undone alone.

## Step 0: the bridge (do this first)

`ui/firelight/hearth/HearthBridge.kt` turns Hearth's palette into the Firelight palette and draws an item the Firelight way:

- Wrap the root once in `ProvideFire { … }`: `AppRoot`. The alpha already recolours `Pal` through `firePalette` and draws `FocusBox` in cream: keep that, and take the rest from here.
- In UiKit.kt (`FocusBox`, `HButton`, `CButton`, `SettingRow`, `ToggleRow`, `ChoiceRow`, `DropRow`, `Segmented`, `Pill`, `HintKey`, `HintBar`), replace only the drawing (background, border, shadow, focus ring) with `Modifier.fireItem(focused, …)` and
  the text colours with `onItem(focused)` / `onItemSub(focused)`. Keep every focus and click modifier, in its order.
  After this step every screen already has Firelight's colours, focus and surfaces; the steps below give each screen
  its Firelight layout.

## The screens, in order

| # | Screen | Code today | Board | Layout and parts |
|---|---|---|---|---|
| 1 | Home | ScreensMain.kt `PlatformsScreen`, `PlatformsNormal`; Beacon.kt `StatusBar`, `MainBar`, `BarHints` | Hearth — Home (Dark, Light, AMOLED), 4:3, upright | `FireHearthHome` with `HearthTile`, `HearthContinue` |
| 2 | Games | ScreensMain.kt `GamesScreen`, `GameCards`; Beacon.kt `PlatformTabs`, `MetaColumns`, `MetaLine` | Hearth — Games | `FireHearthGames` with `HearthGameRow`; tabs grey unless focused |
| 3 | Showcase, game page | ScreensShowcase.kt `ShowcaseScreen`, `ShowcaseLandscape`, `GamePageScreen`, `Backdrop`, `LastPlayedChip`, `FlowRowChips` | Hearth — Showcase view; Game page | `FireHearthShowcase`; `FireGamePage` |
| 4 | Apps | ScreensMain.kt `AppsScreen`; Common.kt `AppIcon` | Hearth — Apps | `FireHearthApps` |
| 5 | Running apps | Switcher.kt `SwitcherScreen`, `AppCard` | Hearth — Running apps | `FireHearthSwitcher` |
| 6 | Quick menu | Qam.kt `QamPanel`, `QamHeader`, `RailButton`, `QamContent`, `QRow`, `InfoCard`, `BatteryCard`, `Tile`, `SliderRow`, `BrightnessRow`, `VolumeRow`, the four tiles, `StepCard`, `NotifRow`, `MediaCard`, `Avatar` | Hearth — quick menu, all six tabs | `FireHearthQuick` with `HearthQamGame`, `HearthQamApps`, `HearthQamActivity`, `HearthQamNotifications`, `HearthQamShortcuts`, `FireSliderCard`, `FireToggleTile` |
| 7 | Search | ScreensMain.kt `SearchScreen` | Search | `FireSearchScreen`, `FireKeyGrid` |
| 8 | Reorder, system and launch editors | ScreensMain.kt `ReorderScreen`, `SystemEditScreen`, `CheckLine`, `LaunchEditScreen` | Settings pages | `FireSettingsPage`, `FireSettingRow`, `FireRow` |
| 9 | Dialogs, Start menu | Dialogs.kt (all), Common.kt `EmptyState` | Dialog, Picker, Permission, Update, Start menu, Long-press menu, Empty and error | `FireScrim`, `FireDialogCard`, `FireMenuPanel`, `FirePopupMenu`, `FireRow`, `FireStateScreen` |
| 10 | Settings | ScreensSettings.kt `SettingsScreen`, `Page`, `LayoutPage`, `AppearancePage`, `PlatformsPage`, `BackupPage`, `ArtworkPage`, `EmulatorsPage`, `ControlsPage`, `AboutPage`, `Note` | Settings — Hearth, settings pages, Licences | `FireSettingsHome` with `HearthSettingsCards`; `FireSettingsPage`; `FireLicences` |
| 11 | First run, setup | ScreensMain.kt `FirstRunScreen`, `SetupSide` | Setup | `FireSetupFrame`, `FireOptionCard`, `HearthSetupSteps` |
| 12 | Splash | SetupSplash.kt, AppRoot.kt `Splash` | Splash (start, middle, end) | `FireSplashFrame` with `HearthSplashLogo` |
| 13 | Tour | Tour.kt `TourOverlay`, `QamTourOverlay`, `TourKicker`, `TourDots`, `TourRow`, `TourLibrary`, `TipBanner` | Tour | `FireTourVeil` around the **whole** element, `FireTourCard` |
| 14 | Backdrop | AppRoot.kt `Backdrop`, UiKit.kt `FireWarmth` | every board | `FireBackdrop` (Coil's `BlurTransformation`, never `Modifier.blur`) |

## Notes

- The theme interface for Cauldron and Ember (ThemeProvider.kt) stays as it is: the kit works out its colours from the theme and accent it already sends.
- A tour step lights the **whole** element it names: measure the outermost element (`onGloballyPositioned` of the
  focusable item, with its grow), never a part inside it. The hole is 12 larger on every side.
