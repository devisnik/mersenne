@file:OptIn(ExperimentalTime::class)

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import de.devisnik.mersenne.data.Composite
import de.devisnik.mersenne.data.Prime
import de.devisnik.mersenne.data.TrialFactoring
import de.devisnik.mersenne.data.TrialPollard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.ExperimentalTime
import kotlin.time.TimeSource

/*
https://en.wikipedia.org/wiki/Mersenne_prime
https://en.wikipedia.org/wiki/Lucas%E2%80%93Lehmer_primality_test
https://www.mersenne.org/
 */

fun main() {
    test()

//    println(findFactor(Mersenne(800171), 0..30))
//    return

//    val now = TimeSource.Monotonic.markNow()
//    println("fac of findFactor: ${findFactor(Mersenne(512641), 0..47)}")
//    println(now.elapsedNow())
//    println("fac of findFactorGmp: ${findFactorGmp(Mersenne(512641), 0..47)}")
//    println(now.elapsedNow())
//    println("fac of findFactor: ${findFactor(Mersenne(512747), 0..47)}")
//    println(now.elapsedNow())
//    println("fac of findFactorGmp: ${findFactorGmp(Mersenne(512747), 0..47)}")
//    println(now.elapsedNow())
//    return

    // 2^414107 - 1 has pollard factor 2716057609264708633 after 1m 36.260472542s
//    val mersenne = Mersenne(484951)
//
//    val startMeasure = TimeSource.Monotonic.markNow()
//
//    println("starting poll for $mersenne")
//    val poll = pollard(mersenne, 5000, 100_000)
//    println("poll = $poll after ${startMeasure.elapsedNow()}")
//
//    println("starting pollGmp for $mersenne")
//    val pollgmp = pollardGmp(mersenne, 5000, 100_000)
//    println("pollGmp = $pollgmp after ${startMeasure.elapsedNow()}")
//
//    check(poll == pollgmp)
//
//    return

//    println("0 conversion ${MPZ(0).toBigInt()}")
//    println("0 conversion ${MPZ(1).toBigInt()}")
//
//    val rem = MPZ(300).remAssign(Mersenne(3), MPZ(2).powUiAssign(3).subUiAssign(1), MPZ(), MPZ())
//    println("rem = $rem")
//
//    val mersenne = Mersenne(44497)
//
//    val startMeasure = TimeSource.Monotonic.markNow()
//    val bigIntLucas = lucasNumber(mersenne)
//    println(bigIntLucas)
//    println(startMeasure.elapsedNow())
//
//    val gmpLucas = lucasNumberGmp(mersenne)
//    println(gmpLucas)
//
//    check(bigIntLucas == gmpLucas)
//    println(startMeasure.elapsedNow())
//
//    return

    val driver: SqlDriver = JdbcSqliteDriver(
        url = "jdbc:sqlite:mersenne.db",
        properties = java.util.Properties(),
        schema = de.devisnik.mersenne.data.Mersenne.Schema,
    )

    val database = de.devisnik.mersenne.data.Mersenne(driver)
    val knownComposites = database.compositeQueries.selectAll().executeAsList().map { it.exponent.toInt() }
    val knownPrimes = database.primeQueries.selectAll().executeAsList().map { it.toInt() }
    val trialedFactors = database.trialFactoringQueries.selectAll().executeAsList()
    val trialedPollards = database.trialPollardQueries.selectAll().executeAsList()

    val runFindFactor = false
    val runPollard = false
    val runLucasLehmer = true

    val calculator = object : Calculator {
        override fun findFactor(number: Mersenne, pow2Range: ClosedRange<Int>): Long? {
            return BigIntCalculator.findFactor(number, pow2Range)
        }

        override fun lucasNumber(number: Mersenne): BigInt {
            return GmpCalculator.lucasNumber(number)
        }

        override fun pollard(number: Mersenne, bound1: Int, bound2: Int): BigInt {
            return GmpCalculator.pollard(number, bound1, bound2)
        }

        override fun test() {
            BigIntCalculator.test()
            GmpCalculator.test()
        }
    }

    calculator.test()

    runBlocking(Dispatchers.Default.limitedParallelism(4, "work scheduler")) {
        (900_000..1_000_000)
            .asFlow()
            .filter { n -> n.isPrime() }
            .filter { n -> knownPrimes.contains(n).not() }
            .filter { n -> knownComposites.contains(n).not() }
            .collect { exponent ->
                launch {
                    val number = Mersenne(exponent)
                    println("$number :  start computing")

                    val start = TimeSource.Monotonic.markNow()

                    if (runFindFactor) {
                        val maxPow2 = 49
                        val trialedPow2 = trialedFactors
                            .filter { f -> f.exponent.toInt() == exponent }
                            .maxOfOrNull { f -> f.maxPower.toInt() }
                            ?: 0
                        if (exponent > 10_000) {
                            println("starting trial-factoring of $number in 2^$trialedPow2 .. 2^$maxPow2")
                            val factor = calculator.findFactor(number, (trialedPow2..maxPow2))
                            if (factor != null) {
                                println(">>>>> $number has trial factor $factor after ${start.elapsedNow().formatted()}")
                                database.reportComposite(exponent, "trial-factor", factor.toString())
                                return@launch
                            } else {
                                println("$number fails trial-factoring after ${start.elapsedNow().formatted()}")
                                database.reportFailedTrialFactoring(exponent, maxPow2)
                            }
                        }
                    }

                    if (runPollard) {
                        val bound1 = 40_000
                        val bound2 = 500_000

                        val testedBound = trialedPollards
                            .filter { it.exponent.toInt() == exponent }
                            .maxOfOrNull { it.bound1 }
                            ?: 0

                        if (testedBound >= bound1) {
                            println("$number known to fail pollard with bound up to $testedBound")
                            return@launch
                        }
                        when (val pollard = calculator.pollard(number, bound1, bound2)) {
                            number.asBigInt -> {
                                println("$number: the chosen bound $bound1 is too large")
                                return@launch
                            }

                            ONE -> println("$number fails pollard after ${start.elapsedNow().formatted()}")
                            else -> {
                                println(">>>>> $number has pollard factor $pollard after ${start.elapsedNow().formatted()}")
                                database.reportComposite(exponent, "pollard", pollard.toString())
                                return@launch
                            }
                        }
                        database.reportFailedTrialPollard(exponent, bound1, bound2)
                    }

                    if (runLucasLehmer) {
                        if (calculator.lucasNumber(number) == ZERO) {
                            println(">>>>> $number is prime after ${start.elapsedNow().formatted()}")
                            database.reportPrime(exponent)
                        } else {
                            println("$number fails Lucas-Lehmer after ${start.elapsedNow().formatted()}")
                            database.reportComposite(exponent, "lucas-lehmer-gmp")
                        }
                    }
                }
            }
    }
}

private fun Duration.formatted() = toString(DurationUnit.SECONDS, 1)

private fun de.devisnik.mersenne.data.Mersenne.reportComposite(exponent: Int, method: String, factor: String? = null) {
    compositeQueries.insert(Composite(exponent.toLong(), method, factor))
}

private fun de.devisnik.mersenne.data.Mersenne.reportPrime(exponent: Int) {
    primeQueries.insert(Prime(exponent.toLong()))
}

private fun de.devisnik.mersenne.data.Mersenne.reportFailedTrialFactoring(exponent: Int, maxPow2: Int) {
    trialFactoringQueries.insert(TrialFactoring(exponent = exponent.toLong(), maxPower = maxPow2.toLong()))
}

private fun de.devisnik.mersenne.data.Mersenne.reportFailedTrialPollard(
    exponent: Int,
    bound1: Int,
    bound2: Int? = null
) {
    trialPollardQueries.insert(TrialPollard(exponent = exponent.toLong(), bound1.toLong(), bound2?.toLong()))
}

private fun test() {
    check(Mersenne(70999).asBigInt.mod(bigInt(2281197871L)).toLong() == Mersenne(70999) % 2281197871L)
    check(Mersenne(52027).asBigInt.mod(bigInt(4101808681L)).toLong() == Mersenne(52027) % 4101808681L)

    callPrivateBigIntegerSquare(bigInt(33))
}
