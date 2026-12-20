package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.rule.ImageFileProblem
import com.gijun.commerce.client.core.rule.ProductField

object AdminText {
    private const val BYTES_PER_MEBIBYTE = 1_048_576

    const val ALL = "전체"
    const val ADMIN_ONLY_TITLE = "관리자만 볼 수 있습니다"
    const val ADMIN_ONLY_BODY = "분류 · 상품 · 재고 · 배송은 관리자 계정으로 로그인해야 다룰 수 있습니다."
    const val NO_PARENT = "없음 (대분류)"
    const val NO_VALUE = "-"
    const val CATEGORY_DEACTIVATE_WARNING = "비활성화한 분류는 되돌릴 수 없습니다. 새 상품을 받지 않고 구매자 화면의 분류에서 빠집니다. 이미 공개된 상품은 그대로 팔립니다."
    const val PRODUCT_PUBLISH_WARNING = "공개한 상품은 구매자 화면에 나오고 재고 0으로 시작합니다. 공개를 되돌리거나 가격을 바꾸는 기능은 아직 없습니다."
    const val RECEIPT_QUANTITY_RULE = "입고 수량을 1 이상의 숫자로 입력해 주세요"
    const val DELIVER_WARNING = "배송 완료로 바꾸면 되돌릴 수 없습니다."
    const val PICK_PRODUCT = "표에서 입고할 상품의 \"입고\"를 눌러 주세요."
    const val PICK_SHIPMENT = "표에서 배송 준비 중인 배송의 \"출고\"를 눌러 주세요."
    const val NO_LEAF = "활성 소분류가 없습니다. 분류 화면에서 소분류를 먼저 만들어 주세요."
    const val SHIP_WARNING = "출고하면 송장 번호를 고칠 수 없고 되돌릴 수 없습니다."
    const val PRODUCT_REGISTER_HINT = "등록한 상품은 표에서 \"공개\"를 눌러야 구매자에게 보입니다."
    const val IMAGE_URL_PLACEHOLDER = "https://… 또는 /images/…"

    const val MORE = "더 보기"
    const val BACK = "돌아가기"
    const val STOP = "그만두기"
    const val CLOSE = "닫기"
    const val PUBLISH = "공개"
    const val RECEIVE = "입고"
    const val SHIP = "출고"
    const val DELIVER = "배송 완료"
    const val SHOW_PRODUCTS = "상품 보기"
    const val PRODUCT_PUBLISH_TITLE = "상품 공개"
    const val CATEGORY_DEACTIVATE_TITLE = "분류 비활성화"

    const val CATEGORIES_SUB = "대 · 중 · 소분류를 만들고, 이름을 바꾸고, 비활성화합니다."
    const val PRODUCTS_SUB = "소분류에 상품을 등록하고 공개합니다."
    const val INVENTORY_SUB = "공개한 상품의 재고를 보고 입고합니다."
    const val SHIPMENTS_SUB = "결제된 주문의 배송을 출고하고 배송 완료로 바꿉니다."

    const val LOADING_CATEGORIES = "분류를 불러오는 중"
    const val LOADING_PRODUCTS = "상품을 불러오는 중"
    const val CATEGORIES_FAILED = "분류를 불러오지 못해 상품을 등록할 수 없습니다"
    const val PRODUCTS_FAILED = "상품을 불러오지 못해 기획전을 만들 수 없습니다"
    const val NO_STOCKS = "공개한 상품이 없습니다. 재고는 상품을 공개하면 0으로 생깁니다"

    fun noProducts(status: String?): String = if (status == null) "상품이 없습니다" else "$status 상태의 상품이 없습니다"

    fun noShipments(status: String?): String =
        if (status == null) "배송이 없습니다. 주문이 결제되면 배송 준비가 생깁니다" else "$status 상태의 배송이 없습니다"

    fun noPromotions(status: String?): String = if (status == null) "이벤트가 없습니다" else "$status 상태의 이벤트가 없습니다"

    fun noExhibitions(status: String?): String = if (status == null) "기획전이 없습니다" else "$status 상태의 기획전이 없습니다"

    fun shipmentOf(recipientName: String): String = "$recipientName 님의 배송"

    fun publishConfirm(
        name: String,
        warning: String,
    ): String = "\"$name\"을(를) 공개할까요? $warning"

    fun endConfirm(
        name: String,
        warning: String,
    ): String = "\"$name\"을(를) 종료할까요? $warning"

    fun discardConfirm(
        name: String,
        warning: String,
    ): String = "\"$name\"을(를) 버릴까요? $warning"

    fun categoryDeactivateConfirm(name: String): String = "\"$name\"을(를) 비활성화할까요? $CATEGORY_DEACTIVATE_WARNING"

    fun shipConfirm(
        recipientName: String,
        trackingNo: String,
    ): String = "${shipmentOf(recipientName)}을 송장 번호 ${trackingNo}로 출고할까요? $SHIP_WARNING"

    fun deliverConfirm(recipientName: String): String = "${shipmentOf(recipientName)}을 배송 완료로 바꿀까요? $DELIVER_WARNING"

    const val CATEGORY_LIST = "분류 목록"
    const val CATEGORY_EMPTY_TITLE = "분류가 없습니다"
    const val CATEGORY_EMPTY_BODY = "오른쪽 폼에서 대분류를 먼저 만들어 주세요."
    const val CATEGORY_RENAME = "이름 변경"
    const val CATEGORY_DEACTIVATE = "비활성화"
    const val CATEGORY_PICK_HINT = "목록의 \"+ 중분류\" · \"+ 소분류\"를 누르면 그 분류가 상위 분류로 잡힙니다."

    fun noChildren(parentDepth: Int): String = "${childDepth(parentDepth)}가 없습니다"

    fun childCounts(
        middle: Int,
        leaf: Int,
    ): String = "${depth(2)} ${Format.number(middle.toLong())} · ${depth(3)} ${Format.number(leaf.toLong())}"

    fun addChildTo(
        name: String,
        parentDepth: Int,
    ): String = "\"$name\"에 ${childDepth(parentDepth)} 만들기"

    fun actionOn(
        name: String,
        action: String,
    ): String = "\"$name\" $action"

    val categoryNameRule: String = "분류 이름을 1~${CommerceRules.CATEGORY_NAME_MAX_LENGTH}자로 입력해 주세요"

    val trackingNoRule: String =
        "송장 번호를 영문 대문자 · 숫자 · 하이픈(-)만 1~${CommerceRules.TRACKING_NO_MAX_LENGTH}자로 입력해 주세요"

    val imageUrlRule: String =
        "http:// · https://로 시작하는 주소나 /로 시작하는 경로를 공백 없이 ${Format.number(CommerceRules.IMAGE_URL_MAX_LENGTH.toLong())}자 안으로 입력해 주세요"

    val imageFileHint: String =
        "JPEG · PNG · WebP, ${CommerceRules.IMAGE_FILE_MAX_BYTES / BYTES_PER_MEBIBYTE}MiB까지 올릴 수 있습니다. 올리면 아래 주소 칸이 채워집니다."
    const val IMAGE_FILE_EMPTY = "빈 파일입니다. 그림 파일을 골라 주세요"
    const val IMAGE_UPLOADING = "그림을 올리는 중입니다"
    const val IMAGE_UPLOADED = "그림을 올렸습니다"

    fun problem(problem: ImageFileProblem): String =
        when (problem) {
            ImageFileProblem.EMPTY -> IMAGE_FILE_EMPTY
            ImageFileProblem.TYPE,
            ImageFileProblem.TOO_LARGE,
            -> ErrorText.of(problem.errorCode)
        }

    fun depth(depth: Int): String =
        when (depth) {
            1 -> "대분류"
            2 -> "중분류"
            else -> "소분류"
        }

    fun childDepth(parentDepth: Int?): String = depth((parentDepth ?: 0) + 1)

    fun status(status: CategoryStatus): String =
        when (status) {
            CategoryStatus.ACTIVE -> "활성"
            CategoryStatus.INACTIVE -> "비활성"
        }

    fun status(status: ProductStatus): String =
        when (status) {
            ProductStatus.DRAFT -> "공개 전"
            ProductStatus.PUBLISHED -> "공개"
        }

    fun problem(field: ProductField): String =
        when (field) {
            ProductField.CATEGORY -> "상품을 붙일 소분류를 골라 주세요"
            ProductField.NAME -> "상품 이름을 1~${CommerceRules.PRODUCT_NAME_MAX_LENGTH}자로 입력해 주세요"
            ProductField.DESCRIPTION -> "설명을 ${Format.number(CommerceRules.PRODUCT_DESCRIPTION_MAX_LENGTH.toLong())}자 안으로 입력해 주세요"
            ProductField.PRICE -> "가격을 1원 이상의 숫자로 입력해 주세요"
            ProductField.IMAGE_URL -> imageUrlRule
        }

    fun created(name: String): String = "\"$name\"을(를) 만들었습니다"

    fun renamed(name: String): String = "이름을 \"$name\"(으)로 바꿨습니다"

    fun deactivated(name: String): String = "\"$name\"을(를) 비활성화했습니다"

    fun registered(name: String): String = "\"$name\"을(를) 공개 전 상태로 등록했습니다"

    fun published(name: String): String = "\"$name\"을(를) 공개했습니다"

    fun received(
        name: String,
        quantity: Long,
        available: Long,
    ): String = "\"$name\" ${Format.number(quantity)}개를 입고했습니다. 가용 재고는 ${Format.number(available)}개입니다"

    fun shipped(trackingNo: String): String = "송장 번호 ${trackingNo}로 출고했습니다"

    const val DELIVERED = "배송 완료로 바꿨습니다"

    fun signedInAs(admin: Boolean): String = if (admin) "관리자로 로그인했습니다" else "로그인했습니다"

    fun loginNote(adminEmail: String): String =
        "더미 로그인입니다. 이메일 형식만 보고 이 브라우저에 남깁니다. 관리자 화면은 ${adminEmail}로 로그인하면 보입니다. " +
            "비밀번호와 토큰은 gateway에 붙일 때 생깁니다."
}
