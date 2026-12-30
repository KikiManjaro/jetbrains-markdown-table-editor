package com.kikimanjaro.markdowntable.clipboard

import com.kikimanjaro.markdowntable.model.MarkdownTable
import com.kikimanjaro.markdowntable.model.TableAlignment
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class TableClipboardCodecTest {

    @Test
    fun `detectSeparator prefers tab`() {
        assertEquals('\t', TableClipboardCodec.detectSeparator("a\tb\tc"))
    }

    @Test
    fun `detectSeparator prefers semicolon when no tab`() {
        assertEquals(';', TableClipboardCodec.detectSeparator("a;b;c"))
    }

    @Test
    fun `detectSeparator falls back to comma`() {
        assertEquals(',', TableClipboardCodec.detectSeparator("a,b,c"))
    }

    @Test
    fun `parse simple TSV`() {
        val cells = TableClipboardCodec.parse("name\tage\nAlice\t30\nBob\t25")
        assertEquals(
            listOf(
                listOf("name", "age"),
                listOf("Alice", "30"),
                listOf("Bob", "25")
            ),
            cells
        )
    }

    @Test
    fun `parse simple CSV`() {
        val cells = TableClipboardCodec.parse("name,age,city\nAlice,30,Paris")
        assertEquals(
            listOf(
                listOf("name", "age", "city"),
                listOf("Alice", "30", "Paris")
            ),
            cells
        )
    }

    @Test
    fun `parse quoted field containing separator`() {
        val cells = TableClipboardCodec.parse("name,note\nAlice,\"Paris, France\"")
        assertEquals(listOf(listOf("name", "note"), listOf("Alice", "Paris, France")), cells)
    }

    @Test
    fun `parse quoted field with doubled quotes`() {
        val cells = TableClipboardCodec.parse("name,note\nBob,\"say \"\"hi\"\"\"")
        assertEquals(listOf(listOf("name", "note"), listOf("Bob", "say \"hi\"")), cells)
    }

    @Test
    fun `parse quoted field containing newline`() {
        val cells = TableClipboardCodec.parse("a,\"line1\nline2\",c\r\n1,2,3")
        assertEquals(
            listOf(
                listOf("a", "line1\nline2", "c"),
                listOf("1", "2", "3")
            ),
            cells
        )
    }

    @Test
    fun `parse handles CRLF and CR line endings`() {
        assertEquals(
            listOf(listOf("a", "b"), listOf("c", "d")),
            TableClipboardCodec.parse("a,b\r\nc,d\r\n")
        )
        assertEquals(
            listOf(listOf("a", "b"), listOf("c", "d")),
            TableClipboardCodec.parse("a,b\rc,d")
        )
    }

    @Test
    fun `parse ignores trailing empty lines`() {
        assertEquals(
            listOf(listOf("a", "b"), listOf("c", "d")),
            TableClipboardCodec.parse("a\tb\nc\td\n\n\n")
        )
    }

    @Test
    fun `parse keeps irregular column counts as-is`() {
        val cells = TableClipboardCodec.parse("a,b,c\n1,2\n3,4,5,6")
        assertEquals(
            listOf(
                listOf("a", "b", "c"),
                listOf("1", "2"),
                listOf("3", "4", "5", "6")
            ),
            cells
        )
    }

    @Test
    fun `parse empty input returns empty list`() {
        assertTrue(TableClipboardCodec.parse("").isEmpty())
    }

    @Test
    fun `formatCsv does not quote when unnecessary`() {
        val table = MarkdownTable(
            headers = listOf("name", "age"),
            alignments = listOf(TableAlignment.NONE, TableAlignment.NONE),
            rows = listOf(listOf("Alice", "30"), listOf("Bob Smith", "25"))
        )
        assertEquals("name,age\nAlice,30\nBob Smith,25", TableClipboardCodec.formatCsv(table))
    }

    @Test
    fun `formatCsv quotes only when needed`() {
        val table = MarkdownTable(
            headers = listOf("name", "note"),
            alignments = listOf(TableAlignment.LEFT, TableAlignment.NONE),
            rows = listOf(
                listOf("Alice", "a,b"),
                listOf("Bob", "say \"hi\""),
                listOf("Carol", "line1\nline2"),
                listOf("Dan", " padded "),
                listOf("Eve", "plain word")
            )
        )
        assertEquals(
            "name,note\n" +
                "Alice,\"a,b\"\n" +
                "Bob,\"say \"\"hi\"\"\"\n" +
                "Carol,\"line1\nline2\"\n" +
                "Dan,\" padded \"\n" +
                "Eve,plain word",
            TableClipboardCodec.formatCsv(table)
        )
    }

    @Test
    fun `formatTsv uses tabs and quotes cells containing tabs`() {
        val table = MarkdownTable(
            headers = listOf("name", "note"),
            alignments = listOf(TableAlignment.NONE, TableAlignment.NONE),
            rows = listOf(
                listOf("Alice", "left\tright"),
                listOf("Bob", "plain")
            )
        )
        assertEquals("name\tnote\nAlice\t\"left\tright\"\nBob\tplain", TableClipboardCodec.formatTsv(table))
    }

    @Test
    fun `formatCsv with semicolon separator quotes fields containing semicolons`() {
        val table = MarkdownTable(
            headers = listOf("a", "b"),
            alignments = listOf(TableAlignment.NONE, TableAlignment.NONE),
            rows = listOf(listOf("x;y", "z"))
        )
        assertEquals("a;b\n\"x;y\";z", TableClipboardCodec.formatCsv(table, ';'))
    }

    @Test
    fun `formatCsv omits header row when hasHeader is false`() {
        val table = MarkdownTable(
            headers = emptyList(),
            alignments = listOf(TableAlignment.NONE, TableAlignment.NONE),
            rows = listOf(listOf("1", "2")),
            hasHeader = false
        )
        assertEquals("1,2", TableClipboardCodec.formatCsv(table))
    }

    @Test
    fun `roundtrip CSV preserves table`() {
        val table = MarkdownTable(
            headers = listOf("name", "age", "city"),
            alignments = listOf(TableAlignment.LEFT, TableAlignment.CENTER, TableAlignment.NONE),
            rows = listOf(
                listOf("Alice", "30", "Paris"),
                listOf("Bob", "25", "Berlin")
            )
        )
        val parsed = TableClipboardCodec.parse(TableClipboardCodec.formatCsv(table))
        assertEquals(table.normalized(), TableClipboardCodec.fromCells(parsed, table))
    }

    @Test
    fun `roundtrip CSV preserves separators quotes newlines and spaces`() {
        val table = MarkdownTable(
            headers = listOf("name", "note"),
            alignments = listOf(TableAlignment.RIGHT, TableAlignment.LEFT),
            rows = listOf(
                listOf("Alice", "a,b"),
                listOf("Bob", "say \"hi\""),
                listOf("Carol", "line1\nline2"),
                listOf("Dan", " padded ")
            )
        )
        val csv = TableClipboardCodec.formatCsv(table)
        val parsed = TableClipboardCodec.parse(csv)
        assertEquals(table, TableClipboardCodec.fromCells(parsed, table))
    }

    @Test
    fun `roundtrip TSV preserves table`() {
        val table = MarkdownTable(
            headers = listOf("name", "note"),
            alignments = listOf(TableAlignment.CENTER, TableAlignment.NONE),
            rows = listOf(
                listOf("Alice", "left\tright"),
                listOf("Bob", "plain")
            )
        )
        val parsed = TableClipboardCodec.parse(TableClipboardCodec.formatTsv(table))
        assertEquals(table, TableClipboardCodec.fromCells(parsed, table))
    }

    @Test
    fun `fromCells preserves existing alignments and completes with NONE`() {
        val existing = MarkdownTable(
            headers = listOf("a", "b"),
            alignments = listOf(TableAlignment.LEFT, TableAlignment.RIGHT),
            rows = listOf(listOf("1", "2"))
        )
        val cells = listOf(
            listOf("h1", "h2", "h3"),
            listOf("x", "y", "z")
        )
        val result = TableClipboardCodec.fromCells(cells, existing)
        assertEquals(listOf("h1", "h2", "h3"), result.headers)
        assertEquals(listOf(listOf("x", "y", "z")), result.rows)
        assertEquals(
            listOf(TableAlignment.LEFT, TableAlignment.RIGHT, TableAlignment.NONE),
            result.alignments
        )
    }

    @Test
    fun `fromCells without existing uses NONE alignments and normalizes`() {
        val cells = listOf(
            listOf("h1", "h2", "h3"),
            listOf("x"),
            listOf("1", "2")
        )
        val result = TableClipboardCodec.fromCells(cells)
        assertTrue(result.hasHeader)
        assertEquals(listOf("h1", "h2", "h3"), result.headers)
        assertEquals(listOf(listOf("x", "", ""), listOf("1", "2", "")), result.rows)
        assertEquals(listOf(TableAlignment.NONE, TableAlignment.NONE, TableAlignment.NONE), result.alignments)
    }

    @Test
    fun `fromCells honors existing table without header`() {
        val existing = MarkdownTable(
            headers = emptyList(),
            alignments = listOf(TableAlignment.CENTER),
            rows = listOf(listOf("old")),
            hasHeader = false
        )
        val result = TableClipboardCodec.fromCells(listOf(listOf("a", "b"), listOf("c", "d")), existing)
        assertEquals(false, result.hasHeader)
        assertEquals(listOf(listOf("a", "b"), listOf("c", "d")), result.rows)
        assertEquals(listOf(TableAlignment.CENTER, TableAlignment.NONE), result.alignments)
    }
}
