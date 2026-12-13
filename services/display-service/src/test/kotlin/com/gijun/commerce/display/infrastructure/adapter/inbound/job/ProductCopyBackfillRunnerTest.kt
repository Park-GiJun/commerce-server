package com.gijun.commerce.display.infrastructure.adapter.inbound.job

import com.gijun.commerce.display.application.dto.command.BackfillProductCopiesCommand
import com.gijun.commerce.display.application.dto.result.BackfillProductCopiesResult
import com.gijun.commerce.display.application.port.inbound.BackfillProductCopiesUseCase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.io.IOException
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout

private class ScriptedBackfill(
    private val steps: List<() -> BackfillProductCopiesResult>,
) : BackfillProductCopiesUseCase {
    val commands = CopyOnWriteArrayList<BackfillProductCopiesCommand>()
    val exhausted = CompletableDeferred<Unit>()

    override suspend fun backfillNextPage(command: BackfillProductCopiesCommand): BackfillProductCopiesResult {
        commands += command
        val step = steps.getOrNull(commands.size - 1)
        if (step == null) {
            exhausted.complete(Unit)
            throw IOException("더 줄 것이 없다")
        }
        return step()
    }
}

@DisplayName("상품 사본 채우기 러너")
class ProductCopyBackfillRunnerTest :
    FunSpec({
        val more = { BackfillProductCopiesResult(inserted = 2, completed = false) }
        val done = { BackfillProductCopiesResult(inserted = 1, completed = true) }
        val fail = { throw IOException("catalog 에 닿지 않는다") }

        fun runner(
            useCase: BackfillProductCopiesUseCase,
            retryInterval: Duration = Duration.ofMillis(5),
        ) = ProductCopyBackfillRunner(useCase, pageSize = 50, retryInterval = retryInterval)

        test("끝날 때까지 페이지를 이어 읽고 끝나면 멈춘다") {
            val useCase = ScriptedBackfill(listOf(more, more, done))
            val runner = runner(useCase)

            runner.start()
            withTimeout(5_000) { runner.join() }

            useCase.commands.toList() shouldContainExactly List(3) { BackfillProductCopiesCommand(50) }
            runner.isCompleted shouldBe true
            runner.isRunning shouldBe false
            runner.failureCount shouldBe 0
        }

        test("이미 끝난 채우기는 한 번 확인하고 멈춘다") {
            val useCase = ScriptedBackfill(listOf { BackfillProductCopiesResult.ALREADY_COMPLETED })
            val runner = runner(useCase)

            runner.start()
            withTimeout(5_000) { runner.join() }

            useCase.commands.size shouldBe 1
            runner.isCompleted shouldBe true
        }

        test("실패하면 기다렸다 다시 하고 실패 횟수를 센다. 횟수 상한은 없다") {
            val useCase = ScriptedBackfill(listOf(more, fail, fail, fail, more, done))
            val runner = runner(useCase)

            runner.start()
            withTimeout(5_000) { runner.join() }

            useCase.commands.size shouldBe 6
            runner.failureCount shouldBe 3
            runner.isCompleted shouldBe true
        }

        test("끝나지 않은 채 멈추면 돌던 작업이 취소되고 끝난 것으로 치지 않는다") {
            val useCase = ScriptedBackfill(listOf(more))
            val runner = runner(useCase, retryInterval = Duration.ofSeconds(30))

            runner.start()
            withTimeout(5_000) { useCase.exhausted.await() }
            runner.stop()

            runner.isRunning shouldBe false
            runner.isCompleted shouldBe false
            useCase.commands.size shouldBe 2
        }
    })
