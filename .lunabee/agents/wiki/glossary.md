# Glossary

One word per thing, same word everywhere: UI, code, tasks, PRs, wiki. For whole team — agents read it too.

## Rules

- **One thing, one term.** Thing listed → use its term. Never a word from its `Never` column.
- **Code** = its name in source. New type, file or variable for it → that name. Existing code named otherwise → not renamed unasked.
- **Means** = one line, ≤ 12 words. More → link a wiki page.
- **New thing** → add a row. Agents propose rows, write them only on a yes.
- Short list: what users see or team argues about. Not a dictionary.

## Concepts

Product objects and notions users see: entities, states, roles, plans.

| Term | Never | Code | Means |
|---|---|---|---|
| Keyboard | IME app, board | `FlorisImeService` | On-screen input method the host app subclasses and shows |
| Host app | client app, consumer | `FlorisManagerProvider` | App embedding the library: oneSafe6, or `:demo` |
| Floris manager | application, app singleton | `FlorisManager` | Holds all keyboard managers; built by the host Application |
| Editor instance | input connection, text sink | `EditorInstance` | Writes typed text into the focused field; host can override |
| Keyboard mode | layout type, page | `KeyboardMode` | Active key set: characters, symbols, numeric, phone |
| Layout | keymap | `LayoutManager` | Key arrangement JSON for one layout type, from an extension |
| Subtype | language, locale | `Subtype` | Locale plus its layouts, composer, currency set, popups, NLP |
| Composer | input method, transliterator | `Composer` | Script-specific text transformer: Hangul, Kana, rule-based |
| Extension | plugin, addon | `Extension` | `.flex` zip with `extension.json`: keyboard, theme or language pack |
| Theme | skin | `ThemeExtensionComponent` | Named day or night Snygg stylesheet inside a theme extension |
| Stylesheet | CSS, style file | `SnyggStylesheet` | Snygg JSON rules that style keyboard elements by name |
| Force night | dark mode, force dark | `updateActiveTheme(forceNight = true)` | Fork switch forcing a night theme whatever the theme mode |
| Smartbar | toolbar, suggestion bar | `Smartbar` | Row above keys: suggestions, quick actions, autofill chips |
| Quick action | shortcut | `QuickAction` | Smartbar button that triggers a keyboard action |
| Clipboard history | clipboard, pasteboard | `ClipboardManager` | Stored copied items, shown in the keyboard's clipboard mode |
<!-- | Inbox | Mailbox, Messages | `Inbox` | received mail, not archived, all accounts | -->

