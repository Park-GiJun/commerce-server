package com.gijun.commerce.client.demo

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class SeedCatalogFileTest {
    @Serializable
    private data class SeedFile(
        val categories: List<SeedCategory>,
    )

    @Test
    fun generatedCatalogMatchesTheSeedFile() {
        val file = File(System.getProperty("commerce.seed.file"))
        val expected = Json.decodeFromString<SeedFile>(file.readText(Charsets.UTF_8)).categories
        assertEquals(
            expected,
            SeedCatalog.CATEGORIES,
            "SeedCatalog.kt 가 infra/seed/catalog.json 과 다르다. client/ 에서 ./gradlew :demo:generateSeed 로 다시 만든다",
        )
    }
}
