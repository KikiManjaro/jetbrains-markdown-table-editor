# Changelog

## [Unreleased]
### Added
- Paste from a spreadsheet (Excel, LibreOffice, Google Sheets): auto-detects TSV or CSV and replaces the grid, preserving existing column alignments
- Copy the current table as CSV to paste back into a spreadsheet
- Pure RFC 4180 clipboard codec (`TableClipboardCodec`) with unit tests

## [1.0.0] - 2026-09-01
### Added
- Initial release — Beautiful Markdown Table Editor
- Visual grid editor with add/remove/move rows & columns
- Per-column alignment (left / center / right)
- Auto-format & normalize tables in-place
- Insert new table dialog
- Smart GFM table detection at caret
- Striped rows, header styling, keyboard navigation
