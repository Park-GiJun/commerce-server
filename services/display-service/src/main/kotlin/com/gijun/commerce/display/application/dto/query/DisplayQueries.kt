package com.gijun.commerce.display.application.dto.query

import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.display.vo.PageSize
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId

data class ListAdminPromotionsQuery(
    val status: DisplayStatus? = null,
    val size: PageSize = PageSize.DEFAULT,
    val cursor: AdminDisplayCursor? = null,
) {
    init {
        require(cursor == null || cursor.kind == AdminDisplayCursor.Kind.PROMOTION) { "행사 목록의 커서가 아니다" }
    }
}

data class ListAdminExhibitionsQuery(
    val status: DisplayStatus? = null,
    val size: PageSize = PageSize.DEFAULT,
    val cursor: AdminDisplayCursor? = null,
) {
    init {
        require(cursor == null || cursor.kind == AdminDisplayCursor.Kind.EXHIBITION) { "기획전 목록의 커서가 아니다" }
    }
}

data class GetExhibitionQuery(
    val exhibitionId: ExhibitionId,
)

data class GetAdminExhibitionQuery(
    val exhibitionId: ExhibitionId,
)
