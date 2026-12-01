package org.balefrost.aoc2025.day01

import org.balefrost.aoc2025.readInputLines

data class Entry(val number: Int, val count: Int)

fun preprocess(input: List<String>): List<Entry> {
    return input.asSequence().map { it.toInt() }
        .groupBy { it }.map {
            Entry(number = it.key, count = it.value.size)
        }
}

object Day01Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val entries = preprocess(readInputLines("inputs/day01.txt"))
        val result = entries.sortedByDescending { it.count }.take(3).map { it.number }.reduce { a, b -> a * b }
        println(result)
    }
}

object Day01Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val entries = preprocess(readInputLines("inputs/day01.txt"))
        val result = entries.sortedBy { it.count }.take(3).map { it.number }.reduce { a, b -> a * b }
        println(result)
    }
}