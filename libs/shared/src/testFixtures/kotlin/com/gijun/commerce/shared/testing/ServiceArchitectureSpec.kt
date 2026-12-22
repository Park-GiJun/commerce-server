package com.gijun.commerce.shared.testing

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.declaration.KoInterfaceDeclaration
import io.kotest.core.spec.style.FunSpec

abstract class ServiceArchitectureSpec(
    module: String,
    root: String,
) : FunSpec({
        val files =
            Konsist
                .scopeFromModule(module, "main")
                .files
                .filter { it.path.replace('\\', '/').contains("/src/main/") }

        fun under(pkg: String): List<KoFileDeclaration> =
            files.filter { file -> file.packagee?.name?.let { it == "$root.$pkg" || it.startsWith("$root.$pkg.") } == true }

        val domain = under("domain")
        val application = under("application")
        val handlers = under("application.handler")
        val inboundPorts = under("application.port.inbound")
        val outboundPorts = under("application.port.outbound")
        val clientAdapters = under("infrastructure.adapter.outbound.client")
        val webAdapters = under("infrastructure.adapter.inbound.web")

        fun List<KoFileDeclaration>.classes(): List<KoClassDeclaration> = flatMap { it.classes(includeNested = true) }

        fun List<KoFileDeclaration>.interfaces(): List<KoInterfaceDeclaration> = flatMap { it.interfaces(includeNested = true) }

        fun List<KoClassDeclaration>.methods(): List<KoFunctionDeclaration> = flatMap { it.functions() }

        fun KoFileDeclaration.importsAny(prefixes: List<String>): Boolean =
            imports.any { import -> prefixes.any { import.name.startsWith(it) } }

        val commandUseCases =
            inboundPorts
                .filter { it.name.endsWith("CommandUseCases") }
                .interfaces()
                .map { it.name }
                .toSet()
        val queryUseCases =
            inboundPorts
                .filter { it.name.endsWith("QueryUseCases") }
                .interfaces()
                .map { it.name }
                .toSet()

        val webAdapterClasses = webAdapters.classes().filter { it.name.endsWith("WebAdapter") }
        val webAdapterName = Regex("""^[A-Z][A-Za-z]*?(Admin|Internal)?(Command|Query)WebAdapter$""")
        val firstStringLiteral = Regex("\"([^\"]*)\"")

        fun KoClassDeclaration.requestMappingPath(): String? =
            annotations
                .firstOrNull { it.name == "RequestMapping" }
                ?.let { firstStringLiteral.find(it.text)?.groupValues?.get(1) }

        fun KoClassDeclaration.dependsOn(useCases: Set<String>): Boolean {
            val constructorTypes = primaryConstructor?.parameters?.map { it.type.name }.orEmpty()
            val importedTypes = containingFile.imports.map { it.name.substringAfterLast('.') }
            return (constructorTypes + importedTypes).any { it in useCases }
        }

        test("$module 의 main 소스가 스캔된다") {
            if (files.isEmpty()) throw AssertionError("Konsist 가 $module 의 main 소스를 찾지 못했다")
        }

        test("domain 은 stdlib · java · kernel · contracts.vo · 자기 domain · shared.domain.exception 만 import 한다") {
            val allowed =
                listOf(
                    "kotlin.",
                    "java.",
                    "com.gijun.commerce.kernel.",
                    "com.gijun.commerce.contracts.vo.",
                    "$root.domain.",
                    "$root.shared.domain.exception.",
                )
            domain
                .flatMap { file ->
                    file.imports
                        .filter { import ->
                            allowed.none { import.name.startsWith(it) }
                        }.map { "${file.path}: ${it.name}" }
                }.shouldBeEmpty()
        }

        test("domain 은 현재 시각을 직접 읽지 않는다") {
            val now = Regex("""\b(Instant|LocalDate|LocalDateTime|LocalTime|OffsetDateTime|ZonedDateTime)\.now\(\s*\)|Clock\.system""")
            domain.filter { now.containsMatchIn(it.text) }.map { it.path }.shouldBeEmpty()
        }

        test("domain 은 부동소수점 타입을 쓰지 않는다") {
            val floating = Regex("""\b(Double|Float)\b""")
            domain.filter { floating.containsMatchIn(it.text) }.map { it.path }.shouldBeEmpty()
        }

        test("application 은 infrastructure 와 기술 라이브러리를 import 하지 않는다") {
            val forbidden =
                listOf(
                    "$root.infrastructure.",
                    "$root.shared.infrastructure.",
                    "$root.shared.web.",
                    "com.gijun.commerce.shared.infrastructure.",
                    "com.gijun.commerce.shared.web.",
                    "org.jetbrains.exposed.",
                    "org.apache.kafka.",
                    "org.springframework.kafka.",
                    "tools.jackson.",
                    "io.r2dbc.",
                    "reactor.",
                )
            application.filter { it.importsAny(forbidden) }.map { it.path }.shouldBeEmpty()
        }

        test("application 의 Spring 의존은 handler 의 @Service 하나뿐이다") {
            application
                .flatMap { file ->
                    file.imports
                        .filter { it.name.startsWith("org.springframework.") }
                        .filterNot { file in handlers && it.name == "org.springframework.stereotype.Service" }
                        .map { "${file.path}: ${it.name}" }
                }.shouldBeEmpty()
        }

        test("application 은 try · catch 를 쓰지 않는다") {
            val catching = Regex("""\b(try|catch|runCatching)\b""")
            application.filter { catching.containsMatchIn(it.text) }.map { it.path }.shouldBeEmpty()
        }

        test("인바운드 포트는 UseCase 하나에 메서드 하나다") {
            inboundPorts
                .interfaces()
                .filterNot { it.name.endsWith("UseCase") && it.functions().size == 1 }
                .map { it.name }
                .shouldBeEmpty()
        }

        test("핸들러는 command UseCase 와 query UseCase 를 함께 구현하지 않는다") {
            handlers
                .classes()
                .filter { handler ->
                    val parents = handler.parents().map { it.name }
                    parents.any { it in commandUseCases } && parents.any { it in queryUseCases }
                }.map { it.name }
                .shouldBeEmpty()
        }

        test("포트의 메서드는 전부 suspend 다") {
            (inboundPorts + outboundPorts)
                .interfaces()
                .flatMap { port -> port.functions().filterNot { it.hasSuspendModifier }.map { "${port.name}.${it.name}" } }
                .shouldBeEmpty()
        }

        test("아웃바운드 포트 이름은 인프라 접미사로 끝난다") {
            val suffixes =
                mapOf(
                    "persistence" to "Persistence",
                    "message" to "Message",
                    "cache" to "Cache",
                    "client" to "Client",
                    "storage" to "Storage",
                    "security" to "Security",
                )
            outboundPorts
                .interfaces()
                .filterNot { it.hasSealedModifier }
                .filterNot { port ->
                    val kind =
                        port.packagee
                            ?.name
                            ?.removePrefix("$root.application.port.outbound.")
                            ?.substringBefore('.')
                    suffixes[kind]?.let { port.name.endsWith("${it}Port") } == true
                }.map { it.name }
                .shouldBeEmpty()
        }

        test("WebAdapter 의 공개 메서드는 전부 suspend 다") {
            webAdapters
                .classes()
                .filter { it.name.endsWith("WebAdapter") }
                .flatMap { adapter ->
                    adapter
                        .functions()
                        .filter { it.hasPublicOrDefaultModifier && !it.hasSuspendModifier }
                        .map { "${adapter.name}.${it.name}" }
                }.shouldBeEmpty()
        }

        test("WebAdapter 이름은 <Agg>[Admin|Internal]{Command|Query}WebAdapter 꼴이다") {
            webAdapterClasses
                .filterNot { webAdapterName.matches(it.name) }
                .map { it.name }
                .shouldBeEmpty()
        }

        test("WebAdapter 경로는 노출 대상과 맞다: Admin 은 /api/admin, Internal 은 /internal, 그 밖은 둘 다 아니다") {
            webAdapterClasses
                .mapNotNull { adapter ->
                    val path = adapter.requestMappingPath() ?: return@mapNotNull "${adapter.name}: 클래스에 @RequestMapping 경로가 없다"
                    val admin = path == "/api/admin" || path.startsWith("/api/admin/")
                    val internal = path == "/internal" || path.startsWith("/internal/")
                    val matches =
                        when (webAdapterName.find(adapter.name)?.groupValues?.get(1)) {
                            "Admin" -> admin
                            "Internal" -> internal
                            else -> !admin && !internal
                        }
                    if (matches) null else "${adapter.name}: $path"
                }.shouldBeEmpty()
        }

        test("internal 은 조회만 있다: InternalCommandWebAdapter 는 없다") {
            webAdapterClasses
                .filter { it.name.endsWith("InternalCommandWebAdapter") }
                .map { it.name }
                .shouldBeEmpty()
        }

        test("CommandWebAdapter 는 query UseCase 에, QueryWebAdapter 는 command UseCase 에 의존하지 않는다") {
            webAdapterClasses
                .filter { adapter ->
                    when {
                        adapter.name.endsWith("CommandWebAdapter") -> adapter.dependsOn(queryUseCases)
                        adapter.name.endsWith("QueryWebAdapter") -> adapter.dependsOn(commandUseCases)
                        else -> false
                    }
                }.map { it.name }
                .shouldBeEmpty()
        }

        test("@RestController · @Controller 는 infrastructure.adapter.inbound.web 패키지에만 있다") {
            (files - webAdapters.toSet())
                .classes()
                .filter { it.hasAnnotationWithName("RestController", "Controller") }
                .map { "${it.name}: ${it.packagee?.name}" }
                .shouldBeEmpty()
        }

        test("inbound.web 의 @RestController · @Controller 는 이름이 WebAdapter 로 끝난다") {
            webAdapters
                .classes()
                .filter { it.hasAnnotationWithName("RestController", "Controller") }
                .filterNot { it.name.endsWith("WebAdapter") }
                .map { it.name }
                .shouldBeEmpty()
        }

        test("REST 진입점 이름은 Controller 가 아니라 WebAdapter 로 끝난다") {
            files
                .classes()
                .filter { it.name.endsWith("Controller") }
                .map { it.name }
                .shouldBeEmpty()
        }

        test("@KafkaListener 는 suspend 가 아니다") {
            files
                .classes()
                .methods()
                .filter { it.hasAnnotationWithName("KafkaListener") && it.hasSuspendModifier }
                .map { it.name }
                .shouldBeEmpty()
        }

        test("서비스 간 조회 클라이언트는 쓰기 HTTP 를 선언하지 않는다") {
            val writes =
                listOf("PostExchange", "PutExchange", "PatchExchange", "DeleteExchange")
                    .map { "org.springframework.web.service.annotation.$it" }
            (clientAdapters + outboundPorts)
                .filter { file -> file.imports.any { it.name in writes } }
                .map { it.path }
                .shouldBeEmpty()
        }

        test("금지 기술을 쓰지 않는다: @Transactional · JDBC · 마이그레이션 · Reactor Kafka · OpenFeign · Exposed DAO") {
            val forbidden =
                listOf(
                    "org.springframework.transaction.annotation.",
                    "org.springframework.jdbc.",
                    "org.flywaydb.",
                    "liquibase.",
                    "reactor.kafka.",
                    "org.springframework.cloud.openfeign.",
                    "org.jetbrains.exposed.v1.dao.",
                    "org.jetbrains.exposed.v1.core.dao.",
                )
            files.filter { it.importsAny(forbidden) }.map { it.path }.shouldBeEmpty()
        }

        test("서비스 예외는 RuntimeException 계열을 직접 상속하지 않는다") {
            val raw = setOf("RuntimeException", "Exception", "IllegalStateException", "IllegalArgumentException", "Throwable")
            files
                .classes()
                .filter { cls -> cls.parents().any { it.name in raw } }
                .map { it.name }
                .shouldBeEmpty()
        }

        test("domain 모델 이름은 Model 로 끝난다") {
            domain
                .filter { file ->
                    file.packagee
                        ?.name
                        ?.split('.')
                        ?.contains("model") == true
                }.classes()
                .filter { !it.hasEnumModifier && !it.hasSealedModifier }
                .filterNot { it.name.endsWith("Model") }
                .map { it.name }
                .shouldBeEmpty()
        }

        test("소스에 주석을 쓰지 않는다") {
            val comment = Regex("""(?m)^\s*(//|/\*|\*/|\*\s)|\s//\s""")
            files.filter { comment.containsMatchIn(it.text) }.map { it.path }.shouldBeEmpty()
        }
    })

private fun List<String>.shouldBeEmpty() {
    if (isNotEmpty()) throw AssertionError("규칙을 어긴 곳:\n" + joinToString("\n"))
}
