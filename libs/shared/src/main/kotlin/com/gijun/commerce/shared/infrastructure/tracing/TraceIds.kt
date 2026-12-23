package com.gijun.commerce.shared.infrastructure.tracing

import io.micrometer.observation.Observation
import io.micrometer.tracing.Tracer
import io.micrometer.tracing.handler.TracingObservationHandler

object TraceIds {
    fun of(observation: Observation?): String? =
        observation
            ?.context
            ?.get<TracingObservationHandler.TracingContext>(TracingObservationHandler.TracingContext::class.java)
            ?.span
            ?.context()
            ?.traceId()

    fun current(tracer: Tracer): String? = tracer.currentSpan()?.context()?.traceId()
}
