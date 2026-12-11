package org.balefrost.aoc2025

import java.io.InputStreamReader
import java.util.Objects
import java.util.PriorityQueue
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.createCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sqrt

fun readInputFile(filename: String) =
    InputStreamReader(ClassLoader.getSystemClassLoader().getResourceAsStream(filename)!!).use { it.readText() }

fun readInputLines(filename: String): List<String> {
    val allLines = readInputFile(filename).lines()
    val lastRelevantIndex = (allLines.lastIndex downTo 0).firstOrNull { allLines[it].isNotBlank() }
    if (lastRelevantIndex == null) {
        return emptyList()
    }
    return allLines.subList(0, lastRelevantIndex + 1)
}

interface RecursiveContext {
    suspend fun <T> recur(calc: suspend RecursiveContext.() -> T): T
}

fun <T> runRecursive(calc: suspend RecursiveContext.() -> T): T {
    var result: Result<T>? = null
    var nextContinuation: Continuation<Unit>? = null
    val context = object : RecursiveContext {
        override suspend fun <T> recur(calc: suspend RecursiveContext.() -> T): T {
            return suspendCoroutine { cont ->
                check(nextContinuation == null)
                nextContinuation = calc.createCoroutine(this, Continuation(cont.context) { result ->
                    check(nextContinuation == null)
                    nextContinuation = Continuation(cont.context) {
                        cont.resumeWith(result)
                    }
                })
            }
        }
    }
    check(nextContinuation == null)
    nextContinuation = calc.createCoroutine(context, Continuation(EmptyCoroutineContext) { result = it })
    while (nextContinuation != null) {
        val c = nextContinuation
        nextContinuation = null
        c?.resume(Unit)
    }

    return checkNotNull(result).getOrThrow()
}

interface DynamicProgContext<K, R> {
    suspend fun recur(key: K): R
}

fun <K, R : Any> doDynamicProg(target: K, calc: suspend DynamicProgContext<K, R>.(key: K) -> R): R {
    return runRecursive {
        val cache = mutableMapOf<K, R>()
        val context = object : DynamicProgContext<K, R> {
            override suspend fun recur(key: K): R {
                val existing = cache[key]
                if (existing != null) {
                    return existing
                }
                val result = this@runRecursive.recur { calc(key) }
                cache[key] = result
                return result
            }
        }
        context.recur(target)
    }
}

fun IntRange.sorted(): IntRange {
    return min(first, last)..max(first, last)
}

infix fun IntRange.overlaps(other: IntRange): Boolean {
    val a = this.sorted()
    val b = other.sorted()
    return b.last >= a.first && b.first <= a.last
}

operator fun IntRange.contains(other: IntRange): Boolean {
    val a = this.sorted()
    val b = other.sorted()
    return a.first <= b.first && a.last >= b.last
}

fun <T> sortPartiallyOrdered(items: Iterable<T>, getDeps: (T) -> Iterable<T>): Iterable<T> {
    return sequence {
        val emitted = mutableSetOf<T>()
        for (firstItem in items) {
            val onStack = mutableSetOf(firstItem)

            // invariant: contains 0 or more deques, each of which contains at least 1 item.
            val stack = mutableListOf(ArrayDeque<T>().also { it.add(firstItem) })

            fun removeTopOfStack(): T {
                val removedItem = stack.last().removeFirst()
                onStack -= removedItem
                if (stack.last().isEmpty()) {
                    stack.removeLast()
                } else {
                    onStack += stack.last().first()
                }
                return removedItem
            }

            fun addToTopOfStack(items: Iterable<T>): Boolean {
                val deps = ArrayDeque<T>()
                for (item in items) {
                    if (item in emitted) {
                        continue
                    }
                    deps.addLast(item)
                }

                if (deps.isNotEmpty()) {
                    val firstDep = deps.first()
                    if (!onStack.add(firstDep)) {
                        val cycleItems =
                            buildList {
                                addAll(listOf(firstDep))
                                addAll(stack.asReversed().map { it[0] }.takeWhile { it != firstDep })
                                addAll(
                                    listOf(
                                        firstDep
                                    )
                                )
                            }
                        throw IllegalArgumentException(
                            "Dependency cycle ${
                                cycleItems.asReversed().joinToString(" -> ")
                            }"
                        )
                    }
                    stack.add(deps)
                    return true
                }

                return false
            }

            while (stack.isNotEmpty()) {
                val item = stack.last().first()
                if (emitted.contains(item)) {
                    removeTopOfStack()
                    continue
                }
                if (!addToTopOfStack(getDeps(item))) {
                    removeTopOfStack()
                    emitted += item
                    yield(item)
                }
            }
        }
    }.asIterable()
}

fun <T, R> Sequence<T>.chunkBy(f: (T) -> R): Sequence<List<T>> {
    return sequence {
        val iter = this@chunkBy.iterator()
        if (!iter.hasNext()) {
            return@sequence
        }
        val item = iter.next()
        var items = mutableListOf(item)
        var group = f(item)
        while (iter.hasNext()) {
            val item = iter.next()
            val newGroup = f(item)
            if (newGroup == group) {
                items.add(item)
            } else {
                yield(items)
                items = mutableListOf(item)
                group = newGroup
            }
        }
        if (items.isNotEmpty()) {
            yield(items)
        }
    }
}

fun <T> binarySearch(items: List<T>, comparison: (T) -> Int): Int {
    var low = 0
    var high = items.size
    while (low < high) {
        val mid = low + (high - low) / 2
        val midItem = items[mid]
        val comp = comparison(midItem)
        if (comp < 0) {
            high = mid
        } else if (comp > 0) {
            low = mid + 1
        } else {
            return mid
        }
    }
    return low.inv()
}

fun <T> cartesianProduct(items: List<List<T>>): Sequence<List<T>> {
    if (items.isEmpty()) {
        return sequenceOf(emptyList())
    }

    return sequence {
        for (item in items.first()) {
            for (tail in cartesianProduct(items.subList(1, items.size))) {
                yield(listOf(item) + tail)
            }
        }
    }
}

interface FourWay<T> {
    val n: T
    val e: T
    val s: T
    val w: T
}

interface EightWay<T> : FourWay<T> {
    val ne: T
    val se: T
    val sw: T
    val nw: T
}

/**
 * Left-handed XY cartesian point
 */
data class XY(val x: Int, val y: Int) : EightWay<XY> {
    operator fun minus(other: XY): XY = XY(x - other.x, y - other.y)
    operator fun plus(other: XY): XY = XY(x + other.x, y + other.y)
    operator fun unaryMinus() = XY(-x, -y)
    operator fun div(other: XY): XY = XY(x / other.x, y / other.y)
    val sign: XY get() = XY(x.sign, y.sign)
    fun abs(): XY = XY(abs(x), abs(y))
    fun dot(other: XY): Double = x.toDouble() * other.x + y.toDouble() * other.y
    fun pointsLeftOf(other: XY): Boolean = this.dot(other.turnLeft()) > 0
    fun pointsRightOf(other: XY): Boolean = this.dot(other.turnRight()) > 0

    fun turnLeft(): XY {
        return XY(y, -x)
    }

    fun turnRight(): XY {
        return XY(-y, x)
    }

    override val n: XY get() = this@XY + XY(0, -1)
    override val ne: XY get() = this@XY + XY(1, -1)
    override val e: XY get() = this@XY + XY(1, 0)
    override val se: XY get() = this@XY + XY(1, 1)
    override val s: XY get() = this@XY + XY(0, 1)
    override val sw: XY get() = this@XY + XY(-1, 1)
    override val w: XY get() = this@XY + XY(-1, 0)
    override val nw: XY get() = this@XY + XY(-1, -1)

    val adjacent4Way: Iterable<XY>
        get() = object : Iterable<XY> {
            override fun iterator(): Iterator<XY> = iterator {
                yield(n)
                yield(e)
                yield(s)
                yield(w)
            }
        }

    val adjacent8Way: Iterable<XY>
        get() = object : Iterable<XY> {
            override fun iterator(): Iterator<XY> = iterator {
                yield(n)
                yield(ne)
                yield(e)
                yield(se)
                yield(s)
                yield(sw)
                yield(w)
                yield(nw)
            }
        }

    fun allWithinDistance(distance: Int): Sequence<XY> {
        return sequence {
            for (yy in y - distance..y + distance) {
                val span = distance - (yy - y).absoluteValue
                for (xx in x - span..x + span) {
                    yield(XY(xx, yy))
                }
            }
        }
    }

    fun manhattanDistanceTo(other: XY): Int {
        return abs(x - other.x) + abs(y - other.y)
    }

    companion object {
        val ZERO: XY = XY(0, 0)
    }
}

data class XYZ(val x: Long, val y: Long, val z: Long) {
    fun manhattanDistanceTo(other: XYZ): Long {
        return abs(x - other.x) + abs(y - other.y) + abs(z - other.z)
    }

    fun distanceTo(other: XYZ): Double {
        val xx = x - other.x
        val yy = y - other.y
        val zz = z - other.z
        return sqrt(xx.toDouble() * xx + yy * yy + zz * zz)
    }
}

data class Rect2D(val topLeft: XY, val wh: XY) {
    val xRange: IntRange get() = topLeft.x..<(topLeft.x + wh.x)
    val yRange: IntRange get() = topLeft.y..<(topLeft.y + wh.y)

    val bottomRight: XY get() = XY(topLeft.x + wh.x - 1, topLeft.y + wh.y - 1)

    val area get() = wh.x * wh.y

    companion object {
        fun fromCorners(a: XY, b: XY): Rect2D {
            val x1 = min(a.x, b.x)
            val x2 = max(a.x, b.x)
            val y1 = min(a.y, b.y)
            val y2 = max(a.y, b.y)
            return Rect2D(
                XY(x1, y1),
                XY(x2 - x1 + 1, y2 - y1 + 1)
            )
        }
    }
}

/**
 * Right-handed XY cartesian point
 */
data class LongXY(val x: Long, val y: Long) {
    operator fun minus(other: LongXY) = LongXY(x - other.x, y - other.y)
    operator fun plus(other: LongXY) = LongXY(x + other.x, y + other.y)
    operator fun times(multiplier: Long) = LongXY(x * multiplier, y * multiplier)
    operator fun unaryMinus() = LongXY(-x, -y)
    operator fun div(divisor: Long) = LongXY(x / divisor, y / divisor)
    operator fun rem(divisor: LongXY) = LongXY(x % divisor.x, y % divisor.y)
}

data class WH(val w: Int, val h: Int)

private class MutableGrid2DImpl<T>(
    data: Iterable<Iterable<T>>,
    val oobItem: T?,
    // effectively, the grid is mirrored before it is rotated. In practice, this means that incoming coordinates are
    // rotated before being mirrored, before being used to index into the underlying data.
    val mirrorX: Boolean,
    val rotation: Rotation
) : MutableGrid2D<T> {
    enum class Rotation(private val index: Int) {
        Deg0(0),
        Deg90(1),
        Deg180(2),
        Deg270(3);

        val nextRight: Rotation get() = entries[index + 1 % 4]
        val nextLeft: Rotation get() = entries[index + 3 % 4]
    }

    private val rawData: List<MutableList<T>> = data.map { it.toMutableList() }
    private val rawDims: WH

    init {
        check(this.rawData.isNotEmpty() && this.rawData.all { it.size == this.rawData[0].size })
        this.rawDims = WH(this.rawData[0].size, this.rawData.size)
    }

    private fun externalToInternal(pos: XY): XY {
        var intPos = pos
        intPos = when (rotation) {
            Rotation.Deg0 -> intPos
            Rotation.Deg90 -> XY(pos.y, rawDims.h - 1 - pos.x)
            Rotation.Deg180 -> XY(rawDims.w - 1 - pos.x, rawDims.h - 1 - pos.y)
            Rotation.Deg270 -> XY(rawDims.w - 1 - pos.y, pos.x)
        }
        if (mirrorX) {
            intPos = XY(rawDims.w - 1 - intPos.x, intPos.y)
        }
        return intPos
    }

    override val xIndices: IntRange get() = 0..<dims.w
    override val yIndices: IntRange get() = 0..<dims.h

    override val dims: WH
        get() {
            return when (rotation) {
                Rotation.Deg0, Rotation.Deg180 -> rawDims
                Rotation.Deg90, Rotation.Deg270 -> WH(rawDims.h, rawDims.w)
            }
        }

    override fun contains(x: Int, y: Int): Boolean {
        return contains(XY(x, y))
    }

    override fun contains(pos: XY): Boolean {
        val intPos = externalToInternal(pos)
        return internalContains(intPos)
    }

    private fun internalContains(pos: XY): Boolean {
        return pos.x in 0..<dims.w && pos.y in 0..<dims.h
    }

    override fun get(x: Int, y: Int): T {
        return get(XY(x, y))
    }

    override fun get(pos: XY): T {
        val intPos = externalToInternal(pos)
        return when {
            internalContains(intPos) -> rawData[intPos.y][intPos.x]
            oobItem != null -> oobItem
            else -> throw IndexOutOfBoundsException("$pos outside $dims (internal $intPos outside $rawDims")
        }
    }

    override val positions: Sequence<XY>
        get() = sequence {
            for (y in yIndices) {
                for (x in xIndices) {
                    yield(XY(x, y))
                }
            }
        }

    override fun toMutableGrid2D(): MutableGrid2D<T> {
        return MutableGrid2DImpl(rawData.map { it.map { it } }, oobItem, mirrorX, rotation)
    }

    override fun set(pos: XY, value: T) {
        val intPos = externalToInternal(pos)
        rawData[intPos.y][intPos.x] = value
    }

    override fun indexesOf(ch: T): Sequence<XY> {
        return positions.filter { get(it) == ch }
    }

    override fun toSpaceSeparatedGrid(): String {
        val formatted = yIndices.map { y ->
            xIndices.map { x ->
                get(x, y).toString()
            }
        }
        val widest = formatted.asSequence().flatMap { it }.maxOfOrNull { it.length } ?: 0
        return buildString {
            for ((rowIndex, row) in formatted.withIndex()) {
                if (rowIndex != 0) {
                    append('\n')
                }
                for ((colIndex, value) in row.withIndex()) {
                    if (colIndex != 0) {
                        append(' ')
                    }
                    append(value.padStart(widest, ' '))
                }
            }
        }
    }

    override fun rotateRight(): MutableGrid2D<T> {
        return MutableGrid2DImpl(rawData, oobItem, mirrorX, rotation.nextRight)
    }

    override fun rotateLeft(): MutableGrid2D<T> {
        return MutableGrid2DImpl(rawData, oobItem, mirrorX, rotation.nextLeft)
    }

    override fun mirrorX(): MutableGrid2D<T> {
        return MutableGrid2DImpl(
            rawData,
            oobItem,
            mirrorX = !mirrorX,
            rotation = when (rotation) {
                Rotation.Deg90 -> Rotation.Deg270
                Rotation.Deg270 -> Rotation.Deg90
                else -> rotation
            }
        )
    }
}

interface Grid2D<T> {
    fun contains(x: Int, y: Int): Boolean
    operator fun contains(pos: XY): Boolean

    operator fun get(x: Int, y: Int): T
    operator fun get(pos: XY): T

    val dims: WH

    val positions: Sequence<XY>

    fun toMutableGrid2D(): MutableGrid2D<T>

    fun indexesOf(ch: T): Sequence<XY>

    fun toSpaceSeparatedGrid(): String

    fun rotateRight(): Grid2D<T>
    fun rotateLeft(): Grid2D<T>
    fun mirrorX(): Grid2D<T>

    val xIndices: IntRange
    val yIndices: IntRange
}

interface MutableGrid2D<T> : Grid2D<T> {
    operator fun set(pos: XY, value: T)

    override fun rotateRight(): MutableGrid2D<T>
    override fun rotateLeft(): MutableGrid2D<T>
    override fun mirrorX(): MutableGrid2D<T>
}

fun mutableGridFromLines(lines: List<String>, oobChar: Char? = null): MutableGrid2D<Char> {
    check(lines.isNotEmpty() && lines.all { it.length == lines[0].length })
    return MutableGrid2DImpl(lines.map { it.toList() }, oobChar, false, MutableGrid2DImpl.Rotation.Deg0)
}

fun gridFromLines(lines: List<String>, oobChar: Char? = null): Grid2D<Char> {
    return mutableGridFromLines(lines, oobChar)
}

fun <T> mutableGridFromRows(rows: List<List<T>>, oobItem: T? = null): Grid2D<T> {
    check(rows.isNotEmpty() && rows.all { it.size == rows[0].size })
    return MutableGrid2DImpl(rows.map { it.toList() }, oobItem, false, MutableGrid2DImpl.Rotation.Deg0)
}

fun <T> gridFromRows(rows: List<List<T>>, oobItem: T? = null): Grid2D<T> {
    return mutableGridFromRows(rows, oobItem)
}

fun makeMutableGrid(w: Int, h: Int, backgroundChar: Char, oobChar: Char? = null): MutableGrid2D<Char> {
    return MutableGrid2DImpl(
        (0..<h).map { (0..<w).map { backgroundChar } },
        oobChar,
        false,
        MutableGrid2DImpl.Rotation.Deg0
    )
}

val <T> List<T>.permutations: Sequence<List<T>>
    get() {
        if (isEmpty()) {
            return sequenceOf(emptyList())
        }
        return sequence {
            for (i in this@permutations.indices) {
                val first = this@permutations[i]
                val rest = this@permutations.subList(0, i) + this@permutations.subList(i + 1, this@permutations.size)
                for (r in rest.permutations) {
                    yield(listOf(first) + r)
                }
            }
        }
    }

fun <K> dijkstra(init: K, nexts: (K) -> Sequence<Pair<K, Long>>): Map<K, Long> {
    data class Element(val k: K, val c: Long)

    val queue = PriorityQueue<Element>(compareBy<Element> { it.c })
    queue.add(Element(init, 0))
    val result = mutableMapOf<K, Long>()
    while (!queue.isEmpty()) {
        val head = queue.remove()
        if (result.putIfAbsent(head.k, head.c) != null) {
            continue
        }
        result[head.k] = head.c
        val nextItems = nexts(head.k).filter { it.first !in result }.map { Element(it.first, it.second + head.c) }
        queue.addAll(nextItems)
    }
    return result
}

class LongRangeSet(private val ranges: List<LongRange>) {

    init {
        for (range in ranges) {
            check(!range.isEmpty())
        }
        for (i in (0..ranges.lastIndex - 1)) {
            check(ranges[i].last + 1 < ranges[i + 1].first) { "ranges ${ranges[i]} and ${ranges[i + 1]} needed to be separated by one, but were not"}
        }
    }

    constructor(value: Long) : this(listOf(value..value))

    companion object {
        val EMPTY = LongRangeSet(emptyList())
        fun fromRanges(vararg ranges: LongRange): LongRangeSet {
            return fromRanges(ranges.asList())
        }
        fun fromRanges(ranges: List<LongRange>): LongRangeSet {
            val sortedInRanges = ranges.sortedBy { it.first }
            if (sortedInRanges.isEmpty()) {
                return EMPTY
            }

            val outRanges = mutableListOf(sortedInRanges[0])
            for (i in (1..sortedInRanges.lastIndex)) {
                val range = sortedInRanges[i]
                val lastOutRange = outRanges.last()
                if (range.first > lastOutRange.last + 1) {
                    // a gap of at least one between ranges; append
                    outRanges += range
                } else {
                    // no gap, meaning either adjacent or overlapping (because pre-sorted); merge
                    outRanges[outRanges.lastIndex] =
                        LongRange(
                            lastOutRange.first,
                            max(lastOutRange.last, range.last)
                        )
                }
            }
            return LongRangeSet(outRanges)
        }

        private fun fromSortedRanges(ranges: List<LongRange>): LongRangeSet {
            if (ranges.isEmpty()) {
                return EMPTY
            }
            return LongRangeSet(ranges)
        }
    }

    override fun equals(other: Any?): Boolean {
        if (other !is LongRangeSet) {
            return false
        }
        return ranges == other.ranges
    }

    override fun hashCode(): Int {
        return Objects.hash(ranges)
    }

    override fun toString(): String {
        return ranges.joinToString(" ")
    }

    val size: Long = ranges.fold(0L) { acc, range -> acc + (range.last - range.first + 1) }

    fun shift(value: Long): LongRangeSet {
        return LongRangeSet(ranges.map { r ->
            LongRange(r.first + value, r.last + value)
        })
    }

    fun negate(): LongRangeSet {
        return LongRangeSet(ranges.asReversed().map { r ->
            LongRange(-r.last, -r.first)
        })
    }

    infix fun union(other: LongRangeSet): LongRangeSet {
        return fromRanges(ranges + other.ranges)
    }

    fun filterGreater(threshold: Long): LongRangeSet = filterGreaterImpl(threshold, false)
    fun filterGreaterOrEqual(threshold: Long): LongRangeSet = filterGreaterImpl(threshold, true)
    fun filterLess(threshold: Long): LongRangeSet = filterLessImpl(threshold, false)
    fun filterLessOrEqual(threshold: Long): LongRangeSet = filterLessImpl(threshold, true)

    private fun findThreshold(threshold: Long): Int {
        return ranges.binarySearch { range ->
            when {
                range.first > threshold -> 1
                range.last < threshold -> -1
                else -> 0
            }
        }
    }

    private fun filterGreaterImpl(threshold: Long, includeThreshold: Boolean): LongRangeSet {
        val rangeIndexContainingThreshold = findThreshold(threshold)

        if (rangeIndexContainingThreshold < 0) {
            // threshold is between ranges; we can cleanly split
            val indexOfUpper = rangeIndexContainingThreshold.inv()
            return fromSortedRanges(ranges.subList(indexOfUpper, ranges.size))
        }

        // threshold is part of a range; we need to split that containing range
        val containingRange = ranges[rangeIndexContainingThreshold]

        val initialRange = LongRange(if (includeThreshold) threshold else threshold + 1, containingRange.last)
        val outRanges = mutableListOf<LongRange>()
        if (!initialRange.isEmpty()) {
            outRanges += initialRange
        }
        outRanges.addAll(ranges.subList(rangeIndexContainingThreshold + 1, ranges.size))

        return fromSortedRanges(outRanges)
    }

    private fun filterLessImpl(threshold: Long, includeThreshold: Boolean): LongRangeSet {
        val rangeIndexContainingThreshold = findThreshold(threshold)

        if (rangeIndexContainingThreshold < 0) {
            // threshold is between ranges; we can cleanly split
            val indexOfUpper = rangeIndexContainingThreshold.inv()
            return fromSortedRanges(ranges.subList(0, indexOfUpper))
        }

        // threshold is part of a range; we need to split that containing range
        val containingRange = ranges[rangeIndexContainingThreshold]

        val outRanges = ranges.subList(0, rangeIndexContainingThreshold).toMutableList()
        val finalRange = LongRange(containingRange.first, if (includeThreshold) threshold else threshold - 1)
        if (!finalRange.isEmpty()) {
            outRanges += finalRange
        }

        return fromSortedRanges(outRanges)
    }
}

