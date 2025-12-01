import com.google.common.math.LongMath
import it.unich.jgmp.MPZ
import kotlin.math.ln

object GmpCalculator : Calculator {

    override fun findFactor(number: Mersenne, pow2Range: ClosedRange<Int>): Long? {
        val nMPZ = MPZ(number.asBigInt)
        val twoTimesP = number.exponent * 2
        val twoTimesPmod8 = twoTimesP % 8
        val minFactor = 1L shl pow2Range.start
        val maxFactor = 1L shl pow2Range.endInclusive
        val iterations = maxFactor / twoTimesP
        val firstIteration = minFactor / twoTimesP

        var candidate = firstIteration * twoTimesP + 1
        var candidateMod8 = ((firstIteration * twoTimesPmod8 + 1) % 8).toInt()

        val buffer = MPZ()
        for (k in (firstIteration + 1)..iterations) {
            candidate += twoTimesP
            candidateMod8 = (candidateMod8 + twoTimesPmod8) and 7 // mod 8
            if (candidateMod8 == 3 || candidateMod8 == 5) continue
//        if (candidate.hasSmallFactor()) continue
            if (LongMath.isPrime(candidate).not()) continue
            if (buffer.modUiAssign(nMPZ, candidate) == 0L) return candidate
//        if (remGmp(number, candidate, buffer) == 0L) return candidate  //--> slower
        }
        return null
    }

    override fun lucasNumber(number: Mersenne): BigInt {
        val nMPZ = MPZ(number.asBigInt)
        val lucas = MPZ(FOUR)
        val lower = MPZ()
        val upper = MPZ()
        for (i in 2 until number.exponent) {
//        lucas.mulAssign(lucas).subUiAssign(2).remAssign(number, nMPZ, lower, upper)
            lucas.powUiAssign(2).subUiAssign(2).remAssign(number, nMPZ, lower, upper)
//        lucas.powmUiAssign(2, nMPZ)
        }
        return lucas.toBigInt()
    }

    override fun pollard(number: Mersenne, bound1: Int, bound2: Int): BigInt {
        val primes = primes(bound1)
        val x = MPZ(3)
        val nMPZ = MPZ(number.asBigInt)
        val upper = MPZ()
        val lower = MPZ()
        x.powModAssign(2 * number.exponent, number, nMPZ, lower, upper)
        val lnBound = ln(bound1.toDouble())
        for (prime in primes) {
            val exponent = (lnBound / ln(prime.toDouble())).toInt()
            x.powModAssign(prime.pow(exponent).toInt(), number, nMPZ, lower, upper)
        }
        val gcd = x.subUi(1).gcd(nMPZ)
        val ONE = MPZ(1)
        if (gcd != ONE) return gcd.toBigInt()

        println("$number : starting Phase 2")
        val largerPrimes = primes(bound1 + 1..bound2)
        val primePairs = largerPrimes.dropLast(1).zip(largerPrimes.drop(1))
        val maxDistance = primePairs.maxOfOrNull { p -> p.second - p.first } ?: 0

        val aPow2 = x.mul(x).remAssign(number, nMPZ, lower, upper)
        val aPowers = HashMap<Int, MPZ>(maxDistance / 2).apply {
            var current = MPZ(1)
            for (d in 2..maxDistance step 2) {
                current = current.mul(aPow2).remAssign(number, nMPZ, lower, upper)
                put(d, current)
            }
        }

        val currentPower = MPZ(x).powModAssign(largerPrimes.first(), number, nMPZ, lower, upper)
        val product = currentPower.subUi(1)
        val factor = MPZ()
        val distances = primePairs.map { p -> p.second - p.first }
        for (dist in distances) {
            currentPower.mulAssign(aPowers[dist]!!).remAssign(number, nMPZ, lower, upper)
            product.mulAssign(factor.subUiAssign(currentPower, 1)).remAssign(number, nMPZ, lower, upper)
        }

        // clean up native side of powers map
        aPowers.clear()

        return product.gcd(nMPZ).toBigInt()
    }

    override fun test() {
        check(BigIntCalculator.findFactor(Mersenne(exponent = 11)) == 23L) { "findFactor for 2^11-1" }
        check(BigIntCalculator.findFactor(Mersenne(800171)) == 1600343L) { "findFactor for 2^800171-1"}

        check(BigIntCalculator.lucasNumber(Mersenne(2)) == bigInt(4)) { "lucasNumber 2" }
        check(BigIntCalculator.lucasNumber(Mersenne(3)) == bigInt(0)) { "2^3-1 is prime" }
        check(BigIntCalculator.lucasNumber(Mersenne(5)) == bigInt(0)) { "2^5-1 is prime" }

        check(BigIntCalculator.pollard(Mersenne(11), 3, bound2 = 10) == bigInt(23))
        check(BigIntCalculator.pollard(Mersenne(23), 5, bound2 = 10) == bigInt(47))

        // 2^484951 - 1 has pollard factor 8831524953840163488107207273250839 after 2m 58.926844417s
        check(MPZ(2).powUiAssign(484951).subUiAssign(1).mod(MPZ("8831524953840163488107207273250839")) == MPZ(0))
    }
}

private fun MPZ.toBigInt() = if (this.isZero) ZERO else this.bigInteger

