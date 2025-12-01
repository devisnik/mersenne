import com.google.common.math.LongMath
import kotlin.math.ln

object BigIntCalculator : Calculator {

    override fun findFactor(number: Mersenne, pow2Range: ClosedRange<Int>): Long? {
        val twoTimesP = number.exponent * 2
        val twoTimesPmod8 = twoTimesP % 8
        val minFactor = 1L shl pow2Range.start
        val maxFactor = 1L shl pow2Range.endInclusive
        val iterations = maxFactor / twoTimesP
        val firstIteration = minFactor / twoTimesP

        var candidate = firstIteration * twoTimesP + 1
        var candidateMod8 = ((firstIteration * twoTimesPmod8 + 1) % 8).toInt()

        for (k in (firstIteration + 1)..iterations) {
            candidate += twoTimesP
            candidateMod8 = (candidateMod8 + twoTimesPmod8) and 7 // mod 8
            if (candidateMod8 == 3 || candidateMod8 == 5) continue
//        if (candidate.hasSmallFactor()) continue
            if (LongMath.isPrime(candidate).not()) continue
            if (number % candidate == 0L) return candidate
        }
        return null
    }

    override fun lucasNumber(number: Mersenne): BigInt {
        var lucas = FOUR
        for (i in 2 until number.exponent) {
            lucas = (lucas * lucas - TWO) % number
        }
        return lucas
    }

    override fun pollard(number: Mersenne, bound1: Int, bound2: Int): BigInt {
        val primes = primes(bound1)
        var x = THREE.powMod(2 * number.exponent, number)
        val lnBound = ln(bound1.toDouble())
        for (prime in primes) {
            val exponent = (lnBound / ln(prime.toDouble())).toInt()
            x = x.powMod(prime.pow(exponent).toInt(), number)
        }
        val gcd = (x - ONE).gcd(number.asBigInt)
        if (gcd != ONE) return gcd

        println("$number : starting Phase 2")
        val largerPrimes = primes(bound1 + 1..bound2)
        val primePairs = largerPrimes.dropLast(1).zip(largerPrimes.drop(1))
        val maxDistance = primePairs.maxOfOrNull { p -> p.second - p.first } ?: 0

        val aPow2 = (x * x) % number
        val aPowers = buildMap(maxDistance / 2) {
            var current = ONE
            for (d in 2..maxDistance step 2) {
                current = (current * aPow2) % number
                put(d, current)
            }
        }

        val xPowFirst = x.powMod(largerPrimes.first(), number)

        var currentPower = xPowFirst
        var product = xPowFirst - ONE
        val distances = primePairs.map { p -> p.second - p.first }
        for (dist in distances) {
            currentPower = (currentPower * aPowers[dist]!!) % number
            product = (product * (currentPower - ONE)) % number
        }
        return product.gcd(number.asBigInt)
    }

    override fun test() {
        check(findFactor(Mersenne(exponent = 11)) == 23L) { "findFactor for 2^11-1" }
        check(findFactor(Mersenne(800171)) == 1600343L) { "findFactor for 2^800171-1"}

        check(lucasNumber(Mersenne(2)) == bigInt(4)) { "lucasNumber 2" }
        check(lucasNumber(Mersenne(3)) == bigInt(0)) { "2^3-1 is prime" }
        check(lucasNumber(Mersenne(5)) == bigInt(0)) { "2^5-1 is prime" }

        check(pollard(Mersenne(11), 3, bound2 = 10) == bigInt(23))
        check(pollard(Mersenne(23), 5, bound2 = 10) == bigInt(47))
    }
}