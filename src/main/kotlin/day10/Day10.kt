package org.balefrost.aoc2025.day10

import org.balefrost.aoc2025.Grid2D
import org.balefrost.aoc2025.dijkstra
import org.balefrost.aoc2025.gridFromLines
import org.balefrost.aoc2025.readInputLines

val testInput = """
    ###################
    #@#...#@....#@....#
    #.#.#.#.###.#.#####
    #...#.#.#.#.#.#...#
    #.#####.#.#.#.#.#.#
    #....S#...#S#...#S#
    ###################

    #########################
    #@..#.#@....#@..#.#@....#
    #.###.#.#####.#.#.#####.#
    #.....#.#...#.#.#.#.#...#
    #####.#.#.###.###.#.#.###
    #....S#....S#....S#....S#
    #########################

    #########################
    #@..#...#@....#.#@......#
    #.#.#.#.#.#####.#.#.#####
    #.#...#.#.#.....#.#.....#
    #.#######.#.###.#.#####.#
    #...#...#.#...#.#.#...#.#
    #.#.#.###.###.#.#.###.#.#
    #.#....S#.....#S#...#..S#
    #########################
""".trimIndent().lines()

fun parseInput(lines: List<String>): List<Grid2D<Char>> {
    return sequence {
        var section = mutableListOf<String>()
        suspend fun SequenceScope<Grid2D<Char>>.maybeYield() {
            if (section.isNotEmpty()) {
                yield(gridFromLines(section, '#'))
                section = mutableListOf()
            }
        }
        for (line in lines) {
            if (line.isBlank()) {
                maybeYield()
            } else {
                section += line
            }
        }
        maybeYield()
    }.toList()
}

object Day10Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day10.txt")
        val input = parseInput(inputLines)
        val result = input.map { g ->
            val botPositions = g.indexesOf('@')
            println(g)

            botPositions.map { bp ->
                val distances = dijkstra(bp) { p -> p.adjacent4Way.filter { g[it] != '#'}.map { it to 1L }.asSequence() }
                distances.filterKeys { g[it] == 'S' }.values.min() as Long
            }.sum()

        }.reduce(Long::times)
        println(result)
    }
}

object Day10Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day10.txt")
        val input = parseInput(inputLines)
        val result = input
        println(result)

    }
}
