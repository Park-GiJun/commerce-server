package com.gijun.commerce.shared.infrastructure.metrics

import com.zaxxer.hikari.HikariDataSource
import com.zaxxer.hikari.metrics.micrometer.MicrometerMetricsTrackerFactory
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.binder.MeterBinder

class HikariPoolMeterBinder(
    private val pool: HikariDataSource,
) : MeterBinder {
    override fun bindTo(registry: MeterRegistry) {
        if (pool.metricsTrackerFactory != null) return
        pool.metricsTrackerFactory = MicrometerMetricsTrackerFactory(registry)
    }
}
