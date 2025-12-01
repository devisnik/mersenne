interface Calculator {

    fun findFactor(number: Mersenne, pow2Range: ClosedRange<Int> = 0..46): Long?

    fun lucasNumber(number: Mersenne): BigInt

    fun pollard(number: Mersenne, bound1: Int, bound2: Int): BigInt

    fun test()
}