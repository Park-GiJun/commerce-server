package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.ImageFile
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PEAR
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ImageUploadTest {
    private val demo = DemoFixture(user = DemoFixture.ADMIN)
    private val api = demo.api
    private val webpHead = intArrayOf(0x52, 0x49, 0x46, 0x46, 0x10, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50)

    private fun webp(size: Int = 64): ImageFile = ImageFile("그림 1.webp", ByteArray(size) { if (it < webpHead.size) webpHead[it].toByte() else 1 })

    @Test
    fun uploadReturnsUploadsUrlWithSniffedTypeAndSize() =
        runTest {
            val file = webp()
            val uploaded = api.uploadProductImage(file)

            assertTrue(uploaded.imageUrl.startsWith(CommerceRules.IMAGE_UPLOAD_PATH))
            assertTrue(uploaded.imageUrl.endsWith(".webp"))
            assertTrue(CommerceRules.isImageUrl(uploaded.imageUrl))
            assertEquals("image/webp", uploaded.contentType)
            assertEquals(file.bytes.size.toLong(), uploaded.size)
            assertContentEquals(file.bytes, api.uploadedImage(uploaded.imageUrl)?.bytes)
        }

    @Test
    fun sameFileTwiceMakesTwoObjects() =
        runTest {
            val file = webp()
            assertNotEquals(api.uploadProductImage(file).imageUrl, api.uploadProductImage(file).imageUrl)
        }

    @Test
    fun uploadedUrlGoesIntoProductAsIs() =
        runTest {
            val uploaded = api.uploadProductImage(webp())
            val created = api.createProduct(APPLE_PEAR, "올린 그림의 상품", "", 1_000, uploaded.imageUrl)
            assertEquals(uploaded.imageUrl, created.imageUrl)
        }

    @Test
    fun rejectsEmptyWrongTypeAndTooLarge() =
        runTest {
            val empty = assertFailsWith<ApiException> { api.uploadProductImage(ImageFile("a.webp", ByteArray(0))) }
            val text = assertFailsWith<ApiException> { api.uploadProductImage(ImageFile("a.webp", "not an image".encodeToByteArray())) }
            val large = assertFailsWith<ApiException> { api.uploadProductImage(webp(CommerceRules.IMAGE_FILE_MAX_BYTES + 1)) }

            assertEquals(ApiErrorCode.INVALID_REQUEST, empty.errorCode)
            assertEquals(ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED, text.errorCode)
            assertEquals(ApiErrorCode.IMAGE_TOO_LARGE, large.errorCode)
            assertEquals(CommerceRules.IMAGE_FILE_MAX_BYTES.toLong(), api.uploadProductImage(webp(CommerceRules.IMAGE_FILE_MAX_BYTES)).size)
        }

    @Test
    fun onlyAdminUploads() =
        runTest {
            demo.user = DemoFixture.BUYER
            assertEquals(ApiException.FORBIDDEN, assertFailsWith<ApiException> { api.uploadProductImage(webp()) }.httpStatus)
            demo.user = null
            assertEquals(ApiException.UNAUTHORIZED, assertFailsWith<ApiException> { api.uploadProductImage(webp()) }.httpStatus)
        }

    @Test
    fun uploadedImageSurvivesReloadFromStorage() =
        runTest {
            val file = webp()
            val uploaded = api.uploadProductImage(file)
            val reloaded = DemoFixture(storage = demo.storage, user = DemoFixture.ADMIN).api
            assertContentEquals(file.bytes, reloaded.uploadedImage(uploaded.imageUrl)?.bytes)
            assertNull(reloaded.uploadedImage("/images/uploads/none.webp"))
        }

    @Test
    fun resetForgetsUploadedImages() =
        runTest {
            val uploaded = api.uploadProductImage(webp())
            api.reset()
            assertNull(api.uploadedImage(uploaded.imageUrl))
            assertNull(DemoFixture(storage = demo.storage, user = DemoFixture.ADMIN).api.uploadedImage(uploaded.imageUrl))
        }
}
