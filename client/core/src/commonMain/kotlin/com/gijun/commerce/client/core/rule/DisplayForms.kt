package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.core.model.NewExhibition
import com.gijun.commerce.client.core.model.NewPromotion

enum class DisplayField {
    TITLE,
    DESCRIPTION,
    IMAGE_URL,
    LINK_URL,
    STARTS_AT,
    ENDS_AT,
    DISPLAY_ORDER,
    PRODUCTS,
}

object DisplayFormRules {
    fun displayOrder(text: String): Int? =
        if (text.isBlank()) DisplayRules.DISPLAY_ORDER_DEFAULT else text.trim().toIntOrNull()?.takeIf { DisplayRules.isDisplayOrder(it) }

    fun optionalUrl(text: String): String? = text.trim().ifEmpty { null }

    fun periodProblems(
        startsAtMillis: Long?,
        endsAtMillis: Long?,
    ): Set<DisplayField> =
        setOfNotNull(
            DisplayField.STARTS_AT.takeIf { startsAtMillis == null },
            DisplayField.ENDS_AT.takeIf { endsAtMillis == null || (startsAtMillis != null && !DisplayRules.isPeriod(startsAtMillis, endsAtMillis)) },
        )
}

data class PromotionForm(
    val placement: PromotionPlacement = PromotionPlacement.BANNER,
    val title: String = "",
    val imageUrl: String = "",
    val linkUrl: String = "",
    val startsAtMillis: Long? = null,
    val endsAtMillis: Long? = null,
    val displayOrder: String = "",
) {
    val problems: Set<DisplayField>
        get() {
            val image = DisplayFormRules.optionalUrl(imageUrl)
            val link = DisplayFormRules.optionalUrl(linkUrl)
            val imageWrong = if (image == null) placement == PromotionPlacement.BANNER else !DisplayRules.isLinkUrl(image)
            return setOfNotNull(
                DisplayField.TITLE.takeIf { !DisplayRules.isTitle(title.trim()) },
                DisplayField.IMAGE_URL.takeIf { imageWrong },
                DisplayField.LINK_URL.takeIf { link != null && !DisplayRules.isLinkUrl(link) },
                DisplayField.DISPLAY_ORDER.takeIf { DisplayFormRules.displayOrder(displayOrder) == null },
            ) + DisplayFormRules.periodProblems(startsAtMillis, endsAtMillis)
        }

    fun toRequest(): NewPromotion? {
        if (problems.isNotEmpty()) return null
        return NewPromotion(
            placement = placement,
            title = title.trim(),
            startsAtMillis = startsAtMillis ?: return null,
            endsAtMillis = endsAtMillis ?: return null,
            imageUrl = DisplayFormRules.optionalUrl(imageUrl),
            linkUrl = DisplayFormRules.optionalUrl(linkUrl),
            displayOrder = DisplayFormRules.displayOrder(displayOrder) ?: return null,
        )
    }
}

data class ExhibitionForm(
    val title: String = "",
    val description: String = "",
    val startsAtMillis: Long? = null,
    val endsAtMillis: Long? = null,
    val displayOrder: String = "",
    val productIds: List<String> = emptyList(),
) {
    val problems: Set<DisplayField>
        get() =
            setOfNotNull(
                DisplayField.TITLE.takeIf { !DisplayRules.isTitle(title.trim()) },
                DisplayField.DESCRIPTION.takeIf { !DisplayRules.isDescription(description.trim()) },
                DisplayField.DISPLAY_ORDER.takeIf { DisplayFormRules.displayOrder(displayOrder) == null },
                DisplayField.PRODUCTS.takeIf { !DisplayRules.isExhibitionProducts(productIds) },
            ) + DisplayFormRules.periodProblems(startsAtMillis, endsAtMillis)

    val canAddProduct: Boolean get() = productIds.size < DisplayRules.EXHIBITION_PRODUCTS_MAX

    fun add(productId: String): ExhibitionForm = if (productId in productIds || !canAddProduct) this else copy(productIds = productIds + productId)

    fun remove(productId: String): ExhibitionForm = copy(productIds = productIds - productId)

    fun move(
        productId: String,
        offset: Int,
    ): ExhibitionForm {
        val from = productIds.indexOf(productId)
        val to = from + offset
        if (from < 0 || to !in productIds.indices) return this
        val moved = productIds.toMutableList()
        moved[from] = moved[to]
        moved[to] = productId
        return copy(productIds = moved)
    }

    fun toRequest(): NewExhibition? {
        if (problems.isNotEmpty()) return null
        return NewExhibition(
            title = title.trim(),
            description = description.trim(),
            startsAtMillis = startsAtMillis ?: return null,
            endsAtMillis = endsAtMillis ?: return null,
            productIds = productIds,
            displayOrder = DisplayFormRules.displayOrder(displayOrder) ?: return null,
        )
    }
}
