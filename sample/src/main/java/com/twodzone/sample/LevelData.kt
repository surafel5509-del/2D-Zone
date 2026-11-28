package com.twodzone.sample

/**
 * The platformer level, built as a character grid.
 *
 * Tile legend:
 *   '#' grass top, '=' dirt, 'X' stone, '-' one-way plank, '^' spikes
 * Entity legend:
 *   'P' player spawn, 'E' enemy, 'C' coin, 'K' checkpoint, 'G' goal,
 *   'M' horizontal moving platform, 'V' vertical moving platform,
 *   'B' physics crate, 'H' chaser enemy (A* pathfinding hunter)
 */
object LevelData {

    const val ROWS = 20
    const val COLS = 168
    const val CELL = 16

    fun build(): List<String> {
        val g = Array(ROWS) { CharArray(COLS) { '.' } }

        fun fill(x0: Int, x1: Int, y0: Int, y1: Int, c: Char) {
            for (y in y0..y1) {
                for (x in x0..x1) {
                    if (x in 0 until COLS && y in 0 until ROWS) g[y][x] = c
                }
            }
        }

        fun set(x: Int, y: Int, c: Char) {
            if (x in 0 until COLS && y in 0 until ROWS) g[y][x] = c
        }

        /** Ground block: grass surface at row 16, dirt below. */
        fun ground(x0: Int, x1: Int) {
            fill(x0, x1, 16, 16, '#')
            fill(x0, x1, 17, 19, '=')
        }

        /** Raised platform with grass top at [topRow]. */
        fun platform(x0: Int, x1: Int, topRow: Int) {
            fill(x0, x1, topRow, topRow, '#')
            fill(x0, x1, topRow + 1, 19, '=')
        }

        fun coins(vararg xy: Pair<Int, Int>) {
            for ((x, y) in xy) set(x, y, 'C')
        }

        // ---- 0..24 starting area --------------------------------------------
        ground(0, 24)
        set(4, 15, 'P')
        coins(9 to 14, 10 to 14, 11 to 14)
        set(13, 15, 'B')
        set(14, 15, 'B')
        set(18, 15, 'E')
        set(22, 15, 'H')

        // ---- 29..42 second field --------------------------------------------
        ground(29, 42)
        coins(31 to 14, 32 to 14, 40 to 14)
        set(36, 15, 'E')

        // ---- 43..46 gap with horizontal mover --------------------------------
        set(44, 13, 'M')

        // ---- 47..58 spike field with plank bridge ---------------------------
        ground(47, 58)
        set(51, 15, '^')
        set(52, 15, '^')
        fill(50, 53, 13, 13, '-')
        coins(51 to 11, 52 to 11)
        set(56, 15, 'E')

        // ---- 59..74 stone stairs up to a plateau ----------------------------
        fill(59, 59, 15, 15, 'X')
        fill(60, 60, 14, 15, 'X')
        fill(61, 61, 13, 15, 'X')
        fill(62, 62, 12, 15, 'X')
        platform(63, 74, 11)
        coins(66 to 9, 67 to 9, 68 to 9)
        set(70, 10, 'E')
        set(72, 10, 'B')
        set(73, 10, 'B')

        // ---- 75..78 gap with planks ----------------------------------------
        fill(75, 75, 13, 13, '-')
        fill(76, 76, 12, 12, '-')
        fill(77, 77, 13, 13, '-')
        coins(76 to 10)

        // ---- 80..96 checkpoint valley --------------------------------------
        ground(80, 96)
        set(82, 15, 'K')
        set(85, 15, '^')
        set(86, 15, '^')
        fill(85, 87, 13, 13, '-')
        coins(89 to 14, 90 to 14)
        set(91, 15, 'E')

        // ---- 97..100 gap with vertical mover --------------------------------
        set(98, 12, 'V')

        // ---- 101..116 long run with spike field ----------------------------
        ground(101, 116)
        set(104, 15, '^')
        set(105, 15, '^')
        set(106, 15, '^')
        fill(103, 108, 13, 13, '-')
        coins(104 to 11, 105 to 11, 106 to 11)
        set(109, 15, 'B')
        set(110, 15, 'B')
        set(112, 15, 'E')

        // ---- 117..134 floating islands --------------------------------------
        platform(117, 120, 13)
        platform(123, 126, 11)
        platform(129, 132, 13)
        coins(118 to 12, 119 to 12, 124 to 9, 125 to 9, 130 to 12)
        set(125, 10, 'E')

        // ---- 135..144 enemy pair -------------------------------------------
        ground(135, 144)
        set(138, 15, 'E')
        set(134, 15, 'H')
        set(141, 15, 'E')
        coins(137 to 14)

        // ---- 145..167 final ascent to the goal ------------------------------
        fill(145, 145, 15, 15, 'X')
        fill(146, 146, 14, 15, 'X')
        fill(147, 147, 13, 15, 'X')
        fill(148, 148, 12, 15, 'X')
        fill(149, 149, 11, 15, 'X')
        fill(150, 150, 10, 15, 'X')
        platform(151, 167, 9)
        coins(153 to 7, 154 to 7)
        set(157, 8, 'G')

        return g.map { String(it) }
    }
}
