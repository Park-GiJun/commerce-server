package com.gijun.commerce.shared.infrastructure.persistence.outbox

import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import java.time.Clock

data class OutboxRelayResult(
    val sent: Int,
    val batchFull: Boolean,
)

class OutboxRelay(
    private val transactions: TransactionPort,
    private val queue: OutboxQueue,
    private val publisher: OutboxPublisher,
    private val clock: Clock,
    private val batchSize: Int,
) {
    fun relayOnce(): OutboxRelayResult {
        val rows = transactions.read { queue.unsent(batchSize) }
        if (rows.isEmpty()) return OutboxRelayResult(sent = 0, batchFull = false)

        val acked = mutableListOf<OutboxId>()
        try {
            for (row in rows) {
                if (Thread.currentThread().isInterrupted) break
                publisher.publish(row)
                acked += row.id
            }
        } catch (failure: Exception) {
            markAckedBeforeFailing(acked, failure)
            throw failure
        }

        markSent(acked)
        return OutboxRelayResult(sent = acked.size, batchFull = rows.size == batchSize)
    }

    private fun markAckedBeforeFailing(
        acked: List<OutboxId>,
        failure: Exception,
    ) {
        try {
            markSent(acked)
        } catch (markFailure: Exception) {
            failure.addSuppressed(markFailure)
        }
    }

    private fun markSent(acked: List<OutboxId>) {
        if (acked.isEmpty()) return
        val interrupted = Thread.interrupted()
        try {
            transactions.write { queue.markSent(acked, clock.instant()) }
        } finally {
            if (interrupted) Thread.currentThread().interrupt()
        }
    }
}
