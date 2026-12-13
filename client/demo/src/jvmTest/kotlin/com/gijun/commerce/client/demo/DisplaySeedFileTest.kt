package com.gijun.commerce.client.demo

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class DisplaySeedFileTest : FunSpec() {
    @Serializable
    private data class FileExhibition(
        val title: String,
        val description: String,
        val startsInDays: Int,
        val lastsDays: Int,
        val displayOrder: Int,
        val published: Boolean,
        val banner: String? = null,
        val products: List<String>,
    )

    @Serializable
    private data class FileStrip(
        val title: String,
        val startsInDays: Int,
        val lastsDays: Int,
        val linkTo: String? = null,
        val ended: Boolean = false,
    )

    @Serializable
    private data class DisplayFile(
        val exhibitions: List<FileExhibition>,
        val strips: List<FileStrip>,
    )

    init {
        test("더미의 전시 시드는 기간의 길이를 빼고 시드 파일과 같다") {
            val file = Json.decodeFromString<DisplayFile>(File(System.getProperty("commerce.display.seed.file")).readText(Charsets.UTF_8))
            val exhibitions =
                DemoDisplaySeed.EXHIBITIONS.map {
                    FileExhibition(it.title, it.description, it.startsInDays, it.lastsDays, it.displayOrder, it.published, it.banner, it.slugs)
                }
            val strips = DemoDisplaySeed.STRIPS.map { FileStrip(it.title, DemoDisplaySeed.STRIP_STARTS_IN_DAYS, it.lastsDays, it.linkTo, it.ended) }

            withClue("DemoDisplaySeed.kt 가 infra/seed/display.json 과 다르다. 둘을 함께 고친다") {
                file.exhibitions.map { it.copy(lastsDays = 0) } shouldBe exhibitions.map { it.copy(lastsDays = 0) }
                file.strips.map { it.copy(lastsDays = 0) } shouldBe strips.map { it.copy(lastsDays = 0) }
            }
            withClue("기간은 하루 이상이다") { (file.exhibitions.map { it.lastsDays } + file.strips.map { it.lastsDays }).all { it >= 1 } shouldBe true }
        }
    }
}
