package com.gijun.commerce.display.shared.infrastructure.config

import com.gijun.commerce.display.application.port.inbound.BackfillProductCopiesUseCase
import com.gijun.commerce.display.infrastructure.adapter.inbound.job.ProductCopyBackfillRunner
import io.micrometer.core.instrument.FunctionCounter
import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.binder.MeterBinder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class ProductCopyBackfillConfig {
    @Bean
    fun productCopyBackfillRunner(
        backfillProductCopiesUseCase: BackfillProductCopiesUseCase,
        properties: DisplayProperties,
    ): ProductCopyBackfillRunner =
        ProductCopyBackfillRunner(
            backfillProductCopiesUseCase = backfillProductCopiesUseCase,
            pageSize = properties.copyBackfillPageSize,
            retryInterval = properties.copyBackfillRetryInterval,
        )

    @Bean
    fun productCopyBackfillMeters(runner: ProductCopyBackfillRunner): MeterBinder =
        MeterBinder { registry ->
            Gauge
                .builder("commerce.display.copy.backfill.completed", runner) { if (it.isCompleted) 1.0 else 0.0 }
                .description("상품 사본 채우기가 끝났으면 1")
                .register(registry)
            FunctionCounter
                .builder("commerce.display.copy.backfill.failures", runner) { it.failureCount.toDouble() }
                .description("상품 사본 채우기의 실패 횟수")
                .register(registry)
        }
}
