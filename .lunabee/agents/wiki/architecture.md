# Architecture

LunabeeStudio fork of FlorisBoard (open-source Android keyboard), turned into **Android library** oneSafe6 app embeds as in-app keyboard ("oneSafe K"). Upstream = standalone IME app; fork strips
`<application>`, exposes hooks so host app owns service, UI around keyboard, text sink.
What changed vs upstream + why: [[fork-changes]].

## Modules

From `settings.gradle.kts`:

| Gradle path | Dir | Role |
|---|---|---|
| `:florisboard-library` | `app/` | Keyboard: IME service, managers, settings UI, assets. Namespace still `dev.patrickgold.florisboard`. |
| `:lib:android` | `lib/android` | Android helpers (version checks, settings, clipboard, toast, `AndroidInternalR`). |
| `:lib:color` | `lib/color` | Color palettes / Material You helpers. |
| `:lib:compose` | `lib/compose` | Shared Compose widgets (`Floris*` buttons, cards, app bar, localized resources). |
| `:lib:kotlin` | `lib/kotlin` | Pure Kotlin utils (flows, `GuardedByLock`, collections, io). |
| `:lib:native` | `lib/native` | Rust code built via CMake (`src/main/rust/CMakeLists.txt`), loaded as `fl_native`. |
| `:lib:snygg` | `lib/snygg` | Snygg theming engine, see [[theming-snygg]]. |
| `:demo` | `demo/` | Fork-only sample host app; reference for how oneSafe embeds library. |

`benchmark/` exists but `include(":benchmark")` commented out. All `lib/*` and `app` apply `lunabee-publish`.

## Embedding contract (host app side)

Read `demo/` as executable spec.

1. **Application** implements `FlorisManagerProvider`, builds one `FlorisManager`, then calls
   `florisManager.initialize()` in `onCreate` (`demo/.../FlorisDemoApplication.kt`).
   - `FlorisManager` (`app/.../FlorisManager.kt`) replaces upstream `FlorisApplication`. Holds lazy managers
     (`KeyboardManager`, `EditorInstance`, `ThemeManager`, `SubtypeManager`, `NlpManager`, `ClipboardManager`,
     `ExtensionManager`, `GlideTypingManager`, `CacheManager`).
   - Each manager = constructor `Lazy`, so host can inject subclasses (demo injects
     `InterceptEditorInstance` and `InterceptKeyboardManager`).
   - `Context.keyboardManager()`, `Context.themeManager()`… resolve manager by walking context to a
     `FlorisManagerProvider`, else fall back to a global weak ref.
2. **IME service**: `FlorisImeService` is `abstract`. Host subclasses it, must implement
   `onComposeViewTouchEvent(MotionEvent?)`, may override:
   - `AboveImeView(ImeUi)` — wrap keyboard with host UI (demo puts text fields above keyboard).
   - `ThemeImeView()` — content drawn above keys, inside themed background.
   - `calculateTouchableTopY(...)` — touchable inset; demo returns `0` so whole window takes touches.
3. **Manifest**: host removes library service (`tools:node="remove"` on
   `dev.patrickgold.florisboard.FlorisImeService`), declares its subclass with `@xml/floris_method`.
   Host also provides `<application>` attributes (icon, theme, backup rules `@xml/floris_backup_rules`).
4. **String override**: host overrides `florisboard__service_classname` with its service class name.
   `lib/util/InputMethodUtils.kt` uses it to tell if keyboard enabled/selected.
5. Text routing: host can subclass `EditorInstance` (`open`, with `open` `deleteBackwards`, `performEnterAction`)
   to divert typed text into own fields instead of `InputConnection`. See [[ime]].
6. Theme: `ThemeManager.updateActiveTheme(forceNight = true)` forces night theme. See [[theming-snygg]].

Library still ships upstream settings activity (`FlorisAppActivity`, deep link `ui://florisboard/`),
spell checker service, clipboard providers, crash dialog. See [[settings-prefs]].

## Runtime shape

```
Host Application (FlorisManagerProvider) ── FlorisManager ── managers (lazy, injectable)
Host IME service (extends FlorisImeService)
  └─ ComposeInputView ─ AboveImeView { SnyggBox(window) ─ ThemeImeView ─ Text | Media | Clipboard layout }
```

`FlorisManager.initialize()` installs `Flog`, optional `CrashUtility`, emoji compat, then (once user
unlocked) loads jetpref datastore (`preferenceStoreLoaded` flow), indexes extensions, clipboard,
dictionaries. Before unlock only inits extensions, waits for `ACTION_USER_UNLOCKED` (direct boot).

## Build

- SDK levels in `gradle.properties`: `projectMinSdk=26`, `projectCompileSdk=36`, `projectTargetSdk=36`
  (target only used by `:demo`). `projectVersionName` there = upstream's, not published version.
- JVM 17 everywhere (upstream libs used 11). Kotlin 2.2.20, AGP 8.13.0 (`gradle/libs.versions.toml`).
- NDK / CMake / Rust toolchain in `gradle/tools.versions.toml` (NDK `29.0.13846066`).
- `buildSrc` puts AGP + Kotlin plugin on classpath, so modules apply plugins with
  `id(libs.plugins.x.get().pluginId)` instead of `alias(...)`.
- Settings resolution needs `artifactory_consumer_username` / `artifactory_consumer_api_key` Gradle properties:
  jetpref comes from Lunabee Artifactory `jetpref-local` ([[settings-prefs]]).
- `app/consumer-rules.pro` ships R8 rules to host; guarded by `RoutesConsumerRulesTest` ([[fork-changes]]).

## Publish

`buildSrc/src/main/kotlin/lunabee-publish.gradle.kts` + `MavenPublicationExt.kt`:

- Group `studio.lunabee.florisboard`, artifactId = Gradle project name (`florisboard-library`, `snygg`, …).
- Version = `Versions.fullVersion` = `<florisVersion>-<lunabeeVersion>` (`buildSrc/.../Versions.kt`),
  e.g. `0.5.2-1.0.8`.
- Repo: `https://artifactory.lunabee.studio/artifactory/florisboard-library-local/`, creds
  `artifactory_deployer_release_username` / `artifactory_deployer_release_api_key`.
- Task `publish<Name>PublicationToMavenRepository` depends on `assembleRelease`, uploads release AAR +
  sources/javadoc jars; POM lists `api` and `implementation` deps.

## Subsystem pages

- [[ime]] — service, input pipeline, layouts, subtypes, smartbar, clipboard
- [[theming-snygg]] — Snygg stylesheets, theme manager, force night
- [[extensions]] — `.flex` packages: keyboard, theme, language pack
- [[settings-prefs]] — jetpref model, settings UI, navigation
- [[fork-changes]] — fork delta and upstream merge procedure