package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.ImageFile
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PEAR
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class ImageUploadTest : FunSpec() {
    private val demo = DemoFixture(user = DemoFixture.ADMIN)
    private val api = demo.api
    private val webpHead = intArrayOf(0x52, 0x49, 0x46, 0x46, 0x10, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50)

    private fun webp(size: Int = 64): ImageFile = ImageFile("그림 1.webp", ByteArray(size) { if (it < webpHead.size) webpHead[it].toByte() else 1 })

    init {
        isolationMode = IsolationMode.InstancePerRoot

        test("올리면 uploads 주소와 읽어 낸 형식 · 크기를 준다") {
            val file = webp()
            val uploaded = api.uploadProductImage(file)

            uploaded.imageUrl.startsWith(CommerceRules.IMAGE_UPLOAD_PATH) shouldBe true
            uploaded.imageUrl.endsWith(".webp") shouldBe true
            CommerceRules.isImageUrl(uploaded.imageUrl) shouldBe true
            uploaded.contentType shouldBe "image/webp"
            uploaded.size shouldBe file.bytes.size.toLong()
            api.uploadedImage(uploaded.imageUrl)?.bytes shouldBe file.bytes
        }

        test("같은 파일을 두 번 올리면 객체가 둘이다") {
            val file = webp()
            api.uploadProductImage(file).imageUrl shouldNotBe api.uploadProductImage(file).imageUrl
        }

        test("올린 주소는 상품에 그대로 들어간다") {
            val uploaded = api.uploadProductImage(webp())
            val created = api.createProduct(APPLE_PEAR, "올린 그림의 상품", "", 1_000, uploaded.imageUrl)
            created.imageUrl shouldBe uploaded.imageUrl
        }

        test("빈 파일, 틀린 형식, 너무 큰 파일은 받지 않는다") {
            val empty = shouldThrow<ApiException> { api.uploadProductImage(ImageFile("a.webp", ByteArray(0))) }
            val text = shouldThrow<ApiException> { api.uploadProductImage(ImageFile("a.webp", "not an image".encodeToByteArray())) }
            val large = shouldThrow<ApiException> { api.uploadProductImage(webp(CommerceRules.IMAGE_FILE_MAX_BYTES + 1)) }

            empty.errorCode shouldBe ApiErrorCode.INVALID_REQUEST
            text.errorCode shouldBe ApiErrorCode.IMAGE_TYPE_NOT_SUPPORTED
            large.errorCode shouldBe ApiErrorCode.IMAGE_TOO_LARGE
            api.uploadProductImage(webp(CommerceRules.IMAGE_FILE_MAX_BYTES)).size shouldBe CommerceRules.IMAGE_FILE_MAX_BYTES.toLong()
        }

        test("관리자만 올린다") {
            demo.user = DemoFixture.BUYER
            shouldThrow<ApiException> { api.uploadProductImage(webp()) }.httpStatus shouldBe ApiException.FORBIDDEN
            demo.user = null
            shouldThrow<ApiException> { api.uploadProductImage(webp()) }.httpStatus shouldBe ApiException.UNAUTHORIZED
        }

        test("올린 이미지는 저장소에서 다시 읽어도 남는다") {
            val file = webp()
            val uploaded = api.uploadProductImage(file)
            val reloaded = DemoFixture(storage = demo.storage, user = DemoFixture.ADMIN).api
            reloaded.uploadedImage(uploaded.imageUrl)?.bytes shouldBe file.bytes
            reloaded.uploadedImage("/images/uploads/none.webp") shouldBe null
        }

        test("초기화하면 올린 이미지가 없어진다") {
            val uploaded = api.uploadProductImage(webp())
            api.reset()
            api.uploadedImage(uploaded.imageUrl) shouldBe null
            DemoFixture(storage = demo.storage, user = DemoFixture.ADMIN).api.uploadedImage(uploaded.imageUrl) shouldBe null
        }
    }
}
