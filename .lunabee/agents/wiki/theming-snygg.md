# Theming — Snygg and ThemeManager

Keyboard look from **Snygg**, FlorisBoard CSS-like styling engine (`lib/snygg`, published as artifact
`snygg`). Settings app UI uses Material 3 (`app/.../app/apptheme/`), not Snygg. Related: [[extensions]]
(themes ship as theme extensions), [[ime]] (where styled elements render), [[fork-changes]].

## Model

- **Stylesheet** (`lib/snygg/.../SnyggStylesheet.kt`): JSON file, schema
  `https://schemas.florisboard.org/snygg/v2/stylesheet` (`SCHEMA_V2`). Keys are rules:
  - annotation rules: `@defines` (variables like `--primary`) and `@font`;
  - element rules: element name + optional attribute/selector, e.g. `clipboard-filter-chip[state=`active`]`.
- **Spec** (`SnyggSpecDecl.kt`, `SnyggPropertySet.kt`, `value/`): allowed properties per rule + value
  encoders (color, shape `rounded-corner(...)`, size, padding, font, uri, `var(--x)`…).
- **SnyggTheme** (`SnyggTheme.kt`): stylesheet "compiled" once (`compileFrom`) into queryable style data.
- **Element names** for keyboard: `enum class FlorisImeUi` (`app/.../ime/theme/FlorisImeUi.kt`), e.g.
  `window`, keys, smartbar, clipboard parts. Query attributes: `FlorisImeUi.Attr` (`code`, `mode`, shift state…).

## Rendering

- `FlorisImeTheme { }` (`app/.../ime/theme/FlorisImeTheme.kt`) wraps IME UI:
  `rememberSnyggTheme(activeStylesheet, FlorisAssetResolver)` then
  `ProvideSnyggTheme(... dynamicAccentColor, fontSizeMultiplier, rootAttributes = mode + shift state,
  materialYouFlags)`.
- Composables `SnyggBox`, `SnyggRow`, `SnyggColumn`, `SnyggText`, `SnyggIcon`, `SnyggButton`, `SnyggChip`,
  `SnyggSurfaceView`… (`lib/snygg/.../ui/`) take `elementName` + attributes, query their style.
- API 30+: window background drawn in `SnyggSurfaceView`, so it sits under inline-autofill chips.
  Older APIs: drawn in Compose tree.
- Material You: theme config carries `materialYouFlags`. Dynamic colors from `lib/color`.

## ThemeManager

`app/.../ime/theme/ThemeManager.kt`:

- Indexes theme components from all theme extensions. Re-evaluates when `prefs.theme.mode`, `dayThemeId`,
  `nightThemeId`, preview theme, or configuration change.
- `ThemeMode` (`ThemeMode.kt`): `ALWAYS_DAY`, `ALWAYS_NIGHT`, `FOLLOW_SYSTEM`, `FOLLOW_TIME`.
- Exposes `activeThemeInfo: StateFlow<ThemeInfo>`. `previewThemeInfo` overrides it during theme editor preview.
- Loaded theme files unzipped into `cacheDir/loaded/<uuid>` (upstream TODO: dir leaks).
- Built-in themes: `assets/ime/theme/org.florisboard.themes/`: `floris_day`, `floris_night`, `floris_pure_night`,
  each also `_borderless`.
- Theme editor UI: `app/.../app/settings/theme/` (`ThemeEditorScreen`, `EditRuleDialog`, …).

## Fork additions

- **Force night** — `updateActiveTheme(forceNight: Boolean = false, action)`:
  - `forceNight = true` uses `prefs.theme.nightThemeId` regardless of mode;
  - if theme not night theme (`isNightTheme == false`), falls back to core `floris_night`;
  - host calls it (demo button "Force night" in `demo/.../DemoFlorisImeService.kt`).
  - Gotcha: flag not stored. Any later automatic `updateActiveTheme()` (pref or configuration change)
    runs with `forceNight = false` and reverts to the normal evaluation.
- **Public Snygg internals** — `LocalSnyggTheme`, `ProvideSnyggStyle`, `SnyggTheme.rememberQuery` were
  `internal` upstream, public in fork (`lib/snygg/.../ui/SnyggUi.kt`). Reason: `FlorisImeService`
  and hosts must read resolved style outside Snygg composables.
- **Forced window background** — `FlorisImeService.ImeUi()` queries `window` style, paints it on
  `Column` itself. Code comment calls it "dirty hack" for upstream issue
  florisboard/florisboard#3060 (background normally set in `SnyggSurfaceView`). Default when missing:
  `Color.Black`.
- `ThemeImeView()` hook renders inside that themed background, above keys.
- `SnyggThemeTest` uses plain `lightColorScheme()` / `darkColorScheme()`. Upstream removed yellow schemes
  it used before (fixed in v0.5.2 merge).