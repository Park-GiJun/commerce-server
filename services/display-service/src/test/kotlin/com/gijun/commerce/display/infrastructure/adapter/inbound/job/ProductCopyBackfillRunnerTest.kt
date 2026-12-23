package com.gijun.commerce.display.infrastructure.adapter.inbound.job

import com.gijun.commerce.display.application.dto.command.BackfillProductCopiesCommand
import com.gijun.commerce.display.application.dto.result.BackfillProductCopiesResult
import com.gijun.commerce.display.application.port.inbound.BackfillProductCopiesUseCase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import java.io.IOException
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private class ScriptedBackfill(
    private val steps: List<() -> BackfillProductCopiesResult>,
) : BackfillProductCopiesUseCase {
    val commands = CopyOnWriteArrayList<BackfillProductCopiesCommand>()
    val exhausted = CountDownLatch(1)

    override fun backfillNextPage(command: BackfillProductCopiesCommand): BackfillProductCopiesResult {
        commands += command
        val step = steps.getOrNull(commands.size - 1)
        if (step == null) {
            exhausted.countDown()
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
            runner.join(Duration.ofSeconds(5)) shouldBe true

            useCase.commands.toList() shouldContainExactly List(3) { BackfillProductCopiesCommand(50) }
            runner.isCompleted shouldBe true
            runner.isRunning shouldBe false
            runner.failureCount shouldBe 0
        }

        test("이미 끝난 채우기는 한 번 확인하고 멈춘다") {
            val useCase = ScriptedBackfill(listOf { BackfillProductCopiesResult.ALREADY_COMPLETED })
            val runner = runner(useCase)

            runner.start()
            runner.join(Duration.ofSeconds(5)) shouldBe true

            useCase.commands.size shouldBe 1
            runner.isCompleted shouldBe true
        }

        test("실패하면 기다렸다 다시 하고 실패 횟수를 센다. 횟수 상한은 없다") {
            val useCase = ScriptedBackfill(listOf(more, fail, fail, fail, more, done))
            val runner = runner(useCase)

            runner.start()
            runner.join(Duration.ofSeconds(5)) shouldBe true

            useCase.commands.size shouldBe 6
            runner.failureCount shouldBe 3
            runner.isCompleted shouldBe true
        }

        test("끝나지 않은 채 멈추면 돌던 작업이 취소되고 끝난 것으로 치지 않는다") {
            val useCase = ScriptedBackfill(listOf(more))
            val runner = runner(useCase, retryInterval = Duration.ofSeconds(30))

            runner.start()
            useCase.exhausted.await(5, TimeUnit.SECONDS) shouldBe true
            val startedAt = System.nanoTime()
            runner.stop()

            Duration.ofNanos(System.nanoTime() - startedAt) shouldBeLessThan Duration.ofSeconds(3)
            runner.isRunning shouldBe false
            runner.isCompleted shouldBe false
            useCase.commands.size shouldBe 2
        }

        test("페이지를 읽는 중에 멈추면 인터럽트로 끊기고 실패로 세지 않는다") {
            val entered = CountDownLatch(1)
            val blocked = {
                entered.countDown()
                Thread.sleep(30_000)
                BackfillProductCopiesResult(inserted = 0, completed = true)
            }
            val runner = runner(ScriptedBackfill(listOf(blocked)))

            runner.start()
            entered.await(5, TimeUnit.SECONDS) shouldBe true
            runner.stop()

            runner.isRunning shouldBe false
            runner.isCompleted shouldBe false
            runner.failureCount shouldBe 0
        }
    })
