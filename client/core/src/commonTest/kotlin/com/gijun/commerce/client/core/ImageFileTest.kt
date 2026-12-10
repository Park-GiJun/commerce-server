package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.rule.ImageFileProblem
import com.gijun.commerce.client.core.rule.ImageFileRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ErrorText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class ImageFileTest : FunSpec() {
    private val pngHead = intArrayOf(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    private fun png(size: Int): ByteArray = ByteArray(size) { if (it < pngHead.size) pngHead[it].toByte() else 0 }

    init {
        test("형식과 크기가 F001 을 따르면 파일을 받는다") {
            ImageFileRules.problem(png(pngHead.size)) shouldBe null
            ImageFileRules.problem(png(CommerceRules.IMAGE_FILE_MAX_BYTES)) shouldBe null
        }

        test("빈 파일, 형식, 크기 순으로 본다") {
            ImageFileRules.problem(ByteArray(0)) shouldBe ImageFileProblem.EMPTY
            ImageFileRules.problem("plain text".encodeToByteArray()) shouldBe ImageFileProblem.TYPE
            ImageFileRules.problem(ByteArray(CommerceRules.IMAGE_FILE_MAX_BYTES + 1)) shouldBe ImageFileProblem.TYPE
            ImageFileRules.problem(png(CommerceRules.IMAGE_FILE_MAX_BYTES + 1)) shouldBe ImageFileProblem.TOO_LARGE
        }

        test("문제마다 F001 의 에러코드와 읽을 수 있는 문구가 있다") {
            ImageFileProblem.EMPTY.errorCode shouldBe ApiErrorCode.INVALID_REQUEST
            ImageFileProblem.TYPE.errorCode shouldBe ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED
            ImageFileProblem.TOO_LARGE.errorCode shouldBe ApiErrorCode.IMAGE_TOO_LARGE
            AdminText.problem(ImageFileProblem.TYPE) shouldBe ErrorText.of(ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED)
            AdminText.problem(ImageFileProblem.TOO_LARGE) shouldBe ErrorText.of(ApiErrorCode.IMAGE_TOO_LARGE)
            listOf(ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED, ApiErrorCode.IMAGE_TOO_LARGE, ApiErrorCode.IMAGE_STORAGE_UNAVAILABLE).forEach {
                ErrorText.of(it) shouldNotBe ErrorText.UNKNOWN
            }
        }
    }
}
