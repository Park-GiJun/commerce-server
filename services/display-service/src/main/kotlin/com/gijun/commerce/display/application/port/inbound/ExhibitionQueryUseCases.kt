package com.gijun.commerce.display.application.port.inbound

import com.gijun.commerce.display.application.dto.query.GetAdminExhibitionQuery
import com.gijun.commerce.display.application.dto.query.GetExhibitionQuery
import com.gijun.commerce.display.application.dto.query.ListAdminExhibitionsQuery
import com.gijun.commerce.display.application.dto.result.AdminExhibitionPageResult
import com.gijun.commerce.display.application.dto.result.AdminExhibitionResult
import com.gijun.commerce.display.application.dto.result.ExhibitionResult

interface GetVisibleExhibitionsUseCase {
    fun getVisibleExhibitions(): List<ExhibitionResult>
}

interface GetExhibitionUseCase {
    fun getExhibition(query: GetExhibitionQuery): ExhibitionResult
}

interface ListAdminExhibitionsUseCase {
    fun listAdminExhibitions(query: ListAdminExhibitionsQuery): AdminExhibitionPageResult
}

interface GetAdminExhibitionUseCase {
    fun getAdminExhibition(query: GetAdminExhibitionQuery): AdminExhibitionResult
}
