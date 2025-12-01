import it.unich.jgmp.MPZ
import kotlin.math.sqrt

import java.math.BigInteger
import java.lang.reflect.Method


typealias BigInt = java.math.BigInteger

fun bigInt(number: Int): BigInt = BigInt.valueOf(number.toLong())
fun bigInt(number: Long): BigInt = BigInt.valueOf(number)
fun bigInt(number: String): BigInt = BigInt(number)

val ZERO = bigInt(0)
val ONE = bigInt(1)
val TWO = bigInt(2)
val THREE = bigInt(3)
val FOUR = bigInt(4)

private val smallPrimes = SmallPrimes(1_000_000)

class Mersenne(val exponent: Int) {

    val asBigInt = TWO.pow(exponent) - ONE

    override fun toString(): String = "2^${exponent}-1"
}

fun Int.pow(exponent: Int): Long {
    check(this >= 0) { "only accepts non-negative numbers" }
    check(exponent > 0) { "only accepts non-negative exponents" }
    if (exponent == 1) return toLong()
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

fun Mersenne.isPrime(): Boolean {
    return this.asBigInt.isProbablePrime(1)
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
 * n mod 2^p-1 = [ n mod 2^p + n/2^p ] mod 2^p-1
 *
 * https://en.wikipedia.org/wiki/Lucas%E2%80%93Lehmer_primality_test#Time_complexity
 **/
tailrec operator fun BigInt.rem(number: Mersenne): BigInt {
    if (this.bitLength() <= number.exponent) return if (this == number.asBigInt) ZERO else this

    val upper = this.shiftRight(number.exponent) // n mod 2^p , the upper bits of the number (shifted right)
    val lower = this.and(number.asBigInt) // lower bits, derived by subtracting the upper bits
    return lower.add(upper) % number
}

tailrec fun MPZ.remAssign(number: Mersenne, numberMPZ: MPZ, lower: MPZ, upper: MPZ): MPZ {
    if (this < numberMPZ) return this
    if (this == numberMPZ) return this.set(0)

    upper.tdivq2ExpAssign(this, number.exponent.toLong()) // n mod 2^p , the upper bits of the number (shifted right)
    lower.tdivr2ExpAssign(this, number.exponent.toLong()) // lower bits, derived by subtracting the upper bits
    this.addAssign(lower, upper)
    return this.remAssign(number, numberMPZ, lower, upper)
}


/**
 * We check the bits of the exponent from high to low and
 * square for each bit. If the bit is set, we multiply by 2
 * additionally.
 */
operator fun Mersenne.rem(modulus: Int): Int {
    var result = 1
    for (i in 30 downTo 0) {
        result = (result * result) % modulus
        if (exponent and (1 shl i) != 0) result = (2 * result) % modulus
    }
    return (result - 1) % modulus
}

operator fun Mersenne.rem(modulus: Long): Long {
    var result: Long = 1L
    val bigIntMod = bigInt(modulus)
    val highestOneBit = 32 - exponent.countLeadingZeroBits()
    for (i in highestOneBit downTo 0) {
        if (result > Integer.MAX_VALUE) {
            val bigR = bigInt(result)
            result = bigR.pow(2).mod(bigIntMod).toLong()
        } else {
            result = (result * result) % modulus
        }
        if ((exponent and (1 shl i)) != 0) result = (result shl 1) % modulus
    }
    return (result - 1) % modulus
}

fun remGmp(number: Mersenne, modulus: Long, buffer: MPZ): Long {
    var result: Long = 1L
    val bigR = buffer
    val highestOneBit = 32 - number.exponent.countLeadingZeroBits()
    for (i in highestOneBit downTo 0) {
        if (result > Integer.MAX_VALUE) {
//            bigR.set(result)
            result = bigR.powUiAssign(result, 2).modUiAssign(modulus)
        } else {
            result = (result * result) % modulus
        }
        if ((number.exponent and (1 shl i)) != 0) result = (result shl 1) % modulus
    }
    return (result - 1) % modulus
}

fun BigInt.powMod(exponent: Int, modulus: Mersenne): BigInt {
    val highestOneBit = 32 - exponent.countLeadingZeroBits()
    var result = ONE
    for (i in highestOneBit downTo 0) {
        result = (result * result) % modulus
        if (exponent and (1 shl i) != 0) result = (this * result) % modulus
    }
    return result
}

fun MPZ.powModAssign(exponent: Int, modulus: Mersenne, mMPZ: MPZ, lower: MPZ, upper: MPZ): MPZ {
    val highestOneBit = 32 - exponent.countLeadingZeroBits()
    val result = MPZ(1)
    for (i in highestOneBit downTo 0) {
        result.mulAssign(result).remAssign(modulus, mMPZ, lower, upper)
        if (exponent and (1 shl i) != 0) result.mulAssign(this).remAssign(modulus, mMPZ, lower, upper)
    }
    return this.set(result)
}

private val candidates = smallPrimes.within(2..5_000)
fun Long.hasSmallFactor(): Boolean {
    val half =
        this // poor approx for sqrt(this), we expect "this" to be large numbers mostly, just guard for small here
    for (prime in candidates) {
        if (half < prime && this % prime == 0L) return true
    }
    return false
}

fun primes(upperBound: Int): List<Int> = smallPrimes.within(2..upperBound)
fun primes(range: IntRange): List<Int> = smallPrimes.within(range)

fun callPrivateBigIntegerSquare(value: BigInteger): BigInteger {
    try {
        // 1. Get the Class object for BigInteger
        val clazz: Class<BigInteger> = BigInteger::class.java

        // 2. Get the Method object for the private 'square' method
        //    The 'square' method takes no arguments (hence the empty Array)
        val squareMethod: Method = clazz.getDeclaredMethod("square")

        // 3. Make the private method accessible
        //    This is the step that bypasses the access check
        squareMethod.isAccessible = true

        // 4. Invoke the method on the specific BigInteger instance
        //    The first argument is the instance (receiver), the second is the array of arguments (which is empty)
        val result = squareMethod.invoke(value) as BigInteger

        // 5. Return the result
        return result

    } catch (e: Exception) {
        // Handle any exceptions that occur during reflection (e.g., NoSuchMethodException, IllegalAccessException, InvocationTargetException)
        println("Error calling private method: ${e.message}")
        throw e
    }
}

fun setUpPrivateBigIntegerSquare(): Method {
    // 1. Get the Class object for BigInteger
    val clazz: Class<BigInteger> = BigInteger::class.java

    // 2. Get the Method object for the private 'square' method
    //    The 'square' method takes no arguments (hence the empty Array)
    val squareMethod: Method = clazz.getDeclaredMethod("square")

    // 3. Make the private method accessible
    //    This is the step that bypasses the access check
    squareMethod.isAccessible = true

    return squareMethod
}

val squarer = setUpPrivateBigIntegerSquare()

fun BigInt.square(): BigInt = squarer.invoke(this) as BigInt

fun main() {

    // converting native zero to bigInteger crashes
    // println(MPZ(0).bigInteger)

    val number = BigInteger.valueOf(123)
    val squaredNumber = callPrivateBigIntegerSquare(number)

    println("Original Number: $number")
    println("Squared via Reflection: $squaredNumber")
    println("Expected Value: ${number.multiply(number)}") // Public, safe way to calculate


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

    check(bigInt(916) % Mersenne(5) == bigInt(17))
    check(bigInt(31) % Mersenne(5) == bigInt(0))
    check(bigInt(23) % Mersenne(5) == bigInt(23))

    check(Mersenne(5) % 5 == 1)
    check(Mersenne(7) % 5 == 2)
    check(Mersenne(11) % 23 == 0) // 2^11 - 1 = 23 * 89
    check(Mersenne(11) % 89 == 0) // 2^11 - 1 = 23 * 89
    check(Mersenne(23) % 47 == 0) // 2^23 - 1 is divisible by 47
    check(Mersenne(29) % 233 == 0) // 2^29 - 1 is divisible by 233

    check(bigInt(10).powMod(2, Mersenne(5)).toInt() == 100 % 31)
    check(bigInt(10).powMod(2, Mersenne(2)).toInt() == 100 % 3)
    check(bigInt(10).powMod(1, Mersenne(2)).toInt() == 10 % 3)
    check(bigInt(10).powMod(1000, Mersenne(2)).toInt() == 1)

    check(TWO.pow(110503).minus(ONE).mod(bigInt(141664847L)).toLong() == Mersenne(110503).rem(141664847L))

    val test = (bigInt("5371017330800425915000823958607") - ONE).div(TWO * bigInt(347437))
    println(test)

    // 2^389231 - 1 has pollard factor 7474218883218200127859744542151 after 3m 11.412346833s
    check(Mersenne(389231).asBigInt.mod(bigInt("7474218883218200127859744542151")) == bigInt(0))

    // 2^414107 - 1 has pollard factor 2716057609264708633 after 1m 36.260472542s
    check(Mersenne(414107).asBigInt.mod(bigInt("2716057609264708633")) == bigInt(0))

    // 2^484951 - 1 has pollard factor 8831524953840163488107207273250839 after 2m 58.926844417s
    check(Mersenne(484951).asBigInt.mod(bigInt("8831524953840163488107207273250839")) == bigInt(0))

    // 2^500587-1 has pollard factor 137888466395315936990635613921119 after 15.2s
    // 2^501463-1 has pollard factor 72781584861445177938183100013999 after 42.1s
    // 2^503407-1 has pollard factor 161801248231177097904042856480702159087 after 105.6s
    // 2^512821-1 has pollard factor 5518304881796044612179724264585129 after 111.9s
    // 2^586073-1 has pollard factor 35599230858147660622427631686502199 after 120.1s
    // 2^591161-1 has pollard factor 200742386581706383861079655297179519 after 125.0s
    // 2^596803-1 has pollard factor 3217656714500133388220140596938325764641 after 122.6s
    // 2^558091-1 has pollard factor 2167511479095171228050464958607924206647066840463 after 40.8s
    // 2^532537-1 has pollard factor 7648201704149000093583556061298494083441 after 116.8s
    // 2^632327-1 has pollard factor 1135940486433790748674939552378583 after 142.4s
    // 2^638023-1 has pollard factor 435053186380352304658122740782592239 after 73.3s
    // 2^667691-1 has pollard factor 525641487935049882481202864180001916788197358287 after 160.5s
    // 2^672317-1 has pollard factor 1041007090645087812048937583382031203247 after 148.2s
    // 2^683453-1 has pollard factor 1715406527677984449999369711624139627591 after 68.5s
    // 2^739439-1 has pollard factor 17212412689932777480238687432200049 after 167.5s
    // 2^807479-1 has pollard factor 1555987463052712970013239056279807327 after 204.8s
    // 2^926423-1 has pollard factor 2654440991007935822823140629300655762137543 after 220.3s
    // 2^947119-1 has pollard factor 151280413048281777615769323712161637055207 after 227.3s
    // 2^964897-1 has pollard factor 10382857880845122488540675408087762632743329705073364580777807 after 221.1s
    // 2^971051-1 has pollard factor 27749479743310333888032824316930465031 after 231.9s
    // 2^976909-1 has pollard factor 3202085856519934974918638092735085087 after 218.3s
    // 2^986729-1 has pollard factor 34350248839158386365228769981161 after 121.2s

    check(Mersenne(800171).asBigInt.mod(bigInt("1600343")) == bigInt(0))
}
