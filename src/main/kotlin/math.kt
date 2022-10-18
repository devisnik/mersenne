import kotlin.math.sqrt

typealias BigInt = java.math.BigInteger

fun bigInt(number: Int): BigInt = BigInt.valueOf(number.toLong())

fun Int.pow(exponent: Int): Long {
    var result : Long = 1
    for (i in 1..exponent) {
        result *= this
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

fun Long.divisors(): List<Long> {
    val divisors = mutableListOf<Long>()
    for (div: Long in 1..root()) {
        if (mod(div) == 0L) {
            divisors.add(div)
            val residue = div(div)
            if (residue != div) divisors.add(residue)
        }
    }
    return divisors
}

fun Int.root(): Int = sqrt(this.toDouble()).toInt()
fun Long.root(): Long = sqrt(this.toDouble()).toLong()


fun main() {
    check(10.pow(3) == 1000L)
    check(2.pow(10) == 1024L)

    check(17L.root() == 4L)
    check(34L.root() == 5L)
    check(256L.root() == 16L)

    check(1.isPrime().not())
    check(2.isPrime())
    check(17.isPrime())
    check(34.isPrime().not())
    check(101.isPrime())

    check(16L.divisors() == listOf<Long>(1, 16, 2, 8, 4)) { "Factors of 16" }
    check(12L.divisors() == listOf<Long>(1, 12, 2, 6, 3, 4)) { "Factors of 12" }
    check(36L.divisors() == listOf<Long>(1, 36, 2, 18, 3, 12, 4, 9, 6)) { "Factors of 36" }
}