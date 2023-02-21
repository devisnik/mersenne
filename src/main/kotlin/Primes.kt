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
