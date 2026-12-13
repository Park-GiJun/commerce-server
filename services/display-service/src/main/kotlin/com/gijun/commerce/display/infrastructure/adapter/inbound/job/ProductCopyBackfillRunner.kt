package com.gijun.commerce.display.infrastructure.adapter.inbound.job

import com.gijun.commerce.display.application.dto.command.BackfillProductCopiesCommand
import com.gijun.commerce.display.application.port.inbound.BackfillProductCopiesUseCase
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.Duration
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.springframework.context.SmartLifecycle

private val log = KotlinLogging.logger {}

class ProductCopyBackfillRunner(
    private val backfillProductCopiesUseCase: BackfillProductCopiesUseCase,
    private val pageSize: Int,
    private val retryInterval: Duration,
) : SmartLifecycle {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineName("product-copy-backfill"))
    private val failures = AtomicLong()

    @Volatile
    private var completed = false

    @Volatile
    private var job: Job? = null

    val failureCount: Long get() = failures.get()

    val isCompleted: Boolean get() = completed

    @Synchronized
    override fun start() {
        if (job?.isActive == true) return
        job = scope.launch { loop() }
    }

    @Synchronized
    override fun stop() {
        val running = job ?: return
        runBlocking { running.cancelAndJoin() }
        job = null
    }

    override fun isRunning(): Boolean = job?.isActive == true

    suspend fun join() {
        job?.join()
    }

    private suspend fun loop() {
        val command = BackfillProductCopiesCommand(pageSize)
        while (currentCoroutineContext().isActive && !completed) {
            try {
                val result = backfillProductCopiesUseCase.backfillNextPage(command)
                completed = result.completed
                if (result.completed) log.info { "상품 사본 채우기가 끝났다" }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                failures.incrementAndGet()
                log.warn(failure) { "상품 사본 채우기 실패. ${retryInterval.toSeconds()}초 뒤 같은 커서로 다시 한다" }
                delay(retryInterval.toMillis())
            }
        }
    }
}
