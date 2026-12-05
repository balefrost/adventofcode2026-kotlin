package org.balefrost.aoc2025.day05

import org.balefrost.aoc2025.readInputLines
import java.math.BigInteger

fun BigInteger.digits(base: Int = 10): List<Int> {
    val biBase = base.toBigInteger()
    val result = mutableListOf<Int>()
    var remaining = this
    while (remaining != BigInteger.ZERO) {
        result += (remaining % biBase).toInt()
        remaining /= biBase
    }
    if (result.isEmpty()) {
        result += 0
    }
    return result.asReversed()
}

sealed interface Button {
    fun apply(display: BigInteger): BigInteger

    data class Digit(val number: Int) : Button {
        override fun apply(display: BigInteger): BigInteger {
            return display * BigInteger.TEN + number.toBigInteger()
        }
    }

    data class Mul(val number: Int) : Button {
        override fun apply(display: BigInteger): BigInteger {
            return display * number.toBigInteger()
        }
    }

    data class Div(val number: Int) : Button {
        override fun apply(display: BigInteger): BigInteger {
            return display / number.toBigInteger()
        }
    }

    data class Replace(val from: Int, val to: Int) : Button {
        override fun apply(display: BigInteger): BigInteger {
            return display.digits().map { if (it == from) to else it }
                .fold(BigInteger.ZERO) { a, b -> a * BigInteger.TEN + b.toBigInteger() }
        }
    }

    data object Oct : Button {
        override fun apply(display: BigInteger): BigInteger {
            return display.digits(8).fold(BigInteger.ZERO) { a, b -> a * BigInteger.TEN + b.toBigInteger() }
        }
    }

    data object Bksp : Button {
        override fun apply(display: BigInteger): BigInteger {
            return display / BigInteger.TEN
        }
    }
}

fun parseInput(line: String): List<Button> {
    val bttnRegex = """\[(.+?)]""".toRegex()
    return bttnRegex.findAll(line).map {
        val str = it.groupValues[1]
        when {
            str.startsWith("*") -> Button.Mul(Integer.parseInt(str.substring(1)))
            str.startsWith("/") -> Button.Div(Integer.parseInt(str.substring(1)))
            str.contains("->") -> {
                val (a, b) = str.split("->").map(Integer::parseInt)
                Button.Replace(a, b)
            }

            str == "oct" -> Button.Oct
            str == "bksp" -> Button.Bksp
            str.all { it.isDigit() } -> Button.Digit(Integer.parseInt(str))
            else -> error("Invalid button $str")
        }
    }.toList()
}

fun allNumbers(buttons: List<Button>, maxPresses: Int, isValid: (BigInteger) -> Boolean): Set<BigInteger> {
    var frontier = setOf(BigInteger.ZERO)
    val seen = mutableSetOf(BigInteger.ZERO)
    for (unused in (0..<maxPresses)) {
        val newFrontier = frontier.asSequence().flatMap { f ->
            buttons.asSequence().map { b ->
                val applied = b.apply(f)
                if (isValid(applied)) {
                    applied
                } else {
                    f
                }
            }
        }.filter { it !in seen }.toSet()
        if (newFrontier.isEmpty()) {
            break
        }
        seen += newFrontier
        frontier = newFrontier
    }
    return seen
}

object Day05Part01 {
    @JvmStatic
    fun main(args: Array<String>) {
        val (input) = readInputLines("inputs/day05.txt")
        val buttons = parseInput(input)
        val result = allNumbers(buttons, 3, { true }).fold(BigInteger.ZERO, BigInteger::plus)
        print(result)
    }
}

object Day05Part02 {
    @JvmStatic
    fun main(args: Array<String>) {
        val (input) = readInputLines("inputs/day05.txt")
        val buttons = parseInput(input)
        val result =
            allNumbers(buttons, Int.MAX_VALUE, { it <= 9999.toBigInteger() }).fold(BigInteger.ZERO, BigInteger::plus)
        print(result)
    }
}