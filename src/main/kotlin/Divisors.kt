fun main() {
    work("perfect") {
        for (number: Long in 1..10.pow(7)) {
            schedule {
                val divisors = number.divisors()
                val sumOfDivisors = divisors.sum()
                if (sumOfDivisors == 2 * number) // perfect number?
                    println("$number : $sumOfDivisors : $divisors")
            }
        }
    }
}
