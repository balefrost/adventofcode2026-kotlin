package org.balefrost.aoc2025.day09

import org.balefrost.aoc2025.Grid2D
import org.balefrost.aoc2025.MutableGrid2D
import org.balefrost.aoc2025.XY
import org.balefrost.aoc2025.mutableGridFromLines
import org.balefrost.aoc2025.readInputLines

val dirToAcceptable = mapOf(
    XY(-1, 0) to setOf('F', 'L', '-', '.'),
    XY(1, 0) to setOf('7', 'J', '-', '.'),
    XY(0, -1) to setOf('F', '7', '|', '.'),
    XY(0, 1) to setOf('L', 'J', '|', '.'),
)

val dirToGuaranteed = dirToAcceptable.mapValues { it.value - setOf('.') }

val dirsToConnector = mapOf(
    setOf(XY(-1, 0), XY(1, 0)) to '-',
    setOf(XY(-1, 0), XY(0, 1)) to '7',
    setOf(XY(-1, 0), XY(0, -1)) to 'J',
    setOf(XY(0, -1), XY(0, 1)) to '|',
    setOf(XY(0, -1), XY(1, 0)) to 'L',
    setOf(XY(0, 1), XY(1, 0)) to 'F',
)

fun fillInKnownShapes(grid: MutableGrid2D<Char>) {
    while (true) {
        var changed = false
        for (pos in grid.positions) {
            if (grid[pos] != '.') {
                continue
            }
            val guaranteedConnections =
                dirToGuaranteed.asSequence().filter { grid[pos + it.key] in it.value }.map { it.key }.toSet()
            var newItem = dirsToConnector[guaranteedConnections]
            if (newItem != null) {
                grid[pos] = newItem
                changed = true
                continue
            }

            val possibleConnections =
                dirToAcceptable.asSequence().filter { grid[pos + it.key] in it.value }.map { it.key }.toSet()
            newItem = dirsToConnector[possibleConnections]
            if (newItem != null) {
                grid[pos] = newItem
                changed = true
                continue
            }

        }
        if (!changed) {
            break
        }
    }
}

val printCosts = mapOf(
    '|' to 2L,
    '-' to 3L,
    'F' to 5L,
    '7' to 7L,
    'L' to 11L,
    'J' to 13L,
)

fun costToPrint(grid: Grid2D<Char>): Long {
    return grid.positions.map { pos ->
        val base = 1 + pos.x * 1000 + pos.y
        base * (printCosts[grid[pos]] ?: 0L)
    }.sum()
}

object Day09Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day09.txt")
        val input = mutableGridFromLines(inputLines, '#')
        fillInKnownShapes(input)
        val result = costToPrint(input)
        println(result)
    }
}

object Day09Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day09.txt")
        val input = mutableGridFromLines(inputLines, '#')
        fillInKnownShapes(input)
        val result = input
        println(result)

    }
}
