import java.time.Duration

fun withTiming(name: String, block: () -> Unit) =
    System.currentTimeMillis().let { start ->
        block()
        println("$name took ${Duration.ofMillis(System.currentTimeMillis() - start)}")
    }
