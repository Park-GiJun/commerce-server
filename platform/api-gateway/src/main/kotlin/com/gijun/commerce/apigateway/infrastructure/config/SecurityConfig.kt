package com.gijun.commerce.apigateway.infrastructure.config

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import jakarta.servlet.DispatcherType
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtIssuerValidator
import org.springframework.security.oauth2.jwt.JwtTimestampValidator
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.server.resource.web.OAuth2ProtectedResourceMetadataFilter
import org.springframework.security.web.DefaultSecurityFilterChain
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy
import org.springframework.security.web.util.matcher.DispatcherTypeRequestMatcher

@Configuration
@EnableWebSecurity
class SecurityConfig {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http {
            csrf { disable() }
            httpBasic { disable() }
            formLogin { disable() }
            logout { disable() }
            headers { referrerPolicy { policy = ReferrerPolicy.NO_REFERRER } }
            sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
            authorizeHttpRequests {
                authorize(DispatcherTypeRequestMatcher(DispatcherType.ERROR), permitAll)
                authorize(HttpMethod.POST, "/api/auth/signup", permitAll)
                authorize(HttpMethod.POST, "/api/auth/login", permitAll)
                authorize(HttpMethod.GET, "/api/products/**", permitAll)
                authorize(HttpMethod.GET, "/api/categories", permitAll)
                authorize("/api/display/recommendations/**", authenticated)
                authorize(HttpMethod.GET, "/api/display/**", permitAll)
                authorize("/api/admin/**", hasAuthority("SCOPE_ADMIN"))
                authorize("/actuator/health", permitAll)
                authorize("/actuator/prometheus", permitAll)
                authorize(anyRequest, authenticated)
            }
            oauth2ResourceServer { jwt { } }
        }
        return withoutResourceMetadataEndpoint(http.build())
    }

    private fun withoutResourceMetadataEndpoint(chain: DefaultSecurityFilterChain): SecurityFilterChain =
        DefaultSecurityFilterChain(chain.requestMatcher, chain.filters.filterNot { it is OAuth2ProtectedResourceMetadataFilter })

    @Bean
    fun jwtDecoder(properties: JwtProperties): JwtDecoder {
        val jwk =
            ECKey
                .Builder(Curve.P_256, properties.ecPublicKey())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.ES256)
                .build()
        return NimbusJwtDecoder
            .withJwkSource(ImmutableJWKSet(JWKSet(jwk)))
            .jwsAlgorithm(SignatureAlgorithm.ES256)
            .build()
            .apply {
                setJwtValidator(
                    DelegatingOAuth2TokenValidator(
                        JwtTimestampValidator(properties.clockSkew),
                        JwtIssuerValidator(properties.issuer),
                    ),
                )
            }
    }
}
