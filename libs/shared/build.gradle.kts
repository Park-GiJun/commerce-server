plugins {
    id("commerce.kotlin")
    id("commerce.testing")
    `java-library`
    `java-test-fixtures`
}

dependencies {
    api(platform(libs.spring.boot.dependencies))

    api(project(":libs:kernel"))
    implementation(project(":libs:contracts"))
    api(libs.exposed.core)
    api(libs.exposed.jdbc)
    api(libs.exposed.json)
    api(libs.exposed.java.time)
    api("com.zaxxer:HikariCP")
    implementation("org.postgresql:postgresql")
    implementation(libs.kotlin.logging)

    compileOnly("org.springframework.boot:spring-boot-starter-webmvc")
    compileOnly("org.springframework.boot:spring-boot-starter-kafka")
    compileOnly("tools.jackson.module:jackson-module-kotlin")
    compileOnly("io.micrometer:micrometer-core")
    compileOnly("io.micrometer:micrometer-tracing")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc")
    testImplementation("org.springframework.boot:spring-boot-starter-kafka")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("tools.jackson.module:jackson-module-kotlin")
    testImplementation("io.micrometer:micrometer-core")
    testImplementation("org.testcontainers:testcontainers")

    testFixturesApi(platform(libs.spring.boot.dependencies))
    testFixturesApi(libs.embedded.postgres)
    testFixturesApi(libs.exposed.jdbc)
    testFixturesApi(libs.kotest.runner.junit5)
    testFixturesApi(libs.konsist)
}
