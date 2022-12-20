import kotlin.math.sqrt

typealias BigInt = java.math.BigInteger

fun bigInt(number: Int): BigInt = BigInt.valueOf(number.toLong())

val ZERO = bigInt(0)
val ONE = bigInt(1)
val TWO = bigInt(2)
val FOUR = bigInt(4)

fun Int.pow(exponent: Int): Long {
    check(this >= 0) { "only accepts non-negative numbers" }
    check(exponent > 0) { "only accepts non-negative exponents" }
    var result: Long = 1
    for (i in 1..exponent) {
        val old = result
        result *= this
        if (result < old) throw IllegalArgumentException("$this ^ $exponent failed at exponent $i")
    }
    return result
}

fun Int.isPrime(): Boolean {
    if (this < 2) return false
    for (div: Int in 2..root()) {
        if (mod(div) == 0) return false
    }
    return true
}

fun Long.isPrime(): Boolean {
    if (this < 2) return false
    for (div: Long in 2..root()) {
        if (mod(div) == 0L) return false
    }
    return true
}

fun BigInt.isPrime(): Boolean {
    if (this < TWO) return false
    val root = root()
    for (div: BigInt in TWO..root) {
        if (mod(div) == ZERO) return false
    }
    return true
}

private operator fun ClosedRange<BigInt>.iterator(): Iterator<BigInt> = object : Iterator<BigInt> {
    var current = start

    override fun hasNext() = current.compareTo(endInclusive) == -1

    override fun next(): BigInt {
        current = current.inc()
        return current
    }
}

fun Long.divisors(): List<Long> {
    val divisors = mutableListOf<Long>()
    for (div: Long in 1..root()) {
        if (mod(div) == 0L) {
            divisors.add(div)
            val residue = div(div)
            if (residue != div) //no square root
                divisors.add(residue)
        }
    }
    return divisors
}

fun Int.root(): Int = sqrt(this.toDouble()).toInt()
fun Long.root(): Long = sqrt(this.toDouble()).toLong()
fun BigInt.root(): BigInt = sqrt()

/**
 * We use the fact that
 * n mod 2^p-1 = [ n mod 2^p + n/2^p ] moc 2^p-1
 *
 * https://en.wikipedia.org/wiki/Lucas%E2%80%93Lehmer_primality_test#Time_complexity
 **/
fun BigInt.modMersenne(exponent: Int): BigInt {
    if (this.bitLength() <= exponent) return if (this == TWO.pow(exponent).minus(ONE)) ZERO else this

    val upper = this.shiftRight(exponent) // n mod 2^p , the upper bits of the number (shifted right)
    val lower = this.minus(upper.shiftLeft(exponent)) // lower bits, derived by subtracting the upper bits
    return lower.add(upper).modMersenne(exponent)
}

fun main() {
    check(10.pow(3) == 1000L)
    check(2.pow(10) == 1024L)

    check(17L.root() == 4L)
    check(34L.root() == 5L)
    check(256L.root() == 16L)
    check(bigInt(1024).root() == bigInt(32))

    check(1.isPrime().not())
    check(2.isPrime())
    check(17.isPrime())
    check(34.isPrime().not())
    check(101.isPrime())
    check(bigInt(127).isPrime())

    check(16L.divisors() == listOf<Long>(1, 16, 2, 8, 4)) { "Factors of 16" }
    check(12L.divisors() == listOf<Long>(1, 12, 2, 6, 3, 4)) { "Factors of 12" }
    check(36L.divisors() == listOf<Long>(1, 36, 2, 18, 3, 12, 4, 9, 6)) { "Factors of 36" }

    check(bigInt(916).modMersenne(5) == bigInt(17))
    check(bigInt(31).modMersenne(5) == bigInt(0))
    check(bigInt(23).modMersenne(5) == bigInt(23))
}