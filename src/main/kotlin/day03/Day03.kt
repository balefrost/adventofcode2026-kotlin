package org.balefrost.aoc2025.day03

import org.balefrost.aoc2025.Grid2D
import org.balefrost.aoc2025.XY
import org.balefrost.aoc2025.gridFromLines
import org.balefrost.aoc2025.readInputLines

data class Polygon(val ps: List<XY>) {
    constructor(vararg ps: XY) : this(ps.toList())
}

fun alignedSquares(grid: Grid2D<Char>): Sequence<Polygon> = sequence {
    for (p1 in grid.positions) {
        if (grid[p1] != '#') {
            continue
        }
        for (x2 in p1.x + 1 ..< grid.dims.w) {
            val p2 = XY(x2, p1.y)
            if (grid[p2] != '#') {
                continue
            }
            val y2 = p1.y + (x2 - p1.x)
            val p3 = XY(x2, y2)
            if (grid[p3] != '#') {
                continue
            }
            val p4 = XY(p1.x, y2)
            if (grid[p4] != '#') {
                continue
            }
            yield(Polygon(p1, p2, p3, p4))
        }
    }
}

fun allSquares(grid: Grid2D<Char>): Sequence<Polygon> = sequence {
    for (p1 in grid.positions) {
        if (grid[p1] != '#') {
            continue
        }
        for (x2 in p1.x + 1 ..< grid.dims.w) {
            for (y2 in 0 .. p1.y) {
                val p2 = XY(x2, y2)
                if (grid[p2] != '#') {
                    continue
                }

                val run = p2 - p1

                val p3 = p2 + run.turnRight()
                if (grid[p3] != '#') {
                    continue
                }

                val p4 = p1 + run.turnRight()
                if (grid[p4] != '#') {
                    continue
                }

                yield(Polygon(p1, p2, p3, p4))
            }
        }
    }
}

object Day03Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val input = readInputLines("inputs/day03.txt")
        val grid = gridFromLines(input, '.')
        print(alignedSquares(grid).count())
    }
}

object Day03Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val input = readInputLines("inputs/day03.txt")
        val grid = gridFromLines(input, '.')
        print(allSquares(grid).count())
    }
}