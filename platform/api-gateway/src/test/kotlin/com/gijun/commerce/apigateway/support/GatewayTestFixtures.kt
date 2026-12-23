package com.gijun.commerce.apigateway.support

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.ECDSASigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.sun.net.httpserver.Headers
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.Socket
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.ECPrivateKey
import java.security.spec.ECGenParameterSpec
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Date
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

internal object TestTokens {
    val keyPair: KeyPair = newKeyPair()

    fun newKeyPair(): KeyPair =
        KeyPairGenerator
            .getInstance("EC")
            .apply { initialize(ECGenParameterSpec("secp256r1")) }
            .generateKeyPair()

    fun publicKeyPem(keyPair: KeyPair = this.keyPair): String =
        "-----BEGIN PUBLIC KEY-----\n" +
            Base64.getMimeEncoder().encodeToString(keyPair.public.encoded) +
            "\n-----END PUBLIC KEY-----"

    fun token(
        subject: String = "user-1",
        scope: String? = null,
        issuer: String = "commerce-user",
        expiresAt: Instant = Instant.now().plus(Duration.ofMinutes(30)),
        signingKey: KeyPair = keyPair,
        keyId: String? = null,
    ): String {
        val claims =
            JWTClaimsSet
                .Builder()
                .issuer(issuer)
                .subject(subject)
                .issueTime(Date.from(expiresAt.minus(Duration.ofMinutes(30))))
                .expirationTime(Date.from(expiresAt))
                .jwtID(UUID.randomUUID().toString())
                .apply { if (scope != null) claim("scope", scope) }
                .build()
        return SignedJWT(JWSHeader.Builder(JWSAlgorithm.ES256).keyID(keyId).build(), claims)
            .apply { sign(ECDSASigner(signingKey.private as ECPrivateKey)) }
            .serialize()
    }
}

internal class Received(
    val line: String,
    val headers: Headers,
    val body: ByteArray,
)

internal class Reply(
    val status: Int = 200,
    val headers: List<Pair<String, String>> = emptyList(),
    val body: ByteArray = ByteArray(0),
    val delay: Duration = Duration.ZERO,
    val dropConnection: Boolean = false,
)

internal class Downstream {
    val lastHeaders = AtomicReference<Headers?>()
    val lastRequestLine = AtomicReference<String?>()
    val received = CopyOnWriteArrayList<Received>()
    val reply = AtomicReference(Reply())

    private val server =
        HttpServer.create(InetSocketAddress("localhost", 0), 0).apply {
            executor = Executors.newVirtualThreadPerTaskExecutor()
            createContext("/") { exchange ->
                val line = "${exchange.requestMethod} ${exchange.requestURI}"
                lastRequestLine.set(line)
                lastHeaders.set(exchange.requestHeaders)
                received += Received(line, exchange.requestHeaders, exchange.requestBody.readAllBytes())
                val reply = reply.get()
                Thread.sleep(reply.delay)
                if (!reply.dropConnection) {
                    reply.headers.forEach { (name, value) -> exchange.responseHeaders.add(name, value) }
                    exchange.sendResponseHeaders(reply.status, if (reply.body.isEmpty()) -1 else reply.body.size.toLong())
                    if (reply.body.isNotEmpty()) exchange.responseBody.write(reply.body)
                }
                exchange.close()
            }
            start()
        }

    val uri: String get() = "http://localhost:${server.address.port}"

    fun reset() {
        lastHeaders.set(null)
        lastRequestLine.set(null)
        received.clear()
        reply.set(Reply())
    }
}

internal class RawResponse(
    val status: Int,
    val headers: List<Pair<String, String>>,
    val body: ByteArray,
) {
    fun headerValues(name: String): List<String> = headers.filter { it.first.equals(name, ignoreCase = true) }.map { it.second }
}

internal fun rawRequest(
    port: Int,
    method: String,
    target: String,
    headers: List<Pair<String, String>> = emptyList(),
    body: ByteArray? = null,
): RawResponse =
    Socket("localhost", port).use { socket ->
        socket.soTimeout = 15_000
        val lines =
            listOf("$method $target HTTP/1.1", "Host: localhost:$port", "Connection: close") +
                headers.map { (name, value) -> "$name: $value" } +
                listOfNotNull(body?.let { "Content-Length: ${it.size}" })
        val output = socket.getOutputStream()
        output.write(lines.joinToString("\r\n", postfix = "\r\n\r\n").toByteArray(Charsets.ISO_8859_1))
        if (body != null) output.write(body)
        output.flush()
        parseResponse(socket.getInputStream().readAllBytes())
    }

private fun parseResponse(bytes: ByteArray): RawResponse {
    val text = String(bytes, Charsets.ISO_8859_1)
    val head = text.substringBefore("\r\n\r\n").split("\r\n")
    return RawResponse(
        status = head.first().split(" ")[1].toInt(),
        headers = head.drop(1).map { it.substringBefore(":") to it.substringAfter(":").trim() },
        body = bytes.copyOfRange(text.indexOf("\r\n\r\n") + 4, bytes.size),
    )
}
