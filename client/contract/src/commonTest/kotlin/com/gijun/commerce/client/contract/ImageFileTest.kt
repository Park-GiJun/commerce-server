package com.gijun.commerce.client.contract

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImageFileTest {
    private fun bytes(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }

    private val jpeg = bytes(0xFF, 0xD8, 0xFF, 0xE0, 0x00)
    private val png = bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00)
    private val webp = bytes(0x52, 0x49, 0x46, 0x46, 0x10, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50, 0x56)

    @Test
    fun typeIsReadFromLeadingSignature() {
        assertEquals(ImageFileType.JPEG, ImageFileType.of(jpeg))
        assertEquals(ImageFileType.PNG, ImageFileType.of(png))
        assertEquals(ImageFileType.WEBP, ImageFileType.of(webp))
    }

    @Test
    fun otherFilesHaveNoType() {
        assertNull(ImageFileType.of(ByteArray(0)))
        assertNull(ImageFileType.of(bytes(0xFF, 0xD8)))
        assertNull(ImageFileType.of(png.copyOf(7)))
        assertNull(ImageFileType.of(webp.copyOf(11)))
        assertNull(ImageFileType.of(bytes(0x52, 0x49, 0x46, 0x46, 0x10, 0x00, 0x00, 0x00, 0x57, 0x41, 0x56, 0x45)))
        assertNull(ImageFileType.of(bytes(0x47, 0x49, 0x46, 0x38, 0x39, 0x61)))
        assertNull(ImageFileType.of("<svg xmlns=\"http://www.w3.org/2000/svg\"/>".encodeToByteArray()))
        assertNull(ImageFileType.of(bytes(0x25, 0x50, 0x44, 0x46)))
    }

    @Test
    fun contentTypeAndExtensionFollowF001() {
        assertEquals(listOf("image/jpeg", "image/png", "image/webp"), ImageFileType.entries.map { it.contentType })
        assertEquals(listOf("jpg", "png", "webp"), ImageFileType.entries.map { it.extension })
        assertEquals("image/jpeg,image/png,image/webp", ImageFileType.ACCEPT)
    }

    @Test
    fun sizeIsOneByteToTwoMebibytes() {
        assertEquals(2 * 1024 * 1024, CommerceRules.IMAGE_FILE_MAX_BYTES)
        assertFalse(CommerceRules.isImageFileSize(0))
        assertTrue(CommerceRules.isImageFileSize(1))
        assertTrue(CommerceRules.isImageFileSize(CommerceRules.IMAGE_FILE_MAX_BYTES))
        assertFalse(CommerceRules.isImageFileSize(CommerceRules.IMAGE_FILE_MAX_BYTES + 1))
    }

    @Test
    fun uploadedImageUrlIsImagesUploadsUuidDotExtension() {
        val uuid = "00000000-0000-4000-8000-000000000001"
        val url = CommerceRules.uploadedImageUrl(uuid, ImageFileType.WEBP)
        assertEquals("/images/uploads/$uuid.webp", url)
        assertTrue(CommerceRules.isImageUrl(url))
        assertEquals("/api/admin/products/images", AdminApiPaths.PRODUCT_IMAGES)
        assertEquals("file", AdminApiPaths.PRODUCT_IMAGE_PART)
        assertTrue(AdminApiPaths.PRODUCT_IMAGES.startsWith(AdminApiPaths.PRODUCTS + "/"))
    }
}
