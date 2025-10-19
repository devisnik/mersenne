import kotlinx.coroutines.*
import kotlin.time.ExperimentalTime
import kotlin.time.TimeSource

interface Scheduler {
    fun schedule(job: () -> Unit)
}

private class SyncScheduler : Scheduler {
    override fun schedule(job: () -> Unit) {
        job()
    }
}

private class CoroutineScheduler(val scope: CoroutineScope, limitedParallelism: Int) : Scheduler {
    val jobs = mutableListOf<Job>()

    val dispatcher = Dispatchers.Default.limitedParallelism(limitedParallelism, "work scheduler")

    override fun schedule(job: () -> Unit) {
        scope.launch(dispatcher) { job() }.also { jobs.add(it) }
    }

    suspend fun awaitAll() {
        jobs.joinAll()
    }
}

@OptIn(ExperimentalTime::class)
fun work(name: String, limitedParallelism: Int = 16, block: Scheduler.() -> Unit) = runBlocking {
    val start = TimeSource.Monotonic.markNow()
    with(CoroutineScheduler(this, limitedParallelism)) {
        block(this)
        awaitAll()
    }
    println("$name took ${start.elapsedNow()}")
}

@OptIn(ExperimentalTime::class)
fun syncWork(name: String, block: Scheduler.() -> Unit) {
    val start = TimeSource.Monotonic.markNow()
    block(SyncScheduler())
    println("$name took ${start.elapsedNow()}")
}
