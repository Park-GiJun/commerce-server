package com.gijun.commerce.client.core.gateway

import com.gijun.commerce.client.contract.DisplayApiPaths
import com.gijun.commerce.client.core.api.DisplayApi
import com.gijun.commerce.client.core.api.UnconnectedDisplayApi
import com.gijun.commerce.client.core.model.DisplayProduct
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.model.Promotion
import com.gijun.commerce.client.core.model.Promotions

class GatewayDisplayApi(
    transport: HttpTransport,
) : DisplayApi by UnconnectedDisplayApi {
    private val reader = GatewayReader(transport)

    override suspend fun promotions(): Promotions {
        val data = reader.obj(reader.read(DisplayApiPaths.PROMOTIONS))
        return Promotions(
            strip = data["strip"]?.let(::promotion),
            banners = reader.list(data["banners"]).map(::promotion),
        )
    }

    override suspend fun exhibitions(): List<Exhibition> {
        val data = reader.obj(reader.read(DisplayApiPaths.EXHIBITIONS))
        return reader.list(data["items"]).map(::exhibition)
    }

    override suspend fun exhibition(exhibitionId: String): Exhibition = exhibition(reader.read(DisplayApiPaths.exhibition(exhibitionId)))

    private fun promotion(node: Any?): Promotion {
        val fields = reader.obj(node)
        return Promotion(
            promotionId = reader.text(fields, "promotionId"),
            title = reader.text(fields, "title"),
            startsAtMillis = reader.millis(fields, "startsAt"),
            endsAtMillis = reader.millis(fields, "endsAt"),
            imageUrl = fields["imageUrl"] as String?,
            linkUrl = fields["linkUrl"] as String?,
        )
    }

    private fun exhibition(node: Any?): Exhibition {
        val fields = reader.obj(node)
        return Exhibition(
            exhibitionId = reader.text(fields, "exhibitionId"),
            title = reader.text(fields, "title"),
            description = fields["description"] as? String ?: "",
            startsAtMillis = reader.millis(fields, "startsAt"),
            endsAtMillis = reader.millis(fields, "endsAt"),
            products = reader.list(fields["products"]).map(::product),
        )
    }

    private fun product(node: Any?): DisplayProduct {
        val fields = reader.obj(node)
        return DisplayProduct(
            productId = reader.text(fields, "productId"),
            name = reader.text(fields, "name"),
            price = reader.long(fields, "price"),
            imageUrl = fields["imageUrl"] as String?,
            categoryId = fields["categoryId"] as String?,
        )
    }
}
