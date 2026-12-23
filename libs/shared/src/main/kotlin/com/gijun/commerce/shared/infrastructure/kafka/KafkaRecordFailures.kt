package com.gijun.commerce.shared.infrastructure.kafka

import com.gijun.commerce.contracts.CommerceTopics
import java.net.ConnectException
import java.sql.SQLException
import java.sql.SQLTransientConnectionException
import java.util.concurrent.TimeoutException
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.common.TopicPartition

object KafkaRecordFailures {
    private val infrastructureTypes =
        listOf(
            InfrastructureUnavailableException::class.java,
            SQLTransientConnectionException::class.java,
            ConnectException::class.java,
            TimeoutException::class.java,
        )

    private val infrastructureSqlStates = listOf("08", "40", "53", "57P")

    fun deadLetterOf(record: ConsumerRecord<*, *>): TopicPartition =
        TopicPartition(CommerceTopics.dltOf(record.topic()), record.partition())

    fun isInfrastructure(exception: Throwable): Boolean =
        generateSequence(exception) { current -> current.cause.takeIf { it !== current } }
            .any { failure -> infrastructureTypes.any { it.isInstance(failure) } || hasInfrastructureSqlState(failure) }

    private fun hasInfrastructureSqlState(failure: Throwable): Boolean {
        val sqlState = (failure as? SQLException)?.sqlState ?: return false
        return infrastructureSqlStates.any { sqlState.startsWith(it) }
    }
}
