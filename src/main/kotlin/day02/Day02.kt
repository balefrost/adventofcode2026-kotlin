package org.balefrost.aoc2025.day02

import org.balefrost.aoc2025.readInputFile

val colors = "roygbv"
val forwardDistanceMap = run {
    val indexed = colors.withIndex().associate { it.value to it.index }.toMap()
    colors.flatMap { from ->
        val fromIdx = indexed.getValue(from)
        colors.map { to ->
            val toIdx = indexed.getValue(to)
            val distance = (toIdx - fromIdx + 6) % 6
            (from to to) to if (distance == 0) 6 else distance
        }
    }.toMap()
}

fun countDistance(input: Iterable<Char>): Long {
    var current = 'r'
    var distance = 0L
    for (ch in input) {
        distance += forwardDistanceMap.getValue(current to ch)
        current = ch
    }
    return distance
}

object Day02Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val input = readInputFile("inputs/day02.txt").filter { !it.isWhitespace() }
        val distance = countDistance(input.asIterable())
        println(distance)
    }
}

object Day02Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val bestColorSequence = (colors + colors).substring(1, colors.length + 1).toList().asReversed()
        val colorIdx = bestColorSequence.withIndex().associate { it.value to it.index }.toMap()
        val input = readInputFile("inputs/day02.txt").filter { !it.isWhitespace() }.toList().sortedBy { colorIdx.getValue(it) }
        val distance = countDistance(input.asIterable())
        print(distance)
    }
}