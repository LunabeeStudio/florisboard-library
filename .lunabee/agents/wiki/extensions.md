# Extensions — `.flex` packages

Most keyboard data not in code. Layouts, themes, composers, currency sets, popup mappings, language packs
ship as **extensions**. Extension = zip (`.flex`) with `extension.json` manifest. Upstream
FlorisBoard; fork not change model. Related: [[ime]] (layouts, subtypes), [[theming-snygg]]
(themes), [[architecture]].

## Model

- `Extension` (`app/.../lib/ext/Extension.kt`): polymorphic, serialized with discriminator `"$"`
  (`ExtensionJsonConfig` in `lib/ext/ExtensionManager.kt`). Fields: `meta` (`ExtensionMeta`: id, version,
  title, maintainers, license), `dependencies`, `components()`.
- Three types:

| `$` value | Class | Contents |
|---|---|---|
| `ime.extension.keyboard` | `KeyboardExtension` (`ime/keyboard/KeyboardExtension.kt`) | `layouts` (by layout type), `popupMappings`, `composers`, `currencySets`, `punctuationRules`, `subtypePresets` |
| `ime.extension.theme` | `ThemeExtension` (`ime/theme/ThemeExtension.kt`) | `themes` (id, label, `isNight`, stylesheet) |
| `ime.extension.languagepack` | `LanguagePackExtension` (`ime/nlp/LanguagePackExtension.kt`) | NLP data packs |

- Component addressed by `ExtensionComponentName(extensionId, componentId)`, written
  `org.florisboard.layouts:qwerty`. Core helpers: `extCoreTheme("floris_night")`, `extCoreComposer(...)`,
  `extCorePunctuationRule(...)`, ….
- Constants (`lib/ext/ExtensionDefaults.kt`): file extension `flex`, manifest `extension.json`.

## Where they come from

`ExtensionManager` keeps one `ExtensionIndex` (`LiveData<List<T>>`) per type:

| Type | Relative path | Built-in assets (`app/src/main/assets/`) |
|---|---|---|
| keyboard | `ime/keyboard` | `org.florisboard.layouts`, `.composers`, `.currencysets`, `.localization` |
| theme | `ime/theme` | `org.florisboard.themes` (+ `org.florisboard.themes.my`) |
| languagepack | `ime/languagepack` | `org.florisboard.languagepack`, `org.florisboard.hanshapebasedbasicpack` |

- **Static** extensions indexed from APK assets. **Internal** (user-imported) live under app
  internal files dir, same relative path.
- `FileObserver` on internal dir triggers re-index on write/delete/move.
- `FlorisRef` (`lib/io/FlorisRef.kt`) = URI scheme for these locations: `florisboard://` with
  `assets`, `internal`, `cache`, `app` authorities.
- `import(ext)` zips working dir into `internal/<group>/<id>.flex`. `export(ext, uri)` zips to user URI.
  `delete` allowed only for internal extensions (`canDelete`).
- `Extension.load()` unzips into `cacheDir/<id>` as working dir. `unload()` drops it.

## Consumers

- `KeyboardManager` builds `KeyboardManagerResources` from keyboard extensions: layouts, popup mappings,
  punctuation rules, subtype presets, composers, currency sets. See [[ime]].
- `ThemeManager` indexes theme components. See [[theming-snygg]].
- `NlpManager` / providers read language packs.
- `ExtensionManager.init()` runs in `FlorisManager.initialize()`, even before user unlock (direct boot).

## Settings UI

`app/.../app/ext/` screens: list, view, import (intent filter `application/vnd.florisboard.extension+zip` on
`FlorisAppActivity`), export, edit. `AddonBox` links to addons store `BuildConfig.FLADDONS_STORE_URL`
(`beta.addons.florisboard.org`, set in `app/build.gradle.kts`). In oneSafe link points to upstream store,
not Lunabee one.

## Notes for this fork

- Asset ids and package names stay `org.florisboard.*` / `dev.patrickgold.florisboard.*`. Renaming would
  break every upstream merge ([[fork-changes]]).
- Ids serialized into prefs (subtypes, day/night theme ids, see [[settings-prefs]]). Changing id
  orphans user settings.