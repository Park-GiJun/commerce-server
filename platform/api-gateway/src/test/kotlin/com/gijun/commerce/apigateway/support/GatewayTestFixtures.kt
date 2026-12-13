package com.gijun.commerce.apigateway.support

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.ECDSASigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.sun.net.httpserver.Headers
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.ECPrivateKey
import java.security.spec.ECGenParameterSpec
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Date
import java.util.UUID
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
        return SignedJWT(JWSHeader(JWSAlgorithm.ES256), claims)
            .apply { sign(ECDSASigner(signingKey.private as ECPrivateKey)) }
            .serialize()
    }
}

internal class Downstream {
    val lastHeaders = AtomicReference<Headers?>()
    val lastRequestLine = AtomicReference<String?>()

    private val server =
        HttpServer.create(InetSocketAddress("localhost", 0), 0).apply {
            createContext("/") { exchange ->
                lastRequestLine.set("${exchange.requestMethod} ${exchange.requestURI}")
                lastHeaders.set(exchange.requestHeaders)
                exchange.sendResponseHeaders(200, -1)
                exchange.close()
            }
            start()
        }

    val uri: String get() = "http://localhost:${server.address.port}"

    fun reset() {
        lastHeaders.set(null)
        lastRequestLine.set(null)
    }
}
