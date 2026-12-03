# Settings and preferences (jetpref)

Every user-facing option = typed preference in one **jetpref** datastore. Library still ships upstream's
full settings app (`FlorisAppActivity`). Related: [[architecture]], [[ime]], [[theming-snygg]], [[fork-changes]].

## Preference model

- `app/.../app/AppPrefs.kt`:
  - `@Preferences abstract class FlorisPreferenceModel : PreferenceModel()`, datastore name
    `florisboard-app-prefs` (`FlorisPreferenceModel.NAME`);
  - global accessor `val FlorisPreferenceStore = jetprefDataStoreOf(FlorisPreferenceModel::class)`;
  - code reads via `private val prefs by FlorisPreferenceStore`, then `prefs.keyboard.oneHandedMode`.
- Groups = `inner class`es: `clipboard`, `correction`, `devtools`, `dictionary`, `emoji`, `gestures`, `glide`,
  `inputFeedback`, `internal`, `keyboard`, `localization`, `other`, `physicalKeyboard`, `smartbar`, `spelling`,
  `suggestion`, `theme`.
- Entry types: `boolean`, `int`, `enum`, `custom` (with serializer, e.g. subtypes, theme ids), `localTime`, color.
- KSP processor (`jetpref-datastore-model-processor`) generates code from `@Preferences`.
- `override fun migrate(entry)` in `AppPrefs.kt` renames/converts old keys (e.g. quick action arrangement).
  Add migrations there; never rename key silently.
- Read in Compose: `pref.observeAsState()`; in flows: `pref.asFlow()`; one-shot: `pref.get()` /
  `pref.set(v)` (suspend).

## Loading

- `FlorisManager.init()` launches `FlorisPreferenceStore.initAndroid(context, datastoreName = NAME)` on
  `Dispatchers.Default`, then sets `preferenceStoreLoaded = true`.
- Runs only once user unlocked. Before (direct boot) prefs not loaded.
- Accessor `Context.preferenceStoreLoaded()` (fork; upstream read from `FlorisApplication`).
  `FlorisAppActivity` keeps splash screen until `true`. `DevtoolsOverlay` waits too.
- Datastore lives in **host app's** data dir. In oneSafe keyboard settings = host's data.

## jetpref dependency

- Artifacts `dev.patrickgold.jetpref:jetpref-datastore-model`, `-model-processor`, `-datastore-ui`,
  `-material-ui` (`gradle/libs.versions.toml`).
- Fork pins **Lunabee build** `0.3.0-beta02-1.0.0` from `artifactory.lunabee.studio/artifactory/jetpref-local/`.
  Upstream used `-SNAPSHOT` from Sonatype. Introduced in commit "Deps & use Lunabee jetpref" (PR #8).
- Consequence: build needs `artifactory_consumer_username` / `artifactory_consumer_api_key` in Gradle
  properties (`settings.gradle.kts` calls `.get()`, so missing property fails configuration).

## Settings UI

- `app/.../app/FlorisAppActivity.kt`: single activity, splash screen, `AppTheme` (Material 3, `app/apptheme/`).
- Navigation: type-safe Navigation Compose. `app/.../app/Routes.kt` declares `@Serializable` route objects /
  data classes under `Routes.Setup`, `Routes.Settings`, `Routes.Ext`, …
  - each has `@Deeplink("settings/...")`, reachable at `ui://florisboard/<path>` (intent filter in manifest);
  - `AppNavHost(...)` builds graph.
- Screens per area in `app/.../app/settings/<area>/` (about, advanced, clipboard, dictionary, gestures, keyboard,
  localization, media, smartbar, theme, typing), setup wizard in `app/setup/`, extensions in `app/ext/`.
- Preference widgets from `jetpref-datastore-ui` / `jetpref-material-ui`.
- `FlorisImeService.launchSettings()` hides keyboard, starts `FlorisAppActivity`.

## R8 gotcha (fork fix)

- Route data classes take enum args, e.g. `LanguagePackManager(action: LanguagePackManagerScreenAction)`.
  Navigation resolves via `Class.forName(serialName)` and `values()`.
- In minified host enums got renamed, so `NavHost` threw `IllegalArgumentException` building deep links.
- Fix: `app/consumer-rules.pro` (shipped via `consumerProguardFiles`) keeps names and `values()` of
  `enum dev.patrickgold.florisboard.app.**`.
- Guard: `app/src/test/.../app/RoutesConsumerRulesTest.kt` reflects over `Routes`, collects enum serial names,
  fails if keep rule misses one.
- If you add enum route arg outside `dev.patrickgold.florisboard.app.**`, extend rules.
  See [[fork-changes]].