package com.gijun.commerce.client.web.feature.admin.overview

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.AdminExhibition
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.AdminPromotion
import com.gijun.commerce.client.core.model.AdminShipmentQuery
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.Shipment
import com.gijun.commerce.client.core.rule.Tally
import com.gijun.commerce.client.core.rule.TallyPage
import com.gijun.commerce.client.web.app.Backend

private const val ONE_PAGE = 1
private const val STOCK_PAGES = 4

internal suspend fun readyShipments(): Tally<Shipment> =
    Tally.of(ONE_PAGE) { cursor ->
        val page = Backend.api.adminShipments(AdminShipmentQuery(ShipmentStatus.READY, cursor, CommerceRules.PAGE_SIZE_MAX))
        TallyPage(page.items, page.nextCursor)
    }

internal suspend fun draftProducts(): Tally<Product> = Tally.of(ONE_PAGE) { cursor -> productPage(ProductStatus.DRAFT, cursor) }

internal suspend fun soldOutProducts(): Tally<Product> =
    Tally.of(STOCK_PAGES, matches = { Backend.api.stock(it.productId).availableQuantity == 0L }) { cursor ->
        productPage(ProductStatus.PUBLISHED, cursor)
    }

internal suspend fun visiblePromotions(): Tally<AdminPromotion> =
    Tally.of(ONE_PAGE, matches = { it.visible }) { cursor ->
        val page = Backend.display.adminPromotions(AdminDisplayQuery(DisplayStatus.PUBLISHED, cursor, DisplayRules.RANKING_SIZE_MAX))
        TallyPage(page.items, page.nextCursor)
    }

internal suspend fun visibleExhibitions(): Tally<AdminExhibition> =
    Tally.of(ONE_PAGE, matches = { it.visible }) { cursor ->
        val page = Backend.display.adminExhibitions(AdminDisplayQuery(DisplayStatus.PUBLISHED, cursor, DisplayRules.RANKING_SIZE_MAX))
        TallyPage(page.items, page.nextCursor)
    }

private suspend fun productPage(
    status: ProductStatus,
    cursor: String?,
): TallyPage<Product> {
    val page = Backend.api.adminProducts(AdminProductQuery(status, cursor, CommerceRules.PAGE_SIZE_MAX))
    return TallyPage(page.items, page.nextCursor)
}
