class SmallPrimes(private val limit: Int) {

    private val primes = (2 .. limit)
        .asSequence()
        .filter { it.isPrime() }
        .toList()

    fun within(range: IntRange): List<Int> {
        check(range.last <= limit)
        return primes.filter { it in range }
    }
}


/*
https://en.wikipedia.org/wiki/Mersenne_prime
 */
fun main() {
    work("primes") {
        for (exponent in 2..20000) {
            if (!exponent.isPrime()) continue
            schedule {
                val number = Mersenne(exponent)
                if (number.isPrime())
                    println("$number is prime!")
            }
        }
    }
}
