package org.balefrost.aoc2025.day06

import org.balefrost.aoc2025.Grid2D
import org.balefrost.aoc2025.XY
import org.balefrost.aoc2025.dijkstra
import org.balefrost.aoc2025.mutableGridFromRows
import org.balefrost.aoc2025.readInputLines

fun parseInput(input: List<String>): Map<Int, Set<Int>> {
    return input.flatMap { line ->
        val (idStr, rest) = line.split("-")
        val id = idStr.toInt()
        val ids = rest.split(",").map { it.toInt() }
        ids.map { id to it } + ids.map { it to id }
    }.groupBy({ it.first }, { it.second }).mapValues { it.value.toSet() }
}

object Day06Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day06.txt")
        val input = parseInput(inputLines)
        val corners = input.filter { it.value.size == 2 }
        val distancesFromAllCorners = corners.flatMap { corner ->
            dijkstra(corner.key) { k -> input.getValue(k).asSequence().map { it to 1 } }.entries
        }
        println(distancesFromAllCorners.groupBy({ it.key }, { it.value }).filterValues { it.distinct().size == 1 }
            .asSequence().first().key)
    }
}

fun generateGrid(input: Map<Int, Set<Int>>): Grid2D<Int> {
    val corners = input.filter { it.value.size == 2 }.keys
    val edges = input.filter { it.value.size == 3 }.keys
    val corner = corners.first()

    val seen = mutableSetOf(corner)
    var adjacent: Set<Int> = input.getValue(corner)
    check(adjacent.size == 2)
    val firstRow = mutableListOf(corner)
    while (true) {
        val next = adjacent.firstOrNull { (it in edges || it in corners) && it !in seen }
        if (next == null) {
            break
        }
        firstRow += next
        seen += next
        if (next !in edges) {
            break
        }
        adjacent = input.getValue(next)
    }

    val allRows = mutableListOf(firstRow)
    while (true) {
        val nextRow = mutableListOf<Int>()
        for (i in allRows.last()) {
            val items = input.getValue(i).filter { it !in seen }
            check(items.size <= 1)
            if (items.isEmpty()) {
                break
            }
            nextRow += items.first()
            seen += items.first()
        }
        if (nextRow.isEmpty()) {
            break
        }
        allRows += nextRow
    }
    return mutableGridFromRows(allRows, -1)
}

fun <T> reorient(grid: Grid2D<T>, pins: Map<T, XY>): Pair<Grid2D<T>, XY>? {
    val pinsList = pins.entries.toList()
    val firstPin = pinsList.first()
    val restPins = pinsList.drop(1)

    val possibleOrientations = listOf<(Grid2D<T>) -> Grid2D<T>>(
        { g -> g },
        { g -> g.rotateRight() },
        { g -> g.rotateRight().rotateRight() },
        { g -> g.rotateLeft() },
        { g -> g.mirrorX() },
        { g -> g.mirrorX().rotateRight() },
        { g -> g.mirrorX().rotateRight().rotateRight() },
        { g -> g.mirrorX().rotateLeft() },
    )

    for (orientation in possibleOrientations) {
        val orientedGrid = orientation(grid)
        val firstPinLocation = orientedGrid.indexesOf(firstPin.key).single()
        val offset = firstPin.value - firstPinLocation
        val allPinsInCorrectPosition = restPins.all { (p2, p2pos) ->
            val valueInGrid = orientedGrid[p2pos - offset]
            valueInGrid == p2
        }

        if (allPinsInCorrectPosition) {
            return orientedGrid to offset
        }
    }
    return null
}

object Day06Part02GridTransforms {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day06.txt")
        val input = parseInput(inputLines)
        val grid = generateGrid(input)
        val (reoriented, offset) = checkNotNull(
            reorient(
                grid, mapOf(
                    1 to XY(47, 30),
                    2 to XY(29, 59),
                    3 to XY(56, 35)
                )
            )
        )

        val result = reoriented.indexesOf(2026).single() + offset
        println("${result.x},${result.y}")
    }
}

object Day06Part02Trilateration {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day06.txt")
        val input = parseInput(inputLines)
        val grid = generateGrid(input)
        val targetPosInRawGrid = grid.indexesOf(2026).single()
        println("target: $targetPosInRawGrid")
        val pins = mapOf(
            1 to XY(47, 30),
            2 to XY(29, 59),
            3 to XY(56, 35)
        )
        val possibles = pins.mapValues { (v, posInOrientedGrid) ->
            val posInRawGrid = grid.indexesOf(v).single()
            val delta = posInRawGrid - targetPosInRawGrid
            val mirroredDelta = XY(-delta.x, delta.y)
            listOf(
                delta,
                delta.turnRight(),
                delta.turnRight().turnRight(),
                delta.turnLeft(),
                mirroredDelta,
                mirroredDelta.turnRight(),
                mirroredDelta.turnRight().turnRight(),
                mirroredDelta.turnLeft(),
            ).map { posInOrientedGrid + it }.toSet()
        }
        val result = possibles.values.reduce { a, b -> a intersect b }.single()
        println("${result.x},${result.y}")
    }
}