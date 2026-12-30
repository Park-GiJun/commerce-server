package com.gijun.commerce.client.contract

object CommerceRules {
    const val CART_QUANTITY_MIN = 1L
    const val CART_QUANTITY_MAX = 99L
    const val CART_LINE_LIMIT = 20
    const val FREE_SHIPPING_THRESHOLD = 50_000L
    const val SHIPPING_FEE = 3_000L
    const val ORDER_AMOUNT_LIMIT = 100_000_000_000L
    const val PAYMENT_WINDOW_MINUTES = 30L
    const val EXPIRY_GRACE_MINUTES = 5L
    const val CARD_NUMBER_LENGTH = 16
    const val CARD_LAST_DIGITS = 4
    const val CARD_SUFFIX_INSUFFICIENT_FUNDS = "0000"
    const val CARD_SUFFIX_CARD_EXPIRED = "9999"
    const val CATEGORY_MAX_DEPTH = 3
    const val CATEGORY_NAME_MAX_LENGTH = 30
    const val PRODUCT_NAME_MAX_LENGTH = 100
    const val PRODUCT_DESCRIPTION_MAX_LENGTH = 1_000
    const val TRACKING_NO_MAX_LENGTH = 30
    const val SEARCH_QUERY_MAX_LENGTH = 50
    const val PAGE_SIZE_MIN = 1
    const val PAGE_SIZE_MAX = 50
    const val PAGE_SIZE_DEFAULT = 20
    const val IMAGE_URL_MAX_LENGTH = 2_048
    const val IMAGE_FILE_MAX_BYTES = 2_097_152
    const val IMAGE_PATH = "/images/"
    const val IMAGE_UPLOAD_PATH = IMAGE_PATH + "uploads/"
    const val RECIPIENT_NAME_MAX_LENGTH = 50
    const val RECIPIENT_PHONE_MIN_LENGTH = 9
    const val RECIPIENT_PHONE_MAX_LENGTH = 13
    const val ADDRESS_MAX_LENGTH = 200
    const val EMAIL_MAX_LENGTH = 254
    const val PASSWORD_MIN_LENGTH = 8
    const val PASSWORD_MAX_BYTES = 72

    private const val EMAIL_SEPARATOR = '@'
    private val PRODUCT_ID = Regex("^P[0-9]{4,9}$")
    private val CATEGORY_ID = Regex("^C[0-9]{4,9}$")
    private val UUID = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    private val RECIPIENT_PHONE = Regex("^[0-9-]{$RECIPIENT_PHONE_MIN_LENGTH,$RECIPIENT_PHONE_MAX_LENGTH}$")
    private val TRACKING_NO = Regex("^[A-Z0-9-]{1,$TRACKING_NO_MAX_LENGTH}$")
    private val IMAGE_URL_PREFIXES = listOf("https://", "http://", "/")

    fun isProductId(value: String): Boolean = PRODUCT_ID.matches(value)

    fun isCategoryId(value: String): Boolean = CATEGORY_ID.matches(value)

    fun isOrderId(value: String): Boolean = UUID.matches(value)

    fun isShipmentId(value: String): Boolean = UUID.matches(value)

    fun isRecipientName(trimmed: String): Boolean = trimmed.length in 1..RECIPIENT_NAME_MAX_LENGTH

    fun isRecipientPhone(value: String): Boolean = RECIPIENT_PHONE.matches(value)

    fun isAddress(trimmed: String): Boolean = trimmed.length in 1..ADDRESS_MAX_LENGTH

    fun isCategoryName(trimmed: String): Boolean = trimmed.length in 1..CATEGORY_NAME_MAX_LENGTH

    fun isProductName(trimmed: String): Boolean = trimmed.length in 1..PRODUCT_NAME_MAX_LENGTH

    fun isProductDescription(trimmed: String): Boolean = trimmed.length <= PRODUCT_DESCRIPTION_MAX_LENGTH

    fun isTrackingNo(value: String): Boolean = TRACKING_NO.matches(value)

    fun isEmail(value: String): Boolean {
        val at = value.indexOf(EMAIL_SEPARATOR)
        return value.length <= EMAIL_MAX_LENGTH &&
            value.none { it.isWhitespace() } &&
            at > 0 &&
            at < value.length - 1 &&
            at == value.lastIndexOf(EMAIL_SEPARATOR)
    }

    fun isPassword(value: String): Boolean =
        value.length >= PASSWORD_MIN_LENGTH && value.encodeToByteArray().size <= PASSWORD_MAX_BYTES

    fun isPageSize(size: Int): Boolean = size in PAGE_SIZE_MIN..PAGE_SIZE_MAX

    fun isSearchQuery(trimmed: String): Boolean = trimmed.length in 1..SEARCH_QUERY_MAX_LENGTH

    fun isImageFileSize(bytes: Int): Boolean = bytes in 1..IMAGE_FILE_MAX_BYTES

    fun uploadedImageUrl(
        uuid: String,
        type: ImageFileType,
    ): String = IMAGE_UPLOAD_PATH + uuid + "." + type.extension

    fun isImageUrl(value: String): Boolean =
        value.length in 1..IMAGE_URL_MAX_LENGTH &&
            IMAGE_URL_PREFIXES.any { value.startsWith(it) } &&
            value.none { it.isWhitespace() || it.isISOControl() }
}
