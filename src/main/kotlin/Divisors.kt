fun main() {
    work("perfect") {
        val jobGroups = 100L
        val groupSize = 10.pow(6)
        for (group: Long in 0..jobGroups) {
            schedule {
                val baseNumber = groupSize * group
                for (number in baseNumber + 1..baseNumber + groupSize) {
                    val divisors = number.divisors()
                    val sumOfDivisors = divisors.sum()
                    if (sumOfDivisors == 2 * number) // perfect number?
                        println("$number : $divisors")
                }
            }
        }
    }
}
