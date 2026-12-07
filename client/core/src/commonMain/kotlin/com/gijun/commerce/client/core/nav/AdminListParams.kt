package com.gijun.commerce.client.core.nav

import com.gijun.commerce.client.contract.ApiQuery
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.ShipmentStatus

data class AdminProductParams(
    val status: ProductStatus? = null,
) {
    fun toUrl(): String = AdminSection.PRODUCTS.url + statusSearch(status?.name)

    companion object {
        fun parse(search: String): AdminProductParams = AdminProductParams(ProductStatus.of(PercentCodec.query(search)[ApiQuery.STATUS]))
    }
}

data class AdminShipmentParams(
    val status: ShipmentStatus? = null,
) {
    fun toUrl(): String = AdminSection.SHIPMENTS.url + statusSearch(status?.name)

    companion object {
        fun parse(search: String): AdminShipmentParams = AdminShipmentParams(ShipmentStatus.of(PercentCodec.query(search)[ApiQuery.STATUS]))
    }
}

data class AdminDisplayParams(
    val status: DisplayStatus? = null,
) {
    fun toUrl(section: AdminSection): String = section.url + statusSearch(status?.name)

    companion object {
        fun parse(search: String): AdminDisplayParams = AdminDisplayParams(DisplayStatus.of(PercentCodec.query(search)[ApiQuery.STATUS]))
    }
}

private fun statusSearch(status: String?): String = status?.let { "?" + ApiQuery.STATUS + "=" + PercentCodec.encode(it) }.orEmpty()
