@file:OptIn(ExperimentalTime::class)

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.google.common.math.LongMath
import de.devisnik.mersenne.data.Composite
import de.devisnik.mersenne.data.Prime
import de.devisnik.mersenne.data.TrialFactoring
import de.devisnik.mersenne.data.TrialPollard
import it.unich.jgmp.MPZ
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.math.ln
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

//    if (runPollard) {
//        // JGmp provides some memory management facilities, slows down execution though, so we try to avoid it
//        AllocationMonitor.setDebugLevel(1)
//        AllocationMonitor.enable()
//    }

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
                            val factor = findFactor(number, (trialedPow2..maxPow2))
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
                        when (val pollard = pollardGmp(number, bound1, bound2)) {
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
                        if (lucasNumberGmp(number) == ZERO) {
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

/**
 * https://www.rieselprime.de/ziki/P-1_factorization_method
 */
private fun pollard(number: Mersenne, bound: Int): BigInt {
    val primes = primes(bound)
    var x = THREE.powMod(2 * number.exponent, number)
    val lnBound = ln(bound.toDouble())
    for (prime in primes) {
        val exponent = (lnBound / ln(prime.toDouble())).toInt()
        x = x.powMod(prime.pow(exponent).toInt(), number)
    }
    return (x - ONE).gcd(number.asBigInt)
}

private fun pollard(number: Mersenne, bound1: Int, bound2: Int): BigInt {
    val primes = primes(bound1)
    var x = THREE.powMod(2 * number.exponent, number)
    val lnBound = ln(bound1.toDouble())
    for (prime in primes) {
        val exponent = (lnBound / ln(prime.toDouble())).toInt()
        x = x.powMod(prime.pow(exponent).toInt(), number)
    }
    val gcd = (x - ONE).gcd(number.asBigInt)
    if (gcd != ONE) return gcd

    println("$number : starting Phase 2")
    val largerPrimes = primes(bound1 + 1..bound2)
    val primePairs = largerPrimes.dropLast(1).zip(largerPrimes.drop(1))
    val maxDistance = primePairs.maxOfOrNull { p -> p.second - p.first } ?: 0

    val aPow2 = (x * x) % number
    val aPowers = buildMap(maxDistance / 2) {
        var current = ONE
        for (d in 2..maxDistance step 2) {
            current = (current * aPow2) % number
            put(d, current)
        }
    }

    val xPowFirst = x.powMod(largerPrimes.first(), number)

    var currentPower = xPowFirst
    var product = xPowFirst - ONE
    val distances = primePairs.map { p -> p.second - p.first }
    for (dist in distances) {
        currentPower = (currentPower * aPowers[dist]!!) % number
        product = (product * (currentPower - ONE)) % number
    }
    return product.gcd(number.asBigInt)
}

private fun pollardGmp(number: Mersenne, bound1: Int, bound2: Int): BigInt {
    val primes = primes(bound1)
    val x = MPZ(3)
    val nMPZ = MPZ(number.asBigInt)
    val upper = MPZ()
    val lower = MPZ()
    x.powModAssign(2 * number.exponent, number, nMPZ, lower, upper)
    val lnBound = ln(bound1.toDouble())
    for (prime in primes) {
        val exponent = (lnBound / ln(prime.toDouble())).toInt()
        x.powModAssign(prime.pow(exponent).toInt(), number, nMPZ, lower, upper)
    }
    val gcd = x.subUi(1).gcd(nMPZ)
    val ONE = MPZ(1)
    if (gcd != ONE) return gcd.toBigInt()

    println("$number : starting Phase 2")
    val largerPrimes = primes(bound1 + 1..bound2)
    val primePairs = largerPrimes.dropLast(1).zip(largerPrimes.drop(1))
    val maxDistance = primePairs.maxOfOrNull { p -> p.second - p.first } ?: 0

    val aPow2 = x.mul(x).remAssign(number, nMPZ, lower, upper)
    val aPowers = HashMap<Int, MPZ>(maxDistance / 2).apply {
        var current = MPZ(1)
        for (d in 2..maxDistance step 2) {
            current = current.mul(aPow2).remAssign(number, nMPZ, lower, upper)
            put(d, current)
        }
    }

    val currentPower = MPZ(x).powModAssign(largerPrimes.first(), number, nMPZ, lower, upper)
    val product = currentPower.subUi(1)
    val factor = MPZ()
    val distances = primePairs.map { p -> p.second - p.first }
    for (dist in distances) {
        currentPower.mulAssign(aPowers[dist]!!).remAssign(number, nMPZ, lower, upper)
        product.mulAssign(factor.subUiAssign(currentPower, 1)).remAssign(number, nMPZ, lower, upper)
    }

    // clean up native side of powers map
    // val powersArray = aPowers.map { it.value.native }.toTypedArray()
    aPowers.clear()
    // trying to de-allocate native memory, still leads to crash
    //    LibGmp.mpz_clears(*powersArray)

    return product.gcd(nMPZ).toBigInt()
}

// all factors of 2^p -1 are of the form 2*k*p +1
private fun findFactor(number: Mersenne, pow2Range: ClosedRange<Int> = 0..46): Long? {
    val twoTimesP = number.exponent * 2
    val twoTimesPmod8 = twoTimesP % 8
    val minFactor = 1L shl pow2Range.start
    val maxFactor = 1L shl pow2Range.endInclusive
    val iterations = maxFactor / twoTimesP
    val firstIteration = minFactor / twoTimesP

    var candidate = firstIteration * twoTimesP + 1
    var candidateMod8 = ((firstIteration * twoTimesPmod8 + 1) % 8).toInt()

    for (k in (firstIteration + 1)..iterations) {
        candidate += twoTimesP
        candidateMod8 = (candidateMod8 + twoTimesPmod8) and 7 // mod 8
        if (candidateMod8 == 3 || candidateMod8 == 5) continue
//        if (candidate.hasSmallFactor()) continue
        if (LongMath.isPrime(candidate).not()) continue
        if (number % candidate == 0L) return candidate
    }
    return null
}
// all factors of 2^p -1 are of the form 2*k*p +1
// Note: using GMP is slower than the regular one fully relying on BigInteger
private fun findFactorGmp(number: Mersenne, pow2Range: ClosedRange<Int> = 0..46): Long? {
    val nMPZ = MPZ(number.asBigInt)
    val twoTimesP = number.exponent * 2
    val twoTimesPmod8 = twoTimesP % 8
    val minFactor = 1L shl pow2Range.start
    val maxFactor = 1L shl pow2Range.endInclusive
    val iterations = maxFactor / twoTimesP
    val firstIteration = minFactor / twoTimesP

    var candidate = firstIteration * twoTimesP + 1
    var candidateMod8 = ((firstIteration * twoTimesPmod8 + 1) % 8).toInt()

    val buffer = MPZ()
    for (k in (firstIteration + 1)..iterations) {
        candidate += twoTimesP
        candidateMod8 = (candidateMod8 + twoTimesPmod8) and 7 // mod 8
        if (candidateMod8 == 3 || candidateMod8 == 5) continue
//        if (candidate.hasSmallFactor()) continue
        if (LongMath.isPrime(candidate).not()) continue
        if (buffer.modUiAssign(nMPZ, candidate) == 0L) return candidate
//        if (remGmp(number, candidate, buffer) == 0L) return candidate  //--> slower
    }
    return null
}

private fun lucasNumber(number: Mersenne): BigInt {
    var lucas = FOUR
    for (i in 2 until number.exponent) {
        lucas = (lucas * lucas - TWO) % number
    }
    return lucas
}

private fun lucasNumberGmp(number: Mersenne): BigInt {
    val nMPZ = MPZ(number.asBigInt)
    val lucas = MPZ(FOUR)
    val lower = MPZ()
    val upper = MPZ()
    for (i in 2 until number.exponent) {
//        lucas.mulAssign(lucas).subUiAssign(2).remAssign(number, nMPZ, lower, upper)
        lucas.powUiAssign(2).subUiAssign(2).remAssign(number, nMPZ, lower, upper)
//        lucas.powmUiAssign(2, nMPZ)
    }
    return lucas.toBigInt()
}

fun MPZ.toBigInt() = if (this.isZero) ZERO else this.bigInteger

private fun test() {
    check(findFactor(Mersenne(exponent = 11)) == 23L) { "findFactor for 2^11-1" }
    check(findFactor(Mersenne(800171)) == 1600343L) { "findFactor for 2^800171-1"}

    check(lucasNumber(Mersenne(2)) == bigInt(4)) { "lucasNumber 2" }
    check(lucasNumber(Mersenne(3)) == bigInt(0)) { "2^3-1 is prime" }
    check(lucasNumber(Mersenne(5)) == bigInt(0)) { "2^5-1 is prime" }

    check(pollard(Mersenne(11), 3) == bigInt(23))
    check(pollard(Mersenne(23), 5) == bigInt(47))

    check(Mersenne(70999).asBigInt.mod(bigInt(2281197871L)).toLong() == Mersenne(70999) % 2281197871L)
    check(Mersenne(52027).asBigInt.mod(bigInt(4101808681L)).toLong() == Mersenne(52027) % 4101808681L)

    callPrivateBigIntegerSquare(bigInt(33))

    // 2^484951 - 1 has pollard factor 8831524953840163488107207273250839 after 2m 58.926844417s
    check(MPZ(2).powUiAssign(484951).subUiAssign(1).mod(MPZ("8831524953840163488107207273250839")) == MPZ(0))
}


/*

All measure on Apple M1 Mac (not considering latest improvements and GMP usage.

Output with optimized modulus calculation (for mod 2^p-1): all exponents 2 to 100 000

2^61 - 1
2^3 - 1
2^5 - 1
2^13 - 1
2^31 - 1
2^89 - 1
2^17 - 1
2^7 - 1
2^19 - 1
2^127 - 1
2^107 - 1
2^521 - 1
2^607 - 1
2^1279 - 1
2^2203 - 1
2^2281 - 1
2^3217 - 1
2^4253 - 1
2^4423 - 1
2^9689 - 1
2^9941 - 1
2^11213 - 1
2^19937 - 1
2^21701 - 1
2^23209 - 1
2^44497 - 1
2^86243 - 1
mersenne took PT6H17M4.208S

With trial factor finding:

2^31 - 1
2^5 - 1
2^17 - 1
2^7 - 1
2^13 - 1
2^19 - 1
2^61 - 1
2^3 - 1
2^107 - 1
2^127 - 1
2^89 - 1
2^607 - 1
2^521 - 1
2^1279 - 1
2^2203 - 1
2^2281 - 1
2^3217 - 1
2^4253 - 1
2^4423 - 1
2^9689 - 1
2^9941 - 1
2^11213 - 1
2^19937 - 1
2^21701 - 1
2^23209 - 1
2^44497 - 1
2^86243 - 1
mersenne took PT3H41.402S


Run Lucas-Lehmer test on every first prime in the range of 10_000 to gauge how long it takes:

2^10007 - 1 fails Lucas-Lehmer after 789.981416ms
2^20011 - 1 fails Lucas-Lehmer after 2.294820750s
2^30011 - 1 fails Lucas-Lehmer after 4.957616166s
2^40013 - 1 fails Lucas-Lehmer after 9.284548s
2^50021 - 1 fails Lucas-Lehmer after 15.799793500s
2^60029 - 1 fails Lucas-Lehmer after 24.524322875s
2^70039 - 1 fails Lucas-Lehmer after 35.984707583s
2^80039 - 1 fails Lucas-Lehmer after 48.797213s
2^90053 - 1 fails Lucas-Lehmer after 1m 5.128600625s
2^100057 - 1 fails Lucas-Lehmer after 1m 24.449691541s
2^110059 - 1 fails Lucas-Lehmer after 1m 44.013905583s
2^120067 - 1 fails Lucas-Lehmer after 2m 8.073441541s
2^130069 - 1 fails Lucas-Lehmer after 2m 34.505431417s
2^140069 - 1 fails Lucas-Lehmer after 3m 6.404659708s
2^150077 - 1 fails Lucas-Lehmer after 3m 42.438195375s
2^160079 - 1 fails Lucas-Lehmer after 4m 20.978013833s
2^170081 - 1 fails Lucas-Lehmer after 5m 7.198424750s
2^180097 - 1 fails Lucas-Lehmer after 5m 52.215389958s
2^190097 - 1 fails Lucas-Lehmer after 6m 53.173150875s
2^200117 - 1 fails Lucas-Lehmer after 7m 44.494910709s
2^210127 - 1 fails Lucas-Lehmer after 8m 44.272082542s
2^220141 - 1 fails Lucas-Lehmer after 9m 46.561774291s
2^230143 - 1 fails Lucas-Lehmer after 10m 54.277682s
2^240151 - 1 fails Lucas-Lehmer after 12m 10.320662500s
2^250153 - 1 fails Lucas-Lehmer after 13m 23.539461584s
2^260171 - 1 fails Lucas-Lehmer after 14m 47.678904250s
2^270191 - 1 fails Lucas-Lehmer after 16m 14.381481833s
2^280199 - 1 fails Lucas-Lehmer after 17m 47.026863417s
2^290201 - 1 fails Lucas-Lehmer after 19m 23.074003500s
2^300221 - 1 fails Lucas-Lehmer after 21m 2.167214250s
2^310223 - 1 fails Lucas-Lehmer after 22m 55.948738833s
2^320237 - 1 fails Lucas-Lehmer after 24m 44.342779041s
2^330241 - 1 fails Lucas-Lehmer after 26m 4.312319375s
2^340261 - 1 fails Lucas-Lehmer after 28m 10.807053959s
2^350281 - 1 fails Lucas-Lehmer after 30m 11.873127458s
2^360287 - 1 fails Lucas-Lehmer after 32m 30.569570041s
2^370373 - 1 fails Lucas-Lehmer after 34m 36.442834292s
2^380377 - 1 fails Lucas-Lehmer after 37m 3.435897542s
2^390389 - 1 fails Lucas-Lehmer after 39m 13.829165708s
2^400391 - 1 fails Lucas-Lehmer after 41m 51.231409125s
2^410393 - 1 fails Lucas-Lehmer after 44m 28.912621458s
2^420397 - 1 fails Lucas-Lehmer after 47m 18.012355625s
2^430411 - 1 fails Lucas-Lehmer after 50m 6.251380667s
2^440431 - 1 fails Lucas-Lehmer after 53m 1.484639916s
2^450431 - 1 fails Lucas-Lehmer after 55m 51.511671042s
2^460451 - 1 fails Lucas-Lehmer after 58m 57.818465625s
2^470453 - 1 fails Lucas-Lehmer after 1h 2m 11.546724667s
2^480461 - 1 fails Lucas-Lehmer after 1h 5m 22.849850417s
2^490463 - 1 fails Lucas-Lehmer after 1h 9m 2.451445125s
2^500471 - 1 fails Lucas-Lehmer after 1h 12m 36.239451500s
2^510481 - 1 fails Lucas-Lehmer after 1h 16m 26.887406250s
2^520529 - 1 fails Lucas-Lehmer after 1h 19m 59.628618667s
2^530531 - 1 fails Lucas-Lehmer after 1h 24m 19.120429250s
2^540539 - 1 fails Lucas-Lehmer after 1h 27m 52.937540500s
2^550541 - 1 fails Lucas-Lehmer after 1h 32m 41.355901166s
2^560543 - 1 fails Lucas-Lehmer after 1h 38m 59.120672291s
2^570547 - 1 fails Lucas-Lehmer after 1h 43m 28.878585666s
2^580549 - 1 fails Lucas-Lehmer after 1h 48m 13.681800042s
2^590567 - 1 fails Lucas-Lehmer after 1h 52m 28.598256042s
2^600569 - 1 fails Lucas-Lehmer after 1h 56m 55.870561958s
2^610579 - 1 fails Lucas-Lehmer after 2h 1m 35.262600750s
2^620579 - 1 fails Lucas-Lehmer after 2h 6m 30.910644416s
2^630583 - 1 fails Lucas-Lehmer after 2h 12m 7.527484416s
2^640583 - 1 fails Lucas-Lehmer after 2h 17m 45.399036791s
2^650591 - 1 fails Lucas-Lehmer after 2h 22m 35.353755917s
2^660593 - 1 fails Lucas-Lehmer after 2h 28m 9.122919416s
2^670597 - 1 fails Lucas-Lehmer after 2h 33m 21.973973084s
2^680597 - 1 fails Lucas-Lehmer after 2h 37m 40.976084083s
2^690607 - 1 fails Lucas-Lehmer after 2h 44m 34.712745375s
2^700627 - 1 fails Lucas-Lehmer after 2h 50m 31.163657667s
2^710627 - 1 fails Lucas-Lehmer after 2h 55m 23.690902584s
2^720653 - 1 fails Lucas-Lehmer after 3h 2m 20.130688s
2^730663 - 1 fails Lucas-Lehmer after 3h 8m 33.640543583s
2^740671 - 1 fails Lucas-Lehmer after 3h 13m 23.773567041s
2^750679 - 1 fails Lucas-Lehmer after 3h 19m 55.805637583s
2^760693 - 1 fails Lucas-Lehmer after 3h 27m 37.473277834s
2^770741 - 1 fails Lucas-Lehmer after 3h 33m 55.240815875s
2^780799 - 1 fails Lucas-Lehmer after 3h 41m 3.817009583s
2^790817 - 1 fails Lucas-Lehmer after 3h 49m 9.762445500s
 */
