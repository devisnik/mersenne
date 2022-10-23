fun main() {
    work("primes") {
        for (exponent in 2..20000) {
            if (!exponent.isPrime()) continue
            schedule {
                val number = TWO.pow(exponent) - ONE
                if (number.isProbablePrime(1))
                    println("2^$exponent - 1")
            }
        }
    }
}