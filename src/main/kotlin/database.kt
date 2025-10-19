import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.util.Properties

fun main() {
    val driver: SqlDriver =
        JdbcSqliteDriver("jdbc:sqlite:mersenne.db", Properties(), de.devisnik.mersenne.data.Mersenne.Schema)

    val database = de.devisnik.mersenne.data.Mersenne(driver)

    println("known composites")
    database.compositeQueries.selectAll().executeAsList()
        .sortedBy { it.exponent }
        .forEach { println(it) }

    println("known primes")
    database.primeQueries.selectAll().executeAsList()
        .sortedBy { it.toInt() }
        .forEach { println(it) }
}