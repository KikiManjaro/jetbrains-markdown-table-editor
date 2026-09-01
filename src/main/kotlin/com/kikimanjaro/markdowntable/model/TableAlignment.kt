package com.kikimanjaro.markdowntable.model

enum class TableAlignment(val marker: String, val display: String) {
    LEFT(":--", "Left"),
    CENTER(":--:", "Center"),
    RIGHT("--:", "Right"),
    NONE("---", "None");

    fun toSeparatorCell(width: Int = 3): String = when (this) {
        LEFT -> ":" + "-".repeat(maxOf(2, width - 1))
        CENTER -> ":" + "-".repeat(maxOf(1, width - 2)) + ":"
        RIGHT -> "-".repeat(maxOf(2, width - 1)) + ":"
        NONE -> "-".repeat(maxOf(3, width))
    }

    companion object {
        fun fromSeparator(cell: String): TableAlignment {
            val t = cell.trim()
            val left = t.startsWith(":")
            val right = t.endsWith(":")
            return when {
                left && right -> CENTER
                left -> LEFT
                right -> RIGHT
                else -> NONE
            }
        }
    }
}
