package org.balefrost.aoc2025.day08

import org.balefrost.aoc2025.readInputLines

data class Input(val seed: String, val start: Int, val length: Int)

fun parseInput(lines: List<String>): Input {
    val (seed, startStr, lenStr) = lines.map { it.split(": ")[1] }
    return Input(seed, startStr.toInt(), lenStr.toInt())
}

fun expand(seed: String) : Sequence<Char>  = sequence {
    yieldAll(seed.asIterable())
    val s = StringBuilder(seed)
    for (round in (1..<Int.MAX_VALUE)) {
        val toAppend = s.subSequence(round - 1, round - 1 + round).reversed()
        yieldAll(toAppend.asIterable())
        s.append(toAppend)
    }
}

object Day08Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day08.txt")
        val input = parseInput(inputLines)
        println(input)
        val result = expand(input.seed).drop(input.start - 1).take(input.length).joinToString("")
        println(result)
    }
}

fun evaluate(seed: String, range: LongRange): String {
    val stepStarts = sequence {
        var sumSoFar = seed.length.toLong()
        yield(sumSoFar)
        for (i in (1..<Int.MAX_VALUE)) {
            sumSoFar += i
            yield(sumSoFar)
            if (sumSoFar >= range.last) {
                break
            }
        }
    }.toList().toTypedArray()

    fun nextIndex(index: Long): Long {
        check(index >= seed.length)
        val foundIndex = stepStarts.binarySearch(index)
        val stepIndex = when {
            foundIndex >= 0 -> foundIndex
            else -> foundIndex.inv() - 1
        }
        val offsetInStep = index - stepStarts[stepIndex]
        return stepIndex + stepIndex - offsetInStep
    }

    fun evaluateIndex(index: Long): Char {
        if (index <= Int.MAX_VALUE && index.toInt() in seed.indices) {
            return seed[index.toInt()]
        }

        return evaluateIndex(nextIndex(index))
    }

    return range.map { evaluateIndex(it) }.joinToString("")
}

object Day08Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day08.txt")
        val input = parseInput(inputLines)
        println(input)
        val offset = 100000000000000L
        val result = evaluate(input.seed, (offset + input.start - 1) ..< (offset + input.start + input.length - 1))
        println(result)
    }
}
