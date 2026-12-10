package com.gijun.commerce.client.contract

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe


class ImageFileTest : FunSpec() {
    private fun bytes(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }

    private val jpeg = bytes(0xFF, 0xD8, 0xFF, 0xE0, 0x00)
    private val png = bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00)
    private val webp = bytes(0x52, 0x49, 0x46, 0x46, 0x10, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50, 0x56)

    init {
        test("형식은 파일 앞머리의 서명으로 읽는다") {
            ImageFileType.of(jpeg) shouldBe ImageFileType.JPEG
            ImageFileType.of(png) shouldBe ImageFileType.PNG
            ImageFileType.of(webp) shouldBe ImageFileType.WEBP
        }

        test("그 밖의 파일은 형식이 없다") {
            ImageFileType.of(ByteArray(0)) shouldBe null
            ImageFileType.of(bytes(0xFF, 0xD8)) shouldBe null
            ImageFileType.of(png.copyOf(7)) shouldBe null
            ImageFileType.of(webp.copyOf(11)) shouldBe null
            ImageFileType.of(bytes(0x52, 0x49, 0x46, 0x46, 0x10, 0x00, 0x00, 0x00, 0x57, 0x41, 0x56, 0x45)) shouldBe null
            ImageFileType.of(bytes(0x47, 0x49, 0x46, 0x38, 0x39, 0x61)) shouldBe null
            ImageFileType.of("<svg xmlns=\"http://www.w3.org/2000/svg\"/>".encodeToByteArray()) shouldBe null
            ImageFileType.of(bytes(0x25, 0x50, 0x44, 0x46)) shouldBe null
        }

        test("Content-Type 과 확장자는 F001 을 따른다") {
            ImageFileType.entries.map { it.contentType } shouldBe listOf("image/jpeg", "image/png", "image/webp")
            ImageFileType.entries.map { it.extension } shouldBe listOf("jpg", "png", "webp")
            ImageFileType.ACCEPT shouldBe "image/jpeg,image/png,image/webp"
        }

        test("크기는 1바이트 이상 2MiB 이하다") {
            CommerceRules.IMAGE_FILE_MAX_BYTES shouldBe 2 * 1024 * 1024
            CommerceRules.isImageFileSize(0) shouldBe false
            CommerceRules.isImageFileSize(1) shouldBe true
            CommerceRules.isImageFileSize(CommerceRules.IMAGE_FILE_MAX_BYTES) shouldBe true
            CommerceRules.isImageFileSize(CommerceRules.IMAGE_FILE_MAX_BYTES + 1) shouldBe false
        }

        test("올린 이미지의 주소는 /images/uploads/ 아래의 UUID 에 확장자를 붙인 것이다") {
            val uuid = "00000000-0000-4000-8000-000000000001"
            val url = CommerceRules.uploadedImageUrl(uuid, ImageFileType.WEBP)
            url shouldBe "/images/uploads/$uuid.webp"
            CommerceRules.isImageUrl(url) shouldBe true
            AdminApiPaths.PRODUCT_IMAGES shouldBe "/api/admin/products/images"
            AdminApiPaths.PRODUCT_IMAGE_PART shouldBe "file"
            AdminApiPaths.PRODUCT_IMAGES.startsWith(AdminApiPaths.PRODUCTS + "/") shouldBe true
        }
    }
}
