package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.core.model.NewExhibition
import com.gijun.commerce.client.core.model.NewPromotion
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.SalesWindow

internal class SeedExhibition(
    val title: String,
    val description: String,
    val startsInDays: Int,
    val lastsDays: Int,
    val displayOrder: Int,
    val published: Boolean,
    val slugs: List<String>,
    val banner: String? = null,
)

internal class SeedStrip(
    val title: String,
    val lastsDays: Int,
    val linkTo: String?,
    val ended: Boolean = false,
)

internal class SeedSale(
    val slug: String,
    val weekly: List<Int>,
    val lastHour: List<Int> = emptyList(),
)

internal object DemoDisplaySeed {
    private const val BANNER_PATH = "/images/banners/"
    private const val BANNER_EXTENSION = ".webp"
    private const val STARTED_DAYS_AGO = 1
    private const val WEEKLY_FIRST_HOURS_AGO = 3
    private const val WEEKLY_STEP_HOURS = 25
    private const val WEEKLY_SPREAD_HOURS = 7
    private const val WEEKLY_SPAN_HOURS = 160
    private const val LAST_HOUR_FIRST_MINUTES_AGO = 4
    private const val LAST_HOUR_STEP_MINUTES = 17
    private const val LAST_HOUR_SPREAD_MINUTES = 5
    private const val LAST_HOUR_SPAN_MINUTES = 50

    val EXHIBITIONS =
        listOf(
            SeedExhibition(
                title = "조립 PC 입문 기획전",
                description = "처음 조립하는 PC에 맞춘 구성입니다. CPU부터 케이스까지 순서대로 골라 담아 보세요.",
                startsInDays = -STARTED_DAYS_AGO,
                lastsDays = 30,
                displayOrder = 10,
                published = true,
                slugs =
                    listOf(
                        "cpu-6c",
                        "mb-matx-entry",
                        "ram-ddr5-16x2",
                        "ssd-nvme-1tb",
                        "psu-600-bronze",
                        "case-matx-mini",
                        "cooler-tower-single",
                        "gpu-entry-8g",
                    ),
                banner = "pc-build-starter",
            ),
            SeedExhibition(
                title = "키보드 주간",
                description = "기계식 · 무선 · 분리형 키보드와 함께 쓰는 손목 받침, 장패드를 모았습니다.",
                startsInDays = -STARTED_DAYS_AGO,
                lastsDays = 7,
                displayOrder = 20,
                published = true,
                slugs = listOf("kb-mech-87-red", "kb-mech-104-blue", "kb-wireless-slim", "kb-split-ergo", "pad-wrist-gel", "pad-cloth-large"),
                banner = "keyboard-week",
            ),
            SeedExhibition(
                title = "재택근무 책상 꾸리기",
                description = "모니터와 모니터 암, 웹캠과 헤드셋, 허브까지 책상 위를 한 번에 정리합니다.",
                startsInDays = -STARTED_DAYS_AGO,
                lastsDays = 30,
                displayOrder = 30,
                published = true,
                slugs =
                    listOf(
                        "mon-27-qhd-usbc",
                        "arm-single",
                        "webcam-fhd",
                        "headset-wireless",
                        "hub-usbc-7in1",
                        "mouse-vertical",
                        "stand-riser",
                        "speaker-soundbar",
                    ),
                banner = "home-office",
            ),
            SeedExhibition(
                title = "저장 장치 모음전",
                description = "NVMe SSD와 외장 SSD, NAS용 HDD를 용량별로 모았습니다.",
                startsInDays = 3,
                lastsDays = 14,
                displayOrder = 40,
                published = true,
                slugs = listOf("ssd-nvme-500", "ssd-nvme-1tb", "ssd-nvme-2tb", "ext-ssd-1tb", "ext-ssd-2tb", "hdd-8tb-nas"),
            ),
            SeedExhibition(
                title = "조용한 PC 만들기",
                description = "공랭 쿨러와 케이스 팬, 풀모듈러 파워로 소음을 줄이는 구성입니다.",
                startsInDays = 7,
                lastsDays = 14,
                displayOrder = 50,
                published = false,
                slugs = listOf("cooler-tower-dual", "fan-140-black", "psu-750-gold-mod", "case-mid-mesh", "thermal-paste-4g"),
            ),
        )

    val STRIPS =
        listOf(
            SeedStrip("가게를 열었습니다. 컴퓨터 주변기기와 PC 부품을 둘러보세요", lastsDays = 30, linkTo = null, ended = true),
            SeedStrip("키보드 주간 · 기계식 키보드는 한 대만 담아도 배송비가 없습니다", lastsDays = 7, linkTo = "키보드 주간"),
        )

    val SALES =
        listOf(
            SeedSale("kb-mech-87-red", weekly = listOf(5, 4, 4, 3, 3, 2), lastHour = listOf(3, 2)),
            SeedSale("mouse-wireless-silent", weekly = listOf(4, 4, 3, 3, 2, 2), lastHour = listOf(2)),
            SeedSale("ssd-nvme-1tb", weekly = listOf(4, 3, 3, 3, 2), lastHour = listOf(2, 2)),
            SeedSale("mon-27-qhd-165", weekly = listOf(3, 3, 2, 2, 2), lastHour = listOf(1)),
            SeedSale("ram-ddr5-16x2", weekly = listOf(3, 3, 2, 2, 1), lastHour = listOf(2)),
            SeedSale("pad-cloth-large", weekly = listOf(3, 2, 2, 2, 1), lastHour = listOf(1, 1)),
            SeedSale("hub-usbc-7in1", weekly = listOf(3, 2, 2, 2)),
            SeedSale("cable-hdmi-2m", weekly = listOf(2, 2, 2, 2), lastHour = listOf(1)),
            SeedSale("headset-wired-gaming", weekly = listOf(3, 2, 2)),
            SeedSale("cpu-6c", weekly = listOf(2, 2, 2), lastHour = listOf(1)),
            SeedSale("webcam-fhd", weekly = listOf(2, 2, 2)),
            SeedSale("kb-wireless-slim", weekly = listOf(2, 2, 1), lastHour = listOf(1)),
            SeedSale("ext-ssd-1tb", weekly = listOf(2, 2, 1)),
            SeedSale("cooler-tower-single", weekly = listOf(2, 2)),
            SeedSale("psu-600-bronze", weekly = listOf(2, 1, 1)),
            SeedSale("case-mid-mesh", weekly = listOf(2, 1)),
            SeedSale("arm-single", weekly = listOf(2, 1)),
            SeedSale("fan-120-3pack", weekly = listOf(1, 1, 1)),
            SeedSale("mb-matx-entry", weekly = listOf(1, 1)),
            SeedSale("usb-drive-128", weekly = listOf(1, 1)),
            SeedSale("gpu-entry-8g", weekly = listOf(1, 1)),
            SeedSale("thermal-paste-4g", weekly = listOf(1)),
            SeedSale("speaker-2ch", weekly = listOf(1)),
            SeedSale("mouse-gaming-wired", weekly = listOf(1)),
        )

    fun bannerUrl(name: String): String = BANNER_PATH + name + BANNER_EXTENSION

    fun arrange(
        planted: DemoSeed.Planted,
        now: Long,
    ): DemoState {
        var state = planted.state
        val exhibitionIds = mutableMapOf<String, String>()
        EXHIBITIONS.forEach { seed ->
            val startsAt = now + seed.startsInDays * SalesWindow.MILLIS_PER_DAY
            val endsAt = startsAt + seed.lastsDays * SalesWindow.MILLIS_PER_DAY
            val request =
                NewExhibition(
                    title = seed.title,
                    description = seed.description,
                    startsAtMillis = startsAt,
                    endsAtMillis = endsAt,
                    productIds = seed.slugs.map { planted.productIds.getValue(it) },
                    displayOrder = seed.displayOrder,
                )
            val created = state.createExhibition(request, now)
            state = if (seed.published) created.state.publishExhibition(created.value.exhibitionId, now).state else created.state
            exhibitionIds[seed.title] = created.value.exhibitionId
            if (seed.banner != null) {
                val banner =
                    NewPromotion(
                        placement = PromotionPlacement.BANNER,
                        title = seed.title,
                        startsAtMillis = startsAt,
                        endsAtMillis = endsAt,
                        imageUrl = bannerUrl(seed.banner),
                        linkUrl = Route.exhibitionUrl(created.value.exhibitionId),
                        displayOrder = seed.displayOrder,
                    )
                val made = state.createPromotion(banner, now)
                state = made.state.publishPromotion(made.value.promotionId, now).state
            }
        }
        STRIPS.forEach { seed ->
            val startsAt = now - STARTED_DAYS_AGO * SalesWindow.MILLIS_PER_DAY
            val strip =
                NewPromotion(
                    placement = PromotionPlacement.STRIP,
                    title = seed.title,
                    startsAtMillis = startsAt,
                    endsAtMillis = startsAt + seed.lastsDays * SalesWindow.MILLIS_PER_DAY,
                    linkUrl = seed.linkTo?.let { Route.exhibitionUrl(exhibitionIds.getValue(it)) },
                )
            val made = state.createPromotion(strip, now)
            val published = made.state.publishPromotion(made.value.promotionId, now).state
            state = if (seed.ended) published.endPromotion(made.value.promotionId, now).state else published
        }
        SALES.forEachIndexed { index, seed ->
            val productId = planted.productIds.getValue(seed.slug)
            seed.weekly.forEachIndexed { turn, quantity ->
                val hoursAgo = WEEKLY_FIRST_HOURS_AGO + (turn * WEEKLY_STEP_HOURS + index * WEEKLY_SPREAD_HOURS) % WEEKLY_SPAN_HOURS
                state = state.addSale(productId, quantity.toLong(), now - hoursAgo * SalesWindow.MILLIS_PER_HOUR)
            }
            seed.lastHour.forEachIndexed { turn, quantity ->
                val minutesAgo =
                    LAST_HOUR_FIRST_MINUTES_AGO + (turn * LAST_HOUR_STEP_MINUTES + index * LAST_HOUR_SPREAD_MINUTES) % LAST_HOUR_SPAN_MINUTES
                state = state.addSale(productId, quantity.toLong(), now - minutesAgo * SalesWindow.MILLIS_PER_MINUTE)
            }
        }
        return state.sweepBuckets(now)
    }
}
