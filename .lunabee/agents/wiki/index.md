# Wiki — Index

Living knowledge base for project. Pages link to each other and to tasks via `[[wikilink]]` syntax (Obsidian-compatible). Keep current via wiki step.

## Pages

- [[architecture]] — modules, how host app embeds library, build and publish
- [[fork-changes]] — what Lunabee fork changed vs upstream FlorisBoard, how to merge upstream releases
- [[ime]] — IME service, key-tap-to-text pipeline, layouts, subtypes, smartbar, clipboard
- [[theming-snygg]] — Snygg stylesheets, ThemeManager, force night
- [[extensions]] — `.flex` packages: keyboard, theme, language pack
- [[settings-prefs]] — jetpref preference model, settings app, nav routes and R8 rules
- [[glossary]] — one word per thing, same in UI, code, tasks, PRs

## How to read

- Page describes domain, decision, or subsystem — the *why* and *shape*, not copy of code.
- Tasks reference wiki pages in `wiki:` frontmatter; wiki pages can link back to tasks.
- Code = structural truth; wiki = human narrative on top — explains what reading source can't tell you.