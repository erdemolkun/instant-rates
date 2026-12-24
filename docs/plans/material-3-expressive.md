# Plan: move the whole app to Material 3 Expressive

Status: in progress, all steps done, except the optional value in step 5 and the baseline profile · Written 2026-12-23

The app is all Compose and Material 3, but it uses the components as they were before Expressive,
and overrides most of their colours, type and shapes by hand. This plan lists what has to change, in
an order where every step can be merged on its own.

## What Expressive means here

Material 3 Expressive is an extension of Material 3, not a replacement. For this app it comes to
six things:

| Part | Today | Target |
|---|---|---|
| Theme | `MaterialTheme` with a partial colour scheme | `MaterialExpressiveTheme` with a complete one |
| Colour | `RatesColors`, `colors.xml` and hex values in the screens | Colour roles only, plus source colours |
| Type | Sizes and weights set by hand in each screen | Type scale styles, emphasized ones for values |
| Shape | Component defaults, 4 dp in the chart marker | The shape scale, and shapes that change when pressed or selected |
| Motion | One hand-written `tween` fade | `MotionScheme.expressive()` springs |
| Components | Bottom bar, radio and checkbox dialogs, plain cards | Floating toolbar, connected buttons, segmented lists, loading indicator |

## Scope

- **In scope:** `RatesTheme`, all three screens, every dialog, the navigation sheet, screen
  transitions, the chart's styling, and the website's copy of the theme.
- **Out of scope:** `core/`, `server/`, polling, alarms logic, storage and view models. The screens
  keep their parameters, unless a step says otherwise. Notifications are drawn by the system.
- **Not proposed:** a navigation bar or rail. The app has one main screen, with the others opened
  from it.

## Decisions to make first

Each has a recommendation; the rest of the plan assumes it.

1. **Brand colours or the wallpaper's (dynamic colour)?** Keep the brand's amber and blue-grey.
   Source colours identify the chart lines and are chosen for the app's surfaces, which wallpaper
   colours would change. Dynamic colour can be added later as a setting.
2. **Does the bottom bar stay?** Replace it with a floating toolbar that holds the add-alarm button.
   This is the most visible change. The conservative choice is `FlexibleBottomAppBar`.
3. **Does the website follow?** Yes for colours, type and corner radii, as `AGENTS.md` asks for both
   to change together. No for spring motion and shape morphing, which would need a lot of
   hand-written code there.

## Current problems this should fix

Measured from the colours in the code. WCAG AA asks for 4.5:1 for normal text, and 3:1 for large
text and icons.

| Where | Colours | Contrast |
|---|---|---|
| Rate values, light theme | `#FFB300` on `#F3F3F3` | 1.6:1 |
| Dialog buttons, light theme | `#FFB300` on white | 1.8:1 |
| Source names on cards, light theme | `#607D8B` on `#F3F3F3` | 3.9:1 |
| Source names on cards, dark theme | `#222222` on `#5F5F5F` | 2.5:1 |
| Rate values, dark theme | `#FFB300` on `#5F5F5F` | 3.6:1 |
| "Above" arrow, light theme | `#99CC00` on `#F3F3F3` | 1.7:1 |
| "Below" arrow, dark theme | `#FF4444` on `#5F5F5F` | 1.9:1 |
| Add-alarm icon on the alarms screen, dark theme | white on `#FFB300` | 1.8:1 |
| Chart marker text, dark theme | white on the default `inverseSurface`, `#E6E0E9` | 1.3:1 |

Two more, from the same cause:

- `RatesTheme` leaves out the container, tertiary, error and inverse roles, so they fall back to
  Material's purple baseline. Expressive components use the container roles heavily, so
  **swapping components before completing the scheme would turn parts of the app purple.**
- The add-alarm button is blue-grey on one screen and amber on the other.

## Steps

### 1. Update Compose

- The app needs `material3` 1.5.0; its Compose BOM, `2026.09.00`, brings 1.4.0. In 1.4.0 the
  Expressive components are absent and `MotionScheme.expressive()` is internal; no opt-in reaches
  them.
- **Recommended:** keep the BOM and set only `material3` to 1.5.0 in `gradle/libs.versions.toml`. It
  needs Compose 1.12, which the BOM already has.
- **Not yet:** BOMs `2026.11.01` and `2026.12.00` include `material3` 1.5.0, but also Compose 1.13,
  which must be compiled against Android 37.1. The project uses 37.0, and `compileSdk` is read as
  a whole number in `app/` and `baselineprofile/`. Do that update separately, then remove the
  override.
- `AddAlarmDialog.kt` needs `import androidx.compose.material3.ExposedDropdownMenu`: it is now an
  extension function, and doesn't compile without it.
- In 1.5.0 most of what this plan uses is stable. These still need
  `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`: `LoadingIndicator`,
  `ContainedLoadingIndicator`, `PullToRefreshDefaults.LoadingIndicator` and
  `RoundedPolygon.toShape()`. Opt in where they are used, not for the whole module.
- Two new deprecation warnings: the `RippleConfiguration` constructor in `RatesTheme.kt`, for step 2, and `rememberModalBottomSheetState` in `NavigationBottomSheet.kt`, for step 7.

Tried on 2026-12-23 with the recommended option and the new import, on top of `develop`
(`c1b8c1d`): `verifyRoborazziDebug` passes all 155 tests with no screenshot changed, and the minified
`assembleRelease` builds. Lint and the apksim tests weren't run.

### 2. Theme

`ui/compose/RatesTheme.kt`, `res/values*/colors.xml`

- Replace `MaterialTheme` with `MaterialExpressiveTheme`, and pass a colour scheme for **both**
  themes. Without one it uses `expressiveLightColorScheme()`, also in the dark theme; 1.5.0 has no
  dark counterpart. It sets the expressive motion scheme by default.
- Define every role in both schemes. Generate the tonal palettes from amber (primary) and blue-grey
  (secondary) with Material Theme Builder, then check them. Starting points:
  - Light `primary`: a dark amber such as the website's `#8F5A00` (5.8:1 on white, 5.2:1 on the
    current cards). Bright `#FFB300` becomes `primaryContainer`, with near-black content (9.5:1).
  - Light `secondary`: a darker blue-grey such as the website's `#546E7A` (5.4:1 on white).
  - Dark `primary`: `#FFB300` stays (7.8:1 on `#2C2C2C`).
  - `tertiary`: used for "above", with `error` for "below". Keep the arrow and the word, so colour is
    never the only sign.
- Remove `RatesColors`. `bar` and `onBar` become `surfaceContainer` and `onSurface`, `card` becomes
  `surfaceContainerHigh`, and `cardTitle` becomes `onSurfaceVariant`.
- Move the colours into Kotlin and delete `themedColors()`. `window_background` stays in XML for
  `themes.xml`, and must match `background` in both themes, or the app flashes on start.
- Keep `DarkRipple` and `RippleTest`. The dark surfaces are still near-black, where Material's own press
  feedback is barely visible. 1.5.0 deprecates setting its strength without offering a replacement, so
  suppress the warning.
- Keep `sourceColors`. Check the server's source colours against the new card surfaces: the light
  gold `#D4AF37` is already weak as text on light cards. Use it for a dot next to the name and
  `onSurface` for the name itself. The colours come from the server, so the app must not
  hard-code replacements.

### 3. Type and shape

- Replace every hand-set `fontSize` and `fontWeight` in `LandingScreen`, `AlarmsScreen`,
  `NavigationBottomSheet`, `ChartScreen`, `RatesTopAppBar` and `RateChart` with a style:

  | Text | Style |
  |---|---|
  | Rate value on a card | `titleLargeEmphasized` |
  | Current value on the chart screen (new) | `displaySmallEmphasized` |
  | Alarm value | `titleMediumEmphasized` |
  | Source names, supporting text | `labelLarge`, `bodyMedium` |
  | Section titles | `titleSmallEmphasized` |
  | Chart axis, legend, marker | `labelMedium` |

- Add tabular figures (`fontFeatureSettings = "tnum"`) to every changing value, so digits don't
  shift on each poll. The website already does this.
- Use `MaterialTheme.shapes` instead of `RoundedCornerShape(4.dp)`; `largeIncreased` (20 dp) for
  rate cards.
- Keep the system font. A variable font such as Roboto Flex would allow more expressive type, at a
  cost in APK size; decide after seeing the rest.

### 4. Main screen

`LandingScreen.kt`

- **Bars:** `BottomAppBar` and the centred FAB become a `HorizontalFloatingToolbar` with its
  `floatingActionButton` slot. Menu, interval and sources go in the toolbar. It
  collapses to the add button on scrolling down, but not with TalkBack on. Content needs enough
  bottom padding to scroll clear of it.
- **Rate cards:** use the clickable surface with `MaterialTheme.shapes` and no shadow, separated by
  colour instead. `Card`'s own `onClick` has no long press, so keep `combinedClickable`, and
  animate the corner shape on press from its `interactionSource`. Add an `onLongClickLabel`: nothing
  tells screen reader users today that a long press adds an alarm.
- **Rate icons:** put each in a container using a `MaterialShapes` shape. Give each rate type one
  shape. The alarms and the navigation sheet keep plain icons, which are too small there for one.
- **Value changes:** replace the 900 ms fade out and in with `MotionScheme` effects specs. Rates
  arrive every few seconds, so keep it subtle and don't move or resize the card.
- **Loading and failure:** show a `LoadingIndicator` above "Loading the sources…". Give the failed
  state an icon and an error-container surface.
- **Interval hint:** replace the bulleted line with an assist chip that opens the interval picker.
- **Wide windows:** at 610 dp and up the rows leave most of the screen empty. Let cards wrap in
  a `FlowRow` instead of scrolling sideways. A list and chart side by side, like the website's,
  is worth a separate plan.

### 5. Chart screen

`ChartScreen.kt`, `RateChart.kt`, `RatesTopAppBar.kt`

- **Top bar:** `MediumFlexibleTopAppBar`, with the rate as its title and the interval as its
  subtitle, in place of "Graph" and a second title below. It collapses on scroll, so short windows
  keep their height. The smoke test looks for "Graph"; see step 9.
- **Refresh:** pass `PullToRefreshDefaults.LoadingIndicator` as `PullToRefreshBox`'s `indicator`.
- **Chart:** put it on a `surfaceContainer` surface with `extraLarge` corners. Take the axis, guideline
  and marker colours from the scheme, and use `inverseOnSurface` for the marker text, which fixes
  the 1.3:1 above. Sell lines stay dashed.
- **Chart motion:** leave `animationSpec = null`. The chart gets a new model on every poll, and
  springing lines would suggest movement that the rates didn't have.
- **Current value (optional):** a large latest value above the chart. This needs new state from
  `ChartViewModel`, so it can be its own pull request.

### 6. Alarms screen

`alarm/AlarmsScreen.kt`

- **List:** cards become `SegmentedListItem`s with `ListItemDefaults.segmentedShapes(index, count)`
  and `SegmentedGap` between them: rate icon leading, value as the content, source and direction as
  supporting text, switch and delete trailing. Keep `animateItem()`, with specs from the motion
  scheme.
- **Master switch:** move it from the top bar into a labelled "Use alarms" row at the top of the list.
  An unlabelled switch in a coloured bar isn't clear, and it loses its background colour in step 2.
  When off, disable the look of the items rather than fading everything to 40%, which also
  makes text unreadable. Individual alarms can still be edited then, so they must still look
  tappable.
- **Direction arrow:** add up and down arrow icons instead of rotating the back arrow.
- **Switches:** drop the white thumb overrides (1.8:1 on amber) and use the default colours with a
  check icon in the thumb.
- **Add button:** `ExtendedFloatingActionButton`, as the medium one covers too much of a short list,
  with the text "Add Alarm", shrinking to its icon on scroll. Same colours as on the main screen.
- **Empty state:** a large icon in a `MaterialShapes` container and the text. The labelled add button
  is already on screen.
- **Delete:** consider an undo snackbar; deleting has no confirmation today.

### 7. Dialogs and the navigation sheet

`ui/compose/Dialogs.kt`, `PickerDialogs.kt`, `ThemeDialog.kt`, `alarm/AddAlarmDialog.kt`,
`NotificationPermission.kt`, `NavigationBottomSheet.kt`

- **Choice lists** (sources, interval, theme): replace `ChoiceRow` with the `selected` and `checked`
  overloads of `SegmentedListItem`. This changes all three dialogs in one place, and keeps the radio
  and checkbox semantics. Pass each source's colour as a dot.
- **Theme:** uses the list too. "Sistem varsayılanı" is too long for a third of a button group.
- **Add alarm:** "above" and "below" become a connected group of two `ToggleButton`s, using
  `ButtonGroupDefaults.connectedLeadingButtonShapes()` and its trailing counterpart. Give them the
  radio button role, as now. Update the dropdowns to the 1.5.0 menu shapes.
- **Buttons:** the confirming action is a filled `Button`, the other stays a `TextButton`.
- **Messages:** show "select at least one source" and "check value" in the dialog, next to the field.
  They are toasts now, and "check value" appears both ways.
- **Navigation sheet:** destinations become two groups of segmented list items, without the
  dividers. Its header uses type styles. The "Alarms" item shows an *add* alarm icon; give it a plain
  one.

### 8. Navigation motion and icons

- `navigation/AppNavigation.kt`: give `NavDisplay` transitions built from
  `MaterialTheme.motionScheme`, for forward, back and predictive back.
- `res/drawable`: replace the icons with one rounded Material Symbols set, on the website too. They
  were a mix of styles, and "GOLD" wasn't legible at 24 dp; the set has no gold, so draw bars in its
  style. Rename those whose names state a colour, such as `ic_add_alarm_white_24dp`, since all are
  tinted.

### 9. Tests, website and docs

- **Contrast test (new):** a JVM test that checks each content and container pair in both schemes
  against 4.5:1. It stops the problems in the table above from coming back.
- **Screenshots:** all 61 references change over steps 2 to 7. Update them in the pull request that
  changes them, following "Screenshots" in `AGENTS.md`, and review them in dark and 1.5× font. Freeze
  the loading indicator's animation, or its images differ on every run.
- **Smoke test and device tests:** `.github/scripts/apksim-smoke.sh` finds things by the words
  "Menu", "Sources", "Time Interval", "Add Alarm", "Graph", "Alarms" and "Dismiss". Keep those labels, or
  change the script in the same pull request. Its `Alarms` step needs care once a second "Alarms"
  label is on screen. Keep the test tags in `LandingScreenTags`, `ChartScreenTags` and
  `AlarmsScreenTags`.
- **Website:** copy the new colours into `web/public/style.css`, in all three places (light, and dark
  twice), and update the corner radii and type. Turn off any new transitions for
  `prefers-reduced-motion`.
- **Baseline profile:** regenerate it after step 7, as startup draws different components. Compare
  the startup benchmark and the APK size with `develop`.
- **Other:** new strings need Turkish translations. Add a line to `CHANGELOG.md` with each visible
  change, and update `docs/web.md` if the copied colours move.

## Pull requests

| # | Branch | Steps | Size | Depends on |
|---|---|---|---|---|
| 1 | `feature/material3-1.5` | 1 | Small | |
| 2 | `feature/expressive-theme` | 2, 3, contrast test, website colours | Large | 1 |
| 3 | `feature/expressive-dialogs` | 7 | Medium | 2 |
| 4 | `feature/expressive-alarms` | 6 | Medium | 2 |
| 5 | `feature/expressive-main-screen` | 4 | Large | 2 |
| 6 | `feature/expressive-chart` | 5 | Medium | 2 |
| 7 | `feature/expressive-motion-icons` | 8, baseline profile | Small | 3 to 6 |

Pull request 2 alone fixes most of the contrast problems, so it is worth doing even if the rest
waits. 3 to 6 can be done in any order. Don't release between 2 and 6: the screens would
mix both looks.

## Risks

- **Experimental APIs.** The loading indicators and polygon shapes may change in a later version. Each
  is used in one or two places, so a break is quick to fix.
- **Too much movement.** Rates update every few seconds. Use springs for things the user does, and only
  quiet colour or opacity changes for new rates. Check with animations turned off in the
  system settings.
- **Large text and Turkish.** Bigger type and wider buttons have less room to spare. The 1.5× font
  screenshots cover English only; add Turkish ones for the dialogs with button groups.
- **Recomposition.** Cards must still skip when their value hasn't changed. Read animated shapes
  and colours in the draw phase where possible, as the current fade does.

## Done when

- `RatesColors` and `themedColors()` are gone, and no screen sets a hex colour,
  `fontSize` or `fontWeight` outside the theme and previews.
- The contrast test passes for both themes.
- No part of either theme shows Material's default purple.
- The website's colours match the app's.
- CI is green, including the screenshots, the smoke test and the device tests.
