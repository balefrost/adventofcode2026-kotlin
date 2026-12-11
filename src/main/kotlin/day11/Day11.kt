package org.balefrost.aoc2025.day11

import org.balefrost.aoc2025.LongRangeSet
import org.balefrost.aoc2025.readInputLines

data class Condition(val greater: Boolean, val threshold: Long) {
    override fun toString(): String = "if acc ${if (greater) ">" else "<"} $threshold"
}

sealed interface Instruction {
    val condition: Condition?

    data class Add(val delta: Long, override val condition: Condition?) : Instruction {
        override fun toString(): String = "acc + $delta${condition?.let { " $it" } ?: ""}"
    }

    data class Sub(val base: Long, override val condition: Condition?) : Instruction {
        override fun toString(): String = "$base - acc${condition?.let { " $it" } ?: ""}"
    }
}

fun parseInput(lines: List<String>): List<Instruction> {
    val instructionRegex = """^acc = (?:acc \+ ([-\d]+)|([-\d]+) - acc)(?: if acc ([<>]) ([-\d]+))?$""".toRegex()
    return lines.map { line ->
        val match = checkNotNull(instructionRegex.find(line)) { "$line did not parse" }
        val condition = if (match.groups[3] != null) {
            Condition(match.groupValues[3] == ">", match.groupValues[4].toLong())
        } else {
            null
        }
        if (match.groups[1] != null) {
            Instruction.Add(match.groupValues[1].toLong(), condition)
        } else {
            Instruction.Sub(match.groupValues[2].toLong(), condition)
        }
    }
}

fun evaluateCondition(condition: Condition, acc: Long): Boolean {
    if (condition.greater) {
        return acc > condition.threshold
    } else {
        return acc < condition.threshold
    }
}

fun evaluateInstruction(instruction: Instruction, acc: Long): Long {
    val condition = instruction.condition
    if (condition != null && !evaluateCondition(condition, acc)) {
        return acc
    }
    return when (instruction) {
        is Instruction.Add -> acc + instruction.delta
        is Instruction.Sub -> instruction.base - acc
    }
}

object Day11Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day11.txt")
        val input = parseInput(inputLines)
        val result = input.fold(2026L) { acc, inst -> evaluateInstruction(inst, acc) }
        println(result)
    }
}

fun unevaluateInstruction(instruction: Instruction, acc: LongRangeSet): LongRangeSet {
    val previousIfExecuted = when (instruction) {
        is Instruction.Add -> acc.shift(-instruction.delta)
        is Instruction.Sub -> acc.negate().shift(instruction.base)
    }

    val condition = instruction.condition
    if (condition == null) {
        return previousIfExecuted
    }

    return if (condition.greater) {
        previousIfExecuted.filterGreater(condition.threshold) union
                acc.filterLessOrEqual(condition.threshold)
    } else {
        previousIfExecuted.filterLess(condition.threshold) union
                acc.filterGreaterOrEqual(condition.threshold)
    }

}

object Day10Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val inputLines = readInputLines("inputs/day11.txt")
        val input = parseInput(inputLines)
        val result = input.asReversed().fold(LongRangeSet(2026L)) { accs, instr ->
            unevaluateInstruction(instr, accs)
        }
        println(result.size)
    }
}
