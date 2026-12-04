package org.balefrost.aoc2025.day04

import org.balefrost.aoc2025.readInputLines

fun allChunksCompatible(chunks: List<String>, count: Int): Boolean {
    for (i in (0..<count)) {
        if (chunks.map { it.getOrElse(i) { '?' } }.filter { it != '?' }.distinct().count() > 1) {
            return false
        }
    }
    return true
}

fun minInstructions(line: String): Int {
    for (chunkLength in (1..<line.length)) {
        val chunks = line.windowed(chunkLength, chunkLength, true)
        if (allChunksCompatible(chunks, chunkLength)) {
            return chunkLength
        }
    }
    return line.length
}

object Day04Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val input = readInputLines("inputs/day04.txt")
        val result = input.map(::minInstructions).sum()
        print(result)
    }
}

object Day04Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val input = readInputLines("inputs/day04.txt").joinToString("")
        val result = minInstructions(input)
        print(result)
    }
}