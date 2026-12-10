package com.gijun.commerce.client.demo

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class SeedCatalogFileTest : FunSpec() {
    @Serializable
    private data class SeedFile(
        val categories: List<SeedCategory>,
    )

    init {
        test("만든 SeedCatalog 는 시드 파일과 같다") {
            val file = File(System.getProperty("commerce.seed.file"))
            val expected = Json.decodeFromString<SeedFile>(file.readText(Charsets.UTF_8)).categories
            withClue("SeedCatalog.kt 가 infra/seed/catalog.json 과 다르다. client/ 에서 ./gradlew :demo:generateSeed 로 다시 만든다") { SeedCatalog.CATEGORIES shouldBe expected }
        }
    }
}
