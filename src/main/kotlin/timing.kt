import kotlinx.coroutines.*
import java.time.Duration

fun withTiming(name: String, block: () -> Unit) =
    System.currentTimeMillis().let { start ->
        block()
        println("$name took ${Duration.ofMillis(System.currentTimeMillis() - start)}")
    }

interface Scheduler {
    fun schedule(job: () -> Unit)
}

private class CoroutineScheduler(val scope: CoroutineScope) : Scheduler {
    val jobs = mutableListOf<Job>()
    override fun schedule(job: () -> Unit) {
        scope.launch(Dispatchers.Default) { job() }.also { jobs.add(it) }
    }

    suspend fun awaitAll() {
        jobs.joinAll()
    }
}

fun work(name: String, block: Scheduler.() -> Unit) = runBlocking {
    val start = System.currentTimeMillis()
    with(CoroutineScheduler(this)) {
        block(this)
        awaitAll()
    }
    println("$name took ${Duration.ofMillis(System.currentTimeMillis() - start)}")
}
