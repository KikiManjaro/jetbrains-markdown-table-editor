# Markdown Table Editor — Beautiful

<p align="center">
  <b>The Markdown table editor JetBrains forgot to ship.</b><br/>
  Edit tables like a spreadsheet, not like ASCII art.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/IntelliJ-2024.2%2B-087CFA?style=flat-square&logo=intellijidea" />
  <img src="https://img.shields.io/badge/Kotlin-2.1-7F52FF?style=flat-square&logo=kotlin" />
  <img src="https://img.shields.io/badge/License-MIT-green?style=flat-square" />
</p>

---

## ✨ Why?

Markdown tables are painful. Pipes, dashes, alignment colons, padding — one edit breaks the whole layout. This plugin gives you a **beautiful visual editor**: a real grid with headers, striped rows, and per-column alignment toggles. Format on save, edit with a click.

## 🎨 Features

| Feature | Description |
|---------|-------------|
| **Visual Grid Editor** | Double-click-like experience: click any table, get a spreadsheet grid |
| **Rows & Columns** | Add / Insert / Remove / Duplicate / Move Up-Down / Left-Right |
| **Alignment** | Per-column Left / Center / Right — live preview with `:` markers |
| **Spreadsheet Clipboard** | Paste from Excel / LibreOffice / Google Sheets (auto-detected TSV or CSV) and copy the table as CSV back to a spreadsheet |
| **Auto-Format** | Normalize existing tables: pad cells, align pipes, fix separators |
| **Insert Table** | `Alt+Insert` → choose rows × cols, headers, alignment — inserts at caret |
| **Smart Detection** | Only activates inside GFM tables; ignores code fences |
| **Beautiful UI** | Header tint, striped rows, rounded dialog, keyboard navigation (Tab, Enter, Arrows) |
| **Safe Edit** | Only the detected table is rewritten; rest of document untouched |

## 🚀 Usage

### Edit existing table
1. Place caret **inside any markdown table**
2. `Alt+Shift+T` → **Edit Markdown Table** (or `Tools → Markdown Table → Edit Table`)
3. Or click the **gutter icon** / intention bulb `Edit table visually`
4. Edit cells, add rows/columns, set alignment → **OK** → table is rewritten, aligned and padded

### Format in place
- `Alt+Shift+F` or `Tools → Markdown Table → Format Table` — normalizes without opening dialog
- Also available as intention: `Normalize table formatting`

### Insert new table
- `Tools → Markdown Table → Insert Table…` (or `Alt+Shift+N`)
- Choose rows/cols, toggle header, pick alignments → inserts GFM table at caret

## ⌨️ Shortcuts

| Action | Shortcut |
|--------|----------|
| Edit Table | `Alt+Shift+T` |
| Format Table | `Alt+Shift+F` |
| Insert Table | `Alt+Shift+N` |

> Shortcuts are configurable in `Settings → Keymap → Markdown Table`.

## 🧩 Example

Before (messy):
```markdown
|name|age|city|
|---|---|---|
|Alice|30|Paris|
|Bob|25|Berlin|
```

After Edit / Format:
```markdown
| name  | age | city   |
| :---- | :--: | -----: |
| Alice |  30  |  Paris |
| Bob   |  25  | Berlin |
```

The editor lets you pick `:--`, `:--:`, `--:` per column visually — no memorizing colons.

## 🛠️ Installation

### From source
```bash
./gradlew buildPlugin   # → build/distributions/*.zip
```
Install via `Settings → Plugins → ⚙️ → Install from Disk…`

### Marketplace (coming soon)
Search **"Markdown Table Editor — Beautiful"** in `Settings → Plugins → Marketplace`.

## 🏗️ Tech

- **IntelliJ Platform Gradle Plugin 2.5.0** · Kotlin 2.1 · JVM 21 · `IC 2024.2`
- Pure PSI-free string parsing — works even without Markdown plugin, with optional integration
- Formatter preserves document, rewrites only the detected table block

## 📂 Project Structure

```
src/main/kotlin/com/kikimanjaro/markdowntable/
  model/      → MarkdownTable, TableAlignment
  parser/     → MarkdownTableParser, MarkdownTableDetector
  formatter/  → MarkdownTableFormatter
  clipboard/  → TableClipboardCodec (CSV/TSV import and export)
  editor/     → TableEditorDialog, TableGridPanel
  action/     → EditTableAction, FormatTableAction, InsertTableAction
  intention/  → TableIntention
```

## 🤝 Contributing

PRs welcome! Run `./gradlew runIde` to launch a sandbox IDE.

## 📄 License

MIT © KikiManjaro
