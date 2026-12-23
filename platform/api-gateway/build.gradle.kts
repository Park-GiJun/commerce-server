plugins {
    id("commerce.spring-service")
}

dependencies {
    implementation("org.springframework.cloud:spring-cloud-starter-gateway-server-webmvc")
    implementation("org.springframework.cloud:spring-cloud-starter-config")
    implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")
    implementation("org.springframework.boot:spring-boot-starter-opentelemetry")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.apache.httpcomponents.client5:httpclient5")

    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
}

tasks.test {
    inputs
        .file(rootProject.file("platform/config-server/src/main/resources/config-repo/api-gateway.yml"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
