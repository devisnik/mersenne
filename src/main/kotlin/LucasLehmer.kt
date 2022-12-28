fun main() {
    test()

    work("mersenne") {
        smallPrimes()
        for (exponent in 3..10_000) {
            if (!exponent.isPrime()) continue
            schedule {
                val number = Mersenne(exponent)
//                if (findFactor(number) != null)
//                    return@schedule

                if (lucasNumber(number) == ZERO)
                    println(number)
            }
        }
    }
}


private fun findFactor(number: Mersenne): Long? {
    val doubleEx = number.exponent shl 1
    var modulus = 1L
    val maxFactor = 1L shl minOf(36, number.exponent.root())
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