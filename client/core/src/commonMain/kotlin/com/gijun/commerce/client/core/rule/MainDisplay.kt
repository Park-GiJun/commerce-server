package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.model.Promotions
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.model.Recommendations
import com.gijun.commerce.client.core.state.Load

object MainDisplay {
    fun nothingToShow(
        promotions: Load<Promotions>,
        exhibitions: Load<List<Exhibition>>,
        realtime: Load<List<RankedProduct>>,
        popular: Load<List<RankedProduct>>,
        recommendations: Load<Recommendations?>,
    ): Boolean {
        val shown = (promotions as? Load.Ready)?.value ?: return false
        val picked = (recommendations as? Load.Ready)?.value
        return shown.strip == null &&
            shown.banners.isEmpty() &&
            (exhibitions as? Load.Ready)?.value?.isEmpty() == true &&
            (realtime as? Load.Ready)?.value?.isEmpty() == true &&
            (popular as? Load.Ready)?.value?.isEmpty() == true &&
            recommendations is Load.Ready &&
            picked?.items.isNullOrEmpty()
    }
}
