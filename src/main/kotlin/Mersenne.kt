fun main() {
    test()

    withTiming("mersenne") {
        for (number in 2..20000) {
            if (!number.isPrime()) continue
            val candidate = TWO.pow(number) - ONE
            val lucasNumber = lucasNumber(number - 1, candidate)
            if (lucasNumber == ZERO)
                println("2^$number - 1")
        }
    }
}

private val ZERO = bigInt(0)
private val ONE = bigInt(1)
private val TWO = bigInt(2)
private val FOUR = bigInt(4)

private fun lucasNumber(index: Int, modulus: BigInt): BigInt {
    if (index == 1) return FOUR
    var lucas = FOUR
    for (i in 2..index) {
        lucas = (lucas * lucas - TWO).mod(modulus)
    }
    return lucas
}

private fun test() {
    check(lucasNumber(1, bigInt(10)) == FOUR) { "lucasNumber 1" }
    check(lucasNumber(2, bigInt(7)) == ZERO)) { "lucasNumber 2" }
    check(lucasNumber(4, bigInt(13)) == bigInt(12)) { "lucasNumber 3" }
}