fun main() {
    withTiming("divisors") {
        for (number: Long in 1..10.pow(8)) {
            val divisors = number.divisors()
            val sumOfDivisors = divisors.sum()
            if (sumOfDivisors == 2 * number) // perfect number?
                println("$number : $sumOfDivisors : $divisors")
        }
    }
}
