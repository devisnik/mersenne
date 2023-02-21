/*
https://en.wikipedia.org/wiki/Perfect_number
 */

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


/*
Output:
6 : [1, 6, 2, 3]
28 : [1, 28, 2, 14, 4, 7]
496 : [1, 496, 2, 248, 4, 124, 8, 62, 16, 31]
8128 : [1, 8128, 2, 4064, 4, 2032, 8, 1016, 16, 508, 32, 254, 64, 127]
33550336 : [1, 33550336, 2, 16775168, 4, 8387584, 8, 4193792, 16, 2096896, 32, 1048448, 64, 524224, 128, 262112, 256, 131056, 512, 65528, 1024, 32764, 2048, 16382, 4096, 8191]

From investigating, we see that these numbers are of the form 2^p * q,
where q is some prime number.

Let's write this as 2^(p-1) * q such that the sum of its divisors
will be 2 * 2^(p-1) * q = 2^p * q

The divisors of 2^(p-1) * q are:
1,  2,  4,  8,  16, .... , 2^(p-1)
q, 2q, 4q, 8q, 16q, .... , 2^(p-1) * q

Since the sum of the divisors is 2^p * q we conclude:

 q+1  + 2q+2   + 4q+4   + ....  + 2^(p-1)q+2^(p-1)  = 2^p * q
(q+1) + 2(q+1) + 4(q+1) + ....  + 2^(p-1)(q+1)      = 2^p * q
(q+1) * [ 1 + 2 + 4 +     ....  + 2^(p-1) ]         = 2^p * q
(q+1) * ( 2^p - 1 )                                 = 2^p * q
2^p * q + 2^p - q - 1                               = 2^p * q
          2^p - q - 1                               = 0
          2^p - 1                                   = q

So the number is of the form: 2^(p-1)*(2^p-1) with 2^p -1 being a prime number.

When 2^p - 1 is prime, it is called a MERSENNE prime number.
(p must be a prime in this case as well)

Conclusion:
Whenever we find a prime p such that 2^p -1 is a prime as well,
then (2^p -1) * 2^(p-1) is a perfect number.

 */
