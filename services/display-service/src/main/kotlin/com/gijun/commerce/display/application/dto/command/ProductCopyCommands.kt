package com.gijun.commerce.display.application.dto.command

import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel

data class ApplyProductPublishedCommand(
    val eventId: String,
    val copy: ProductCopyModel,
) {
    init {
        require(eventId.isNotBlank()) { "eventId 는 비어 있을 수 없다" }
    }
}

data class BackfillProductCopiesCommand(
    val pageSize: Int,
) {
    init {
        require(pageSize in MIN_PAGE_SIZE..MAX_PAGE_SIZE) { "채우기 페이지 크기는 $MIN_PAGE_SIZE~$MAX_PAGE_SIZE 이다: $pageSize" }
    }

    companion object {
        const val MIN_PAGE_SIZE = 1
        const val MAX_PAGE_SIZE = 50
    }
}
