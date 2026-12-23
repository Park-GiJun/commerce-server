package com.gijun.commerce.display.infrastructure.adapter.outbound.client

import com.gijun.commerce.display.application.port.outbound.client.CatalogProductClientPort
import com.gijun.commerce.shared.infrastructure.config.CommerceKafkaAutoConfiguration
import com.gijun.commerce.shared.infrastructure.config.CommerceOutboxAutoConfiguration
import com.gijun.commerce.shared.infrastructure.config.CommercePersistenceAutoConfiguration
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlin.io.path.isDirectory
import org.springframework.boot.WebApplicationType
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import

class FakeCatalog : AutoCloseable {
    val requests = CopyOnWriteArrayList<String>()
    val versions = CopyOnWriteArrayList<String?>()
    val traceParents = CopyOnWriteArrayList<String?>()

    @Volatile
    var status = 200

    @Volatile
    var body = ""

    @Volatile
    var delay: Duration = Duration.ZERO

    private val threads = Executors.newVirtualThreadPerTaskExecutor()
    private val server =
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
            executor = threads
            createContext("/") { exchange ->
                requests += exchange.requestURI.toString()
                versions += exchange.requestHeaders.getFirst("X-API-Version")
                traceParents += exchange.requestHeaders.getFirst("traceparent")
                Thread.sleep(delay)
                val bytes = body.toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(status, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }

    val address: String = "http://127.0.0.1:${server.address.port}"

    fun reset() {
        requests.clear()
        versions.clear()
        traceParents.clear()
        status = 200
        body = ""
        delay = Duration.ZERO
    }

    override fun close() {
        server.stop(0)
        threads.shutdownNow()
    }
}

@Configuration(proxyBeanMethods = false)
@EnableAutoConfiguration(
    exclude = [
        CommercePersistenceAutoConfiguration::class,
        CommerceOutboxAutoConfiguration::class,
        CommerceKafkaAutoConfiguration::class,
        KafkaAutoConfiguration::class,
    ],
)
@Import(CatalogClientConfig::class)
class CatalogClientApplication

object CatalogClientFixture {
    fun start(
        catalogAddress: String,
        vararg overrides: String,
    ): ConfigurableApplicationContext =
        SpringApplicationBuilder(CatalogClientApplication::class.java)
            .web(WebApplicationType.NONE)
            .run(
                "--spring.config.location=${configRepository().toUri()}",
                "--spring.config.name=application,display-service",
                "--spring.cloud.config.enabled=false",
                "--eureka.client.enabled=false",
                "--spring.application.name=display-service",
                "--EUREKA_URL=http://127.0.0.1:1/eureka",
                "--EUREKA_INSTANCE_HOSTNAME=localhost",
                "--KAFKA_BOOTSTRAP_SERVERS=127.0.0.1:1",
                "--OTLP_TRACING_ENDPOINT=http://127.0.0.1:1/v1/traces",
                "--spring.cloud.discovery.client.simple.instances.catalog-service[0].uri=$catalogAddress",
                *overrides.map { "--$it" }.toTypedArray(),
            )

    fun ConfigurableApplicationContext.catalog(): CatalogProductClientPort = getBean(CatalogProductClientPort::class.java)

    private fun configRepository(): Path =
        generateSequence(Path.of("").toAbsolutePath()) { it.parent }
            .map { it.resolve("platform/config-server/src/main/resources/config-repo") }
            .firstOrNull { it.isDirectory() }
            ?: error("config-repo 를 찾지 못했다")
}
