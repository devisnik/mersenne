import java.util.concurrent.TimeUnit.MILLISECONDS
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.math.ln

fun main() {
    test()

    work("mersenne") {
        smallPrimes()
        var count = 0L
        for (exponent in 2..100_000) {
            if (!exponent.isPrime()) continue
            schedule {
                val number = Mersenne(exponent)
                val findFactor = findFactor(number)
                if (findFactor != null) {
                    println("$number has trial factor $findFactor")
                    return@schedule
                }

                val pollard = pollard(number, 10_000, (exponent / 25_000) * (exponent / 25_000))
                if (pollard != ONE) {
                    println("$number has pollard factor $pollard")
                    return@schedule
                }
                count += 1

                if (lucasNumber(number) == ZERO)
                    println("$number is prime")
                else
                    println("$number fails Lucas-Lehmer")
            }
        }
        println("count= $count")
    }
}

private fun pollard(number: Mersenne, bound: Int, secs: Int = 30): BigInt {
    val start = System.currentTimeMillis()
    val primes = primes(bound)
    val bigIntNumber = number.bigInt()
    var e = bigInt(2 * number.exponent)
    var x = THREE.powMod(2 * number.exponent, number)
    var count = 0
    var lastGcd = System.currentTimeMillis()
    for (prime in primes) {
        count += 1
        val exponent = (ln(bound.toDouble()) / ln(prime.toDouble())).toInt()
        for (i in 1..exponent) {
            x = x.powMod(prime, number)
        }
        if (secondsSince(lastGcd) > secs / 12) {
            lastGcd = System.currentTimeMillis()
            val gcd = (x - ONE).gcd(bigIntNumber)
            if (gcd != ONE) return gcd
        }
        if (secondsSince(start) > secs)
            break
    }
    return (x - ONE).gcd(bigIntNumber)
}

private fun secondsSince(timeStampMillis: Long) =
    SECONDS.convert(System.currentTimeMillis() - timeStampMillis, MILLISECONDS)

private fun findFactor(number: Mersenne): Long? {
    val doubleEx = number.exponent shl 1
    var modulus = 1L
    val maxFactor = 1L shl minOf(33, number.exponent.root())
    for (i in 1L..maxFactor / doubleEx) {
        modulus += doubleEx
        val mod8 = modulus and 7
        if (mod8 == 3L || mod8 == 5L) continue
        if (modulus.hasSmallFactor()) continue
        if (number.mod(modulus) == 0L) return modulus
    }
    return null
}

private fun lucasNumber(number: Mersenne): BigInt {
    var lucas = FOUR
    for (i in 2 until number.exponent) {
        lucas = (lucas.pow(2) - TWO).mod(number)
    }
    return lucas
}

private fun test() {
    check(lucasNumber(Mersenne(2)) == bigInt(4)) { "lucasNumber 2" }
    check(lucasNumber(Mersenne(3)) == bigInt(0)) { "2^3-1 is prime" }
    check(lucasNumber(Mersenne(5)) == bigInt(0)) { "2^5-1 is prime" }

    check(pollard(Mersenne(11), 1000) == bigInt(23))
    check(pollard(Mersenne(23), 1000) == bigInt(47))

    println(TWO.pow(10039).minus(ONE).mod(bigInt(45613381103L)))
    println(TWO.pow(200293).minus(ONE).mod(bigInt(11618195759L)))
}


/*

Output with optimized modulus calculation (for mod 2^p-1): all exponents 2 to 100 000

2^61 - 1
2^3 - 1
2^5 - 1
2^13 - 1
2^31 - 1
2^89 - 1
2^17 - 1
2^7 - 1
2^19 - 1
2^127 - 1
2^107 - 1
2^521 - 1
2^607 - 1
2^1279 - 1
2^2203 - 1
2^2281 - 1
2^3217 - 1
2^4253 - 1
2^4423 - 1
2^9689 - 1
2^9941 - 1
2^11213 - 1
2^19937 - 1
2^21701 - 1
2^23209 - 1
2^44497 - 1
2^86243 - 1
mersenne took PT6H17M4.208S

With trial factor finding:

2^31 - 1
2^5 - 1
2^17 - 1
2^7 - 1
2^13 - 1
2^19 - 1
2^61 - 1
2^3 - 1
2^107 - 1
2^127 - 1
2^89 - 1
2^607 - 1
2^521 - 1
2^1279 - 1
2^2203 - 1
2^2281 - 1
2^3217 - 1
2^4253 - 1
2^4423 - 1
2^9689 - 1
2^9941 - 1
2^11213 - 1
2^19937 - 1
2^21701 - 1
2^23209 - 1
2^44497 - 1
2^86243 - 1
mersenne took PT3H41.402S

 */