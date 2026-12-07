package org.balefrost.aoc2025.day07

import org.balefrost.aoc2025.XY
import org.balefrost.aoc2025.readInputLines

sealed interface Rule {
    data class At(val pos: XY) : Rule
    data class Offset(val offset: XY, val from: String) : Rule
    data class Between(val from: String, val to: String) : Rule
}

fun parseInput(lines: List<String>): Map<String, Rule> {
    val atRegex = """(\w+) is at ([-+\d]+),([-+\d]+)""".toRegex()
    val offsetRegex = """(\w+) is ([-+\d]+),([-+\d]+) from (\w+)""".toRegex()
    val betweenRegex = """(\w+) is between (\w+) and (\w+)""".toRegex()
    return lines.associate { line ->
        val atResult = atRegex.find(line)
        if (atResult != null) {
            return@associate atResult.groupValues[1] to Rule.At(
                XY(
                    atResult.groupValues[2].toInt(),
                    atResult.groupValues[3].toInt()
                )
            )
        }

        val offsetResult = offsetRegex.find(line)
        if (offsetResult != null) {
            return@associate offsetResult.groupValues[1] to Rule.Offset(
                XY(
                    offsetResult.groupValues[2].toInt(),
                    offsetResult.groupValues[3].toInt()
                ), offsetResult.groupValues[4]
            )
        }

        val betweenResult = betweenRegex.find(line)
        if (betweenResult != null) {
            return@associate betweenResult.groupValues[1] to Rule.Between(
                betweenResult.groupValues[2],
                betweenResult.groupValues[3]
            )
        }

        error("Invalid line $line")
    }
}

fun evaluate(rules: Map<String, Rule>, name: String): XY {
    val cache = mutableMapOf<String, XY>()
    val pending = mutableSetOf<String>()
    fun evaluate(name: String): XY {
        val existing = cache[name]
        if (existing != null) {
            return existing
        }
        if (!pending.add(name)) {
            error("$name already being calculated")
        }
        val evaluatedPos = when (val rule = rules.getValue(name)) {
            is Rule.At -> rule.pos
            is Rule.Offset -> {
                evaluate(rule.from) + rule.offset
            }
            is Rule.Between -> {
                val f = evaluate(rule.from)
                val t = evaluate(rule.to)
                XY((f.x + t.x) / 2, (f.y + t.y) / 2)
            }
        }
        pending -= name
        cache[name] = evaluatedPos
        return evaluatedPos
    }
    return evaluate(name)
}

object Day07Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day07.txt")
        val input = parseInput(inputLines)
        val result = evaluate(input, "SHOVEL")
        println("${result.x},${result.y}")
    }
}

object Day07Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day07.txt")
        val input = parseInput(inputLines)
        val result = evaluate(input, "X")
        println("${result.x},${result.y}")
    }
}
