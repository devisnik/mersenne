fun main() {
    work("perfect") {
        val jobCount = 10.pow(5)
        val perJobCount = 10.pow(3)
        for (group: Long in 0..jobCount) {
            schedule {
                val baseNumber = perJobCount * group
                for (number in baseNumber + 1..baseNumber + perJobCount) {
                    val divisors = number.divisors()
                    val sumOfDivisors = divisors.sum()
                    if (sumOfDivisors == 2 * number) // perfect number?
                        println("$number : $sumOfDivisors : $divisors")
                }
            }
        }
    }
}
