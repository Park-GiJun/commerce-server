package com.gijun.commerce.contracts

import io.kotest.assertions.withClue
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlin.io.path.exists
import kotlin.io.path.readText

@DisplayName("토픽 목록 파일")
class TopicsFileTest :
    FunSpec({
        test("infra/kafka/topics.txt 는 CommerceTopics 에서 만든 것과 같다") {
            val path = TopicsFile.path()
            withClue("CommerceTopics 와 $path 가 다르다. ${TopicsFile.REGENERATE} 로 다시 만든다") {
                path.exists() shouldBe true
                path.readText().replace("\r\n", "\n") shouldBe TopicsFile.render()
            }
        }

        test("토픽마다 DLT 가 원본과 같은 파티션 수로 바로 뒤에 온다") {
            val lines =
                TopicsFile
                    .render()
                    .lines()
                    .filter { it.isNotBlank() && !it.startsWith("#") }

            lines.size shouldBe CommerceTopics.PARTITIONS.size * 2
            lines.chunked(2).forEach { (topic, dlt) ->
                val (name, partitions) = topic.split(" ")
                dlt shouldBe "${CommerceTopics.dltOf(name)} $partitions"
            }
        }
    })
