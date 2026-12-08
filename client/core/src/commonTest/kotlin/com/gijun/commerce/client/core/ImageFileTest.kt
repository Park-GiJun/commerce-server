package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.rule.ImageFileProblem
import com.gijun.commerce.client.core.rule.ImageFileRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ErrorText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class ImageFileTest {
    private val pngHead = intArrayOf(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    private fun png(size: Int): ByteArray = ByteArray(size) { if (it < pngHead.size) pngHead[it].toByte() else 0 }

    @Test
    fun fileIsAcceptedWhenTypeAndSizeFollowF001() {
        assertNull(ImageFileRules.problem(png(pngHead.size)))
        assertNull(ImageFileRules.problem(png(CommerceRules.IMAGE_FILE_MAX_BYTES)))
    }

    @Test
    fun emptyThenTypeThenSize() {
        assertEquals(ImageFileProblem.EMPTY, ImageFileRules.problem(ByteArray(0)))
        assertEquals(ImageFileProblem.TYPE, ImageFileRules.problem("plain text".encodeToByteArray()))
        assertEquals(ImageFileProblem.TYPE, ImageFileRules.problem(ByteArray(CommerceRules.IMAGE_FILE_MAX_BYTES + 1)))
        assertEquals(ImageFileProblem.TOO_LARGE, ImageFileRules.problem(png(CommerceRules.IMAGE_FILE_MAX_BYTES + 1)))
    }

    @Test
    fun problemsMapToF001ErrorCodesAndReadableText() {
        assertEquals(ApiErrorCode.INVALID_REQUEST, ImageFileProblem.EMPTY.errorCode)
        assertEquals(ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED, ImageFileProblem.TYPE.errorCode)
        assertEquals(ApiErrorCode.IMAGE_TOO_LARGE, ImageFileProblem.TOO_LARGE.errorCode)
        assertEquals(ErrorText.of(ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED), AdminText.problem(ImageFileProblem.TYPE))
        assertEquals(ErrorText.of(ApiErrorCode.IMAGE_TOO_LARGE), AdminText.problem(ImageFileProblem.TOO_LARGE))
        listOf(ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED, ApiErrorCode.IMAGE_TOO_LARGE, ApiErrorCode.IMAGE_STORAGE_UNAVAILABLE).forEach {
            assertNotEquals(ErrorText.UNKNOWN, ErrorText.of(it))
        }
    }
}
