package com.gijun.commerce.client.core.model

import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.contract.RecommendationBasis

data class Promotion(
    val promotionId: String,
    val title: String,
    val startsAtMillis: Long,
    val endsAtMillis: Long,
    val imageUrl: String? = null,
    val linkUrl: String? = null,
)

data class Promotions(
    val strip: Promotion? = null,
    val banners: List<Promotion> = emptyList(),
)

data class DisplayProduct(
    val productId: String,
    val name: String,
    val price: Long,
    val imageUrl: String? = null,
    val categoryId: String? = null,
)

data class RankedProduct(
    val rank: Int,
    val product: DisplayProduct,
)

data class Exhibition(
    val exhibitionId: String,
    val title: String,
    val description: String,
    val startsAtMillis: Long,
    val endsAtMillis: Long,
    val products: List<DisplayProduct>,
)

data class Recommendations(
    val basis: RecommendationBasis,
    val items: List<DisplayProduct>,
)

data class NewPromotion(
    val placement: PromotionPlacement,
    val title: String,
    val startsAtMillis: Long,
    val endsAtMillis: Long,
    val imageUrl: String? = null,
    val linkUrl: String? = null,
    val displayOrder: Int = DisplayRules.DISPLAY_ORDER_DEFAULT,
)

data class NewExhibition(
    val title: String,
    val description: String,
    val startsAtMillis: Long,
    val endsAtMillis: Long,
    val productIds: List<String>,
    val displayOrder: Int = DisplayRules.DISPLAY_ORDER_DEFAULT,
)

data class AdminPromotion(
    val promotionId: String,
    val placement: PromotionPlacement,
    val title: String,
    val startsAtMillis: Long,
    val endsAtMillis: Long,
    val displayOrder: Int,
    val status: DisplayStatus,
    val visible: Boolean,
    val createdAtMillis: Long,
    val imageUrl: String? = null,
    val linkUrl: String? = null,
    val publishedAtMillis: Long? = null,
    val endedAtMillis: Long? = null,
)

data class AdminExhibition(
    val exhibitionId: String,
    val title: String,
    val description: String,
    val startsAtMillis: Long,
    val endsAtMillis: Long,
    val displayOrder: Int,
    val status: DisplayStatus,
    val visible: Boolean,
    val createdAtMillis: Long,
    val productCount: Int,
    val products: List<DisplayProduct> = emptyList(),
    val publishedAtMillis: Long? = null,
    val endedAtMillis: Long? = null,
)

data class AdminDisplayQuery(
    val status: DisplayStatus? = null,
    val cursor: String? = null,
    val size: Int = DisplayRules.RANKING_SIZE_DEFAULT,
)

data class AdminPromotionPage(
    val items: List<AdminPromotion>,
    val nextCursor: String? = null,
)

data class AdminExhibitionPage(
    val items: List<AdminExhibition>,
    val nextCursor: String? = null,
)
