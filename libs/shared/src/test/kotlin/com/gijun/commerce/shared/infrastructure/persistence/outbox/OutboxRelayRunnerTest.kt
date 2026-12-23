package com.gijun.commerce.shared.infrastructure.persistence.outbox

import io.kotest.assertions.nondeterministic.eventually
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds

@DisplayName("outbox relay 실행기")
class OutboxRelayRunnerTest :
    FunSpec({
        val interval = Duration.ofMillis(10)

        test("배치를 가득 채웠으면 쉬지 않고 이어 읽는다") {
            nextDelay(OutboxRelayResult(sent = 100, batchFull = true), interval) shouldBe Duration.ZERO
        }

        test("배치가 덜 찼으면 poll-interval 만큼 쉰다") {
            nextDelay(OutboxRelayResult(sent = 3, batchFull = false), interval) shouldBe interval
            nextDelay(OutboxRelayResult(sent = 0, batchFull = false), interval) shouldBe interval
        }

        test("실패했으면 poll-interval 뒤에 다시 한다") {
            nextDelay(null, interval) shouldBe interval
        }

        test("start 하면 주기마다 돌고 stop 하면 멈춘다") {
            val calls = AtomicInteger()
            val runner = OutboxRelayRunner({ OutboxRelayResult(calls.incrementAndGet(), batchFull = false) }, interval)

            runner.start()
            runner.isRunning shouldBe true
            eventually(5.seconds) { calls.get() shouldBeGreaterThan 2 }
            runner.stop()

            runner.isRunning shouldBe false
            val stopped = calls.get()
            Thread.sleep(100)
            calls.get() shouldBe stopped
        }

        test("start 를 두 번 불러도 루프는 하나다") {
            val running = AtomicInteger()
            val overlapped = AtomicInteger()
            val calls = AtomicInteger()
            val runner =
                OutboxRelayRunner({
                    if (running.incrementAndGet() > 1) overlapped.incrementAndGet()
                    Thread.sleep(5)
                    running.decrementAndGet()
                    OutboxRelayResult(calls.incrementAndGet(), batchFull = false)
                }, interval)

            runner.start()
            runner.start()
            eventually(5.seconds) { calls.get() shouldBeGreaterThan 5 }
            runner.stop()

            overlapped.get() shouldBe 0
        }

        test("실패해도 루프는 멈추지 않는다") {
            val calls = AtomicInteger()
            val runner =
                OutboxRelayRunner({
                    calls.incrementAndGet()
                    error("브로커 실패")
                }, interval)

            runner.start()
            eventually(5.seconds) { calls.get() shouldBeGreaterThan 2 }
            runner.isRunning shouldBe true
            runner.stop()
        }

        test("stop 은 돌고 있던 전송이 끝날 때까지 기다린다") {
            val entered = CountDownLatch(1)
            val finished = AtomicInteger()
            val runner =
                OutboxRelayRunner({
                    entered.countDown()
                    val until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(200)
                    while (System.nanoTime() < until) Thread.onSpinWait()
                    OutboxRelayResult(finished.incrementAndGet(), batchFull = false)
                }, interval)

            runner.start()
            entered.await(5, TimeUnit.SECONDS) shouldBe true
            runner.stop()

            finished.get() shouldBe 1
        }

        test("전송이 인터럽트 표시를 지워도 stop 은 poll-interval 을 기다리지 않고 끝난다") {
            val entered = CountDownLatch(1)
            val runner =
                OutboxRelayRunner({
                    entered.countDown()
                    try {
                        Thread.sleep(5_000)
                    } catch (_: InterruptedException) {
                        error("인터럽트를 삼킨 실패")
                    }
                    OutboxRelayResult(0, batchFull = false)
                }, Duration.ofMinutes(1))

            runner.start()
            entered.await(5, TimeUnit.SECONDS) shouldBe true
            val startedAt = System.nanoTime()
            runner.stop()

            Duration.ofNanos(System.nanoTime() - startedAt) shouldBeLessThan Duration.ofSeconds(3)
            runner.isRunning shouldBe false
        }

        test("멈춘 뒤 다시 start 하면 다시 돈다") {
            val calls = AtomicInteger()
            val runner = OutboxRelayRunner({ OutboxRelayResult(calls.incrementAndGet(), batchFull = false) }, interval)
            runner.start()
            runner.stop()
            val stopped = calls.get()

            runner.start()

            eventually(5.seconds) { calls.get() shouldBeGreaterThan stopped }
            runner.stop()
        }
    })
