# Fork changes vs upstream FlorisBoard

What LunabeeStudio changed on top of upstream `florisboard/florisboard`, why, how upstream releases merged. Upstream base today: **v0.5.2** (commit `2e820602`, "Release v0.5.2"). List full fork delta:
`git diff 2e820602 library`. Related: [[architecture]], [[ime]], [[theming-snygg]], [[settings-prefs]].

## Principle

Keep diff small, mechanical so upstream merges stay cheap. Fork:

- **does not** rename packages (`dev.patrickgold.florisboard`, `org.florisboard.lib.*`) or asset ids;
- turns app into library;
- opens few classes;
- adds Compose/touch hooks for host (oneSafe6).

Put new host behavior in host or `:demo` module, not upstream files.

## Library-ization (commit `a93a06f7` "Librairize Florisboard")

| Change | Where | Why |
|---|---|---|
| `:app` becomes `:florisboard-library` (AGP library, dir still `app/`) | `settings.gradle.kts`, `app/build.gradle.kts` | Publish as AAR for oneSafe. |
| `FlorisApplication` replaced by `FlorisManager` + `FlorisManagerProvider` | `app/.../FlorisManager.kt` | Host owns `Application`; managers become injectable lazies. |
| `<application>` attributes removed from library manifest | `app/src/main/AndroidManifest.xml` | Host sets name, icon, theme, backup. |
| XML resources prefixed `floris_` (`floris_method`, `floris_spellchecker`, `floris_file_paths`, `floris_backup_rules`) | `res/xml*/` | Avoid clash with host resources. |
| `FlorisImeService` made `abstract` + hooks | `FlorisImeService.kt` | Host subclasses it. |
| `KeyboardManager`, `EditorInstance` `open`; `deleteBackwards`, `performEnterAction` `open` | `ime/keyboard`, `ime/editor` | Host intercepts input (oneSafe types into own fields). |
| `FlorisSpellCheckerService`, `ClipboardMediaProvider` `open` | | Host can subclass / redeclare. |
| `InputMethodUtils` uses `context.packageName` and string `florisboard__service_classname` | `lib/util/InputMethodUtils.kt`, `res/values/strings_dont_translate.xml` | Library `BuildConfig.APPLICATION_ID` is upstream id. Host service class differs. |
| `:demo` app | `demo/` | Reference host: subclass service, intercepting editor, Compose text fields above keyboard. |
| `buildSrc` with `lunabee-publish` + `Versions` | `buildSrc/` | Publish every module to Lunabee Artifactory. |

## Host hooks in `FlorisImeService`

- `AboveImeView(ImeUi)` — wrap/replace keyboard UI with host content.
- `ThemeImeView()` — host content inside themed background, above keys.
- `calculateTouchableTopY(visibleTopY, needAdditionalOverlay)` — touchable inset.
- `abstract onComposeViewTouchEvent(ev)` — every touch on input `ComposeView`, called after dispatch
  (originally fork PR #6).

## Behavior changes

- **Force night** — `ThemeManager.updateActiveTheme(forceNight = true)`, fallback to `floris_night` when
  night pref points to day theme (originally PR #3). Details: [[theming-snygg]].
- **Force IME type** (PR #4) — `performEnterAction` made `open`, so host controls enter action.
- **Insets** — `safeDrawingPadding()` replaced by bottom-only `WindowInsets.safeDrawing` padding. Commits:
  "remove safeDrawingPadding", "Fix extra padding on top of keyboard", "Fix do not draw behind nav bar in API pre-30" (#7).
- **Background** — window style background painted explicitly ("Fix transparent background"; workaround for
  upstream issue #3060). Snygg `LocalSnyggTheme` / `ProvideSnyggStyle` / `rememberQuery` made public for this.
- `FlorisImeTheme` gets `android:windowIsFloating=false`.
- `onGloballyPositioned` → `onSizeChanged` for input view size.
- Clipboard popup timestamp wrapped in `SDK_INT >= O` check.
- **Branding** — `app_name` = `oneSafe K` in every locale ("rename florisboard settings"). Fallback name in
  `lib/compose/.../Resources.kt` too.
- **R8** — `app/consumer-rules.pro` keeps enum names for type-safe nav routes + `RoutesConsumerRulesTest`
  (PR #10). See [[settings-prefs]].
- **Copy to clipboard** — `FlorisCopyToClipboardActivity` decodes shared image before setting clip; unreadable
  URI (`IOException`, `SecurityException`) shows unknown error instead of crashing in `onCreate`
  (`copySharedImage` + `SharedImageTest`).

## Build changes

- JVM 17 in all modules (upstream libs: 11). minSdk kept 26 ("Update ndk, revert to minSDK 26").
- NDK `29.0.13846066`, CMake `4.1.0`. AGP / Room bumped ahead of upstream.
- jetpref = Lunabee build `0.3.0-beta02-1.0.0` from Artifactory `jetpref-local` (needs consumer creds).
- Plugins applied with `id(libs.plugins.x.get().pluginId)` because `buildSrc` brings AGP/Kotlin onto classpath.
- `:benchmark` not included.
- Repo tooling: `.lunabee/board/` (Plane board, `AGENTS.md`), `.claude/settings.json`, `CODEOWNERS`,
  PR template with Ticket / Acceptance criteria / Status sections.

## History of the fork

- Early fork PRs made 2023 on older history: #3 force dark, #4 force IME type, #5 deps,
  #6 `onComposeViewTouchEvent`. **Not** ancestors of `library`. Content folded into
  `a93a06f7`, rebased onto upstream v0.4.0-beta02 (committed 2024-04-24).
- Upstream merges on `library` (first-parent):
  - `orig_master` (2024-09);
  - `release/0.4` (2024-09);
  - tag `v0.4.5` (2025-01);
  - `main` twice (2025-08, ~v0.5.0);
  - `lunabee-main` → v0.5.1 (PR #8, 2025-10);
  - upstream `v0.5.2` (PR #9, ticket OS6-93, 2026-11).

## How to merge a new upstream release

No `upstream` remote. `origin/main` mirrors upstream (currently v0.5.1 `ab49fc5f`). v0.5.2 merged
from upstream release commit directly.

1. Fetch upstream (`git fetch https://github.com/florisboard/florisboard <tag>` or update `origin/main`).
2. Branch from `library` (`feature/OS6-<n>-upstream-vX.Y.Z`). Merge release commit with real merge
   commit (keep upstream history, no squash).
3. Expect conflicts in fork-touched files. Last merges hit:
   - `app/build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`,
     `lib/*/build.gradle.kts`, gradle wrapper;
   - `FlorisImeService.kt`, `FlorisManager.kt`, `FlorisSpellCheckerService.kt`, `KeyboardManager.kt`,
     `EditorInstance.kt`, `ThemeManager.kt`, `InputMethodUtils.kt`, `ClipboardInputLayout.kt`,
     `ComputingEvaluator.kt`, `res/values/themes.xml`.
   Re-apply each fork row above; check upstream equivalent of `FlorisApplication` changes, port them into
   `FlorisManager`.
4. Keep plugin `id(...)` style, JVM 17, `lunabee-publish` plugin and `version/description/group` blocks in every module.
5. Bump `buildSrc/src/main/kotlin/Versions.kt`: `florisVersion` = upstream version. Increment `lunabeeVersion`;
   never reset (0.5.0-1.0.5, 0.5.1-1.0.6, 0.5.2-1.0.7, then 1.0.8 for PR #10, 1.0.9 for copy to clipboard fix). Bump on every published fix too.
6. Fix fallout (v0.5.2 needed: `providers.exec` for git hash since Gradle 9.2 removed `exec`;
   `SnyggThemeTest` color schemes).
7. Build `:demo`, run unit tests (incl. `RoutesConsumerRulesTest`). Check in demo: hooks, force night,
   intercepting text fields, insets/background.
8. PR into `library`. Publish, then bump dependency in oneSafe6.