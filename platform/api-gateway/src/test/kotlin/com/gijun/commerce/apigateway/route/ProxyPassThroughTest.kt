package com.gijun.commerce.apigateway.route

import com.gijun.commerce.apigateway.support.Downstream
import com.gijun.commerce.apigateway.support.GATEWAY_CONFIG
import com.gijun.commerce.apigateway.support.GatewayRoutes
import com.gijun.commerce.apigateway.support.Reply
import com.gijun.commerce.apigateway.support.TestTokens
import com.gijun.commerce.apigateway.support.rawRequest
import io.kotest.assertions.withClue
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.micrometer.core.instrument.MeterRegistry
import java.io.ByteArrayOutputStream
import java.time.Duration
import java.util.zip.GZIPOutputStream
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.env.Environment
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

@DisplayName("gateway 가 넘기는 요청과 응답")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.config.import=file:$GATEWAY_CONFIG",
        "spring.cloud.discovery.enabled=true",
        "spring.http.clients.read-timeout=2s",
    ],
)
class ProxyPassThroughTest : FunSpec() {
    @Autowired
    lateinit var environment: Environment

    @Autowired
    lateinit var meters: MeterRegistry

    init {
        extension(SpringExtension())

        val port by lazy { environment.getRequiredProperty("local.server.port").toInt() }

        beforeTest { downstream.reset() }

        test("1MB 를 넘는 multipart 본문은 바이트와 Content-Type · Content-Length 가 그대로 넘어간다") {
            val body = ByteArray(2_900_000) { (it % 251).toByte() }

            rawRequest(port, "POST", "/api/admin/products/P0001/images", admin("Content-Type" to MULTIPART), body).status shouldBe 200

            val received = downstream.received.single()
            received.body.contentEquals(body) shouldBe true
            received.headers["Content-Type"] shouldBe listOf(MULTIPART)
            received.headers["Content-Length"] shouldBe listOf("2900000")
        }

        test("form 본문은 풀지 않고 메서드와 상관없이 그대로 넘어간다") {
            val form = "b=2&a=1+1&b=%ED%95%9C&empty=&flag&access_token=x"

            listOf("POST", "PUT", "PATCH", "DELETE").forEach { method ->
                withClue(method) {
                    downstream.reset()

                    rawRequest(port, method, "/api/orders/1?q=1&b=x", admin("Content-Type" to FORM), form.toByteArray()).status shouldBe 200

                    downstream.received.single().line shouldBe "$method /api/orders/1?q=1&b=x"
                    downstream.received
                        .single()
                        .body
                        .decodeToString() shouldBe form
                    downstream.received.single().headers["Content-Type"] shouldBe listOf(FORM)
                }
            }
        }

        test("쿼리 문자열은 다시 인코딩하지 않는다") {
            listOf(
                "a=1&b=2&a=3",
                "q=a+b",
                "q=a%20b",
                "q=a%2Bb",
                "q=%ED%95%9C",
                "flag",
                "empty=&x=1",
                "c=eyJhIjoxfQ==",
                "c=eyJhIjoxfQ%3D%3D",
            ).forEach { query ->
                downstream.reset()

                rawRequest(port, "GET", "/api/products?$query").status shouldBe 200

                downstream.received.single().line shouldBe "GET /api/products?$query"
            }
        }

        test("서비스가 오류를 주거나 연결을 끊어도 다시 부르지 않는다") {
            val failures = listOf(500, 502, 503, 504, 429).map { it to Reply(status = it) } + (500 to Reply(dropConnection = true))

            failures.forEach { (status, reply) ->
                listOf("GET", "POST", "PUT", "DELETE").flatMap { listOf(it to null, it to "{}".toByteArray()) }.forEach { (method, body) ->
                    withClue("$method $status 끊김=${reply.dropConnection} 본문=${body != null}") {
                        downstream.reset()
                        downstream.reply.set(reply)

                        rawRequest(port, method, "/api/orders/1", admin(), body).status shouldBe status

                        downstream.received shouldHaveSize 1
                    }
                }
            }
        }

        test("응답 timeout 을 넘기면 다시 부르지 않고 504 다") {
            downstream.reply.set(Reply(delay = Duration.ofSeconds(4)))

            rawRequest(port, "POST", "/api/orders", admin(), "{}".toByteArray()).status shouldBe 504

            downstream.received shouldHaveSize 1
        }

        test("한 응답의 Set-Cookie 는 그대로 돌아오고 다음 요청에 실리지 않는다") {
            downstream.reply.set(Reply(headers = listOf("Set-Cookie" to "sid=abc; Path=/", "Set-Cookie" to "theme=dark; Path=/")))

            rawRequest(port, "GET", "/api/products/P0001").headerValues("Set-Cookie") shouldBe
                listOf("sid=abc; Path=/", "theme=dark; Path=/")
            rawRequest(port, "GET", "/api/products/P0002").status shouldBe 200

            downstream.received
                .last()
                .headers["Cookie"]
                .shouldBeNull()
        }

        test("압축된 응답은 풀지 않고 서비스가 준 캐시 · CORS 헤더를 덮어쓰지 않는다") {
            val gzipped = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write("{}".toByteArray()) } }.toByteArray()
            downstream.reply.set(
                Reply(
                    headers =
                        listOf(
                            "Content-Encoding" to "gzip",
                            "Cache-Control" to "public, max-age=60",
                            "Access-Control-Allow-Origin" to "https://a",
                        ),
                    body = gzipped,
                ),
            )

            val response = rawRequest(port, "GET", "/api/products/P0001")

            response.body.contentEquals(gzipped) shouldBe true
            response.headerValues("Content-Encoding") shouldBe listOf("gzip")
            response.headerValues("Cache-Control") shouldBe listOf("public, max-age=60")
            response.headerValues("Access-Control-Allow-Origin") shouldBe listOf("https://a")
        }

        test("X-API-Version 은 해석하지 않고 그대로 넘긴다") {
            listOf("1", "999", "abc").forEach { version ->
                downstream.reset()

                rawRequest(port, "GET", "/api/products/P0001", listOf("X-API-Version" to version)).status shouldBe 200

                downstream.received.single().headers["X-API-Version"] shouldBe listOf(version)
            }
        }

        test("본문을 읽기 전에 거절한 3MB 업로드도 연결 끊김이 아니라 401 이다") {
            val body = ByteArray(2_900_000)

            rawRequest(port, "POST", "/api/admin/products/P0001/images", listOf("Content-Type" to MULTIPART), body).status shouldBe 401

            downstream.received shouldHaveSize 0
        }

        test("클라이언트의 trace 가 서비스까지 이어진다") {
            val traceId = "0af7651916cd43dd8448eb211c80319c"

            rawRequest(port, "GET", "/api/products/P0001", listOf("traceparent" to "00-$traceId-b7ad6b7169203331-01")).status shouldBe 200

            downstream.received
                .single()
                .headers
                .getFirst("traceparent")
                .shouldNotBeNull() shouldStartWith "00-$traceId-"
        }

        test("http.server.requests 의 uri 태그는 실제 주소가 아니라 라우트의 패턴이다") {
            listOf("M0001", "M0002").forEach { rawRequest(port, "GET", "/api/products/$it").status shouldBe 200 }

            val uris = meters.find("http.server.requests").meters().map { it.id.getTag("uri") }

            uris.filter { it.orEmpty().contains("M000") } shouldHaveSize 0
            uris shouldNotContain null
        }
    }

    companion object {
        private const val MULTIPART = "multipart/form-data; boundary=BOUND"
        private const val FORM = "application/x-www-form-urlencoded"

        private val downstream = Downstream()

        private fun admin(vararg headers: Pair<String, String>): List<Pair<String, String>> =
            listOf("Authorization" to "Bearer ${TestTokens.token(subject = "admin-1", scope = "USER ADMIN")}") + headers

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) = GatewayRoutes.register(registry, downstream)
    }
}
