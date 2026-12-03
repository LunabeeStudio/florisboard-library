# IME — input method service and text pipeline

How key tap becomes text. Mostly upstream FlorisBoard code; fork hooks flagged. Host-side wiring:
[[architecture]]. Fork rationale: [[fork-changes]].

## Service

`app/.../FlorisImeService.kt` — `abstract class FlorisImeService : LifecycleInputMethodService()`.

- Lifecycle-aware IME so Compose and flows run in input window.
- `onCreateInputView()` returns `ComposeInputView`. Also adds `FlorisBottomSheetHostUiView` to
  window content for bottom sheets.
- `onStartInput` / `onStartInputView` / `onUpdateSelection` / `onFinishInput*` forward to `EditorInstance`
  (`handleStartInput`, `handleSelectionUpdate`, …).
- `onComputeInsets` sets touchable region. Top computed by `calculateTouchableTopY` (fork hook,
  overridable).
- Static helpers on companion, via global `WeakReference` to live service: `launchSettings()`,
  `showUi()`, `hideUi()`, `switchToPrevInputMethod()`, `switchToNextInputMethod()`, `switchToVoiceInputMethod()`,
  `currentInputConnection()`, `inputFeedbackController()`.
- IME window theme `FlorisImeTheme` (`res/values/themes.xml`). Fork adds `windowIsFloating=false`.

### Compose tree (`ImeUi()`)

```
AboveImeView {                       // fork hook, host may wrap/hide
  SnyggBox("window") {               // themed background (+ SnyggSurfaceView on API 30+)
    Column(background = window style) {   // fork: forced background, upstream issue #3060
      ThemeImeView()                 // fork hook
      Row(bottom padding = safeDrawing bottom + bottomOffset pref) {
        [OneHandedPanel] Box { TEXT -> TextInputLayout | MEDIA -> MediaInputLayout | CLIPBOARD -> ClipboardInputLayout } [OneHandedPanel]
}}}}
```

`ImeUiMode` (`ime/ImeUiMode.kt`): `TEXT`, `MEDIA`, `CLIPBOARD`. Window's `ComposeView.dispatchTouchEvent`
calls `onComposeViewTouchEvent(ev)` after normal dispatch (fork hook, abstract).

## Managers (all owned by `FlorisManager`)

| Manager | File | Job |
|---|---|---|
| `KeyboardManager` | `ime/keyboard/KeyboardManager.kt` | Central brain. Holds `activeState` (`KeyboardState`), `LayoutManager`, `InputEventDispatcher`; implements `InputKeyEventReceiver`. `open` in fork. |
| `EditorInstance` | `ime/editor/EditorInstance.kt` | Wraps target app's `InputConnection`: commit text/char, delete, enter action, composing region, auto/phantom space. `open` in fork. |
| `SubtypeManager` | `ime/core/SubtypeManager.kt` | Active subtype + language switching. |
| `NlpManager` | `ime/nlp/NlpManager.kt` | Suggestions/spelling. Providers: `LatinLanguageProvider`, `HanShapeBasedLanguageProvider`. |
| `GlideTypingManager` | `ime/text/gestures/` | Swipe/glide typing classifier. |
| `ClipboardManager` | `ime/clipboard/ClipboardManager.kt` | Clipboard history, syncs with system clipboard. |
| `ThemeManager` | `ime/theme/ThemeManager.kt` | Active Snygg theme, see [[theming-snygg]]. |
| `ExtensionManager` | `lib/ext/ExtensionManager.kt` | Indexes `.flex` extensions, see [[extensions]]. |

## Key tap to text

1. `TextKeyboardLayout` (`ime/text/keyboard/TextKeyboardLayout.kt`) tracks pointers, calls
   `keyboardManager.inputEventDispatcher.sendDown / sendDownUp / sendCancel(keyData)`.
2. `InputEventDispatcher` (`ime/input/InputEventDispatcher.kt`) handles repeat, consecutive, multi-touch timing,
   then calls `InputKeyEventReceiver.onInputKeyDown/Up/Repeat/Cancel`.
3. `KeyboardManager.onInputKeyUp(data)` switches on `KeyCode`: shift/caps, mode switch, space, enter, delete,
   IME picker, subtype picker, clipboard/media mode, or char commit with NLP auto-commit.
4. `EditorInstance.commitText` / `commitChar` / `deleteBackwards` / `performEnterAction` write to
   `InputConnection` from `FlorisImeService.currentInputConnection()`.
5. Host interception point: subclass `EditorInstance`, override these methods. Demo
   `InterceptEditorInstance` routes text to in-keyboard Compose `TextField` or blocks input
   (`demo/.../KeyboardTextFieldModifier.kt`).

Other input paths: `QuickAction` (smartbar), emoji palette (`ime/media/emoji`), glide gestures also go through
`inputEventDispatcher`.

## Layouts and subtypes

- **Subtype** (`ime/core/Subtype.kt`): primary + secondary locales, NLP providers, composer, currency set,
  punctuation rule, popup mapping, `SubtypeLayoutMap` (one layout per `LayoutType`). Default `en-US`.
- **Layouts** live in keyboard extensions (`assets/ime/keyboard/org.florisboard.layouts/layouts/<type>/`:
  `characters`, `charactersMod`, `symbols`, `symbols2`, `numeric`, `numericAdvanced`, `numericRow`, `phone`,
  `phone2`, …).
- `LayoutManager.computeKeyboardAsync` (`ime/keyboard/LayoutManager.kt`) merges main + modifier + extension
  layouts for current `KeyboardMode` and subtype, with popup mappings. Results cached in `TextKeyboardCache`.
- `KeyboardMode` (`ime/keyboard/KeyboardMode.kt`): `CHARACTERS`, `EDITING`, `SYMBOLS`, `SYMBOLS2`, `NUMERIC`,
  `NUMERIC_ADVANCED`, `PHONE`, `PHONE2`, `SMARTBAR_*`… Chosen from editor's input type.
- `ComputingEvaluator` resolves dynamic key labels/visibility against current state.
- **Composer** (`ime/text/composing/`): transforms typed text per script (`Appender`, `HangulUnicode`,
  `KanaUnicode`, `WithRules`).

## Surrounding UI

- **Smartbar** (`ime/smartbar/`): row above keys. Shows candidates (`CandidatesRow`), quick actions
  (`quickaction/`), inline autofill chips (`InlineSuggestionsUi`, API 30+).
- **Popups** (`ime/popup/`): long-press variants from popup mappings.
- **Media** (`ime/media/`): emoji palette (+ emoji suggestions), emoticons.
- **Clipboard** (`ime/clipboard/`): history UI `ClipboardInputLayout`, Room DBs
  `ClipboardHistoryDatabase` (v4), `ClipboardFilesDatabase` (v2). Schemas in `app/schemas/`.
  `ClipboardMediaProvider` is `open` in fork.
- **One-handed mode** (`ime/onehanded/`), **landscape extract UI** (`ime/landscapeinput/`),
  **input feedback** (haptic/audio, `ime/input/InputFeedbackController.kt`).
- **Spell checker**: `FlorisSpellCheckerService` (system spell-check service, `open` in fork).
- **Dictionaries**: `ime/dictionary/` (user dictionary Room DB `FlorisUserDictionaryDatabase`).