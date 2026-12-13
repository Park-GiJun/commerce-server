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
    const val STRIP_STARTS_IN_DAYS = -STARTED_DAYS_AGO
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
                title = "Kadenz 출시 기념전",
                description = "Takt의 주력 기계식 키보드 Kadenz입니다. 풀배열부터 Mini 60%까지 배열별 모델과 함께 쓰는 키캡 · 스위치 · 손목 받침을 모았습니다.",
                startsInDays = -STARTED_DAYS_AGO,
                lastsDays = 30,
                displayOrder = 10,
                published = true,
                slugs =
                    listOf(
                        "kadenz-tkl-linear",
                        "kadenz-full-tactile",
                        "kadenz-pro-75-wireless",
                        "kadenz-mini-60",
                        "kadenz-65-wireless",
                        "kadenz-tkl-wireless-tactile",
                        "kadenz-pro-mini-60",
                        "coda-keycap-pbt",
                        "coda-switch-linear-36",
                        "coda-switch-tactile-36",
                        "coda-wrist-rest-tkl",
                        "coda-cable-coiled",
                    ),
                banner = "kadenz-launch",
            ),
            SeedExhibition(
                title = "마우스 주간",
                description = "초경량 Akzent와 인체공학 Synkope, 그 아래에 까는 Fermate 패드까지 한 주 동안 모아 보입니다.",
                startsInDays = -STARTED_DAYS_AGO,
                lastsDays = 7,
                displayOrder = 20,
                published = true,
                slugs =
                    listOf(
                        "akzent-wireless",
                        "akzent-pro-8k",
                        "synkope-wireless",
                        "synkope-wired",
                        "akzent-mini-wireless",
                        "synkope-vertical-wireless",
                        "synkope-pro-wireless",
                        "auftakt-wired",
                        "fermate-cloth-xxl",
                        "fermate-glass",
                        "coda-bungee",
                        "coda-ptfe-feet",
                    ),
                banner = "mouse-week",
            ),
            SeedExhibition(
                title = "방송 시작 세트",
                description = "마이크와 붐 암, 웹캠, 조명, 헤드셋까지 첫 방송에 필요한 장비를 한 번에 고릅니다.",
                startsInDays = -STARTED_DAYS_AGO,
                lastsDays = 30,
                displayOrder = 30,
                published = true,
                slugs =
                    listOf(
                        "arie-usb",
                        "arie-boom-arm",
                        "blende-fhd",
                        "resonanz-wireless",
                        "blende-ring-light",
                        "arie-pro",
                        "arie-pop-filter",
                        "arie-shock-mount",
                        "blende-4k",
                        "blende-light-bar",
                        "akkord-bar",
                        "arie-mini",
                    ),
                banner = "stream-setup",
            ),
            SeedExhibition(
                title = "화이트 에디션",
                description = "키보드와 마우스부터 헤드셋 · 마이크 · 스탠드까지, 흰색으로 맞춘 모델을 한자리에 모았습니다.",
                startsInDays = -STARTED_DAYS_AGO,
                lastsDays = 14,
                displayOrder = 40,
                published = true,
                slugs =
                    listOf(
                        "kadenz-75-wireless-white",
                        "akzent-wireless-white",
                        "resonanz-wireless-white",
                        "rondo-wireless-white",
                        "kadenz-full-wireless-white",
                        "tenuto-tkl-wireless-white",
                        "fermate-glass-white",
                        "oktave-wired-white",
                        "motiv-wireless-white",
                        "akkord-2ch-white",
                        "arie-usb-white",
                        "blende-fhd-white",
                        "coda-keycap-pbt-white",
                        "coda-headset-stand-white",
                    ),
                banner = "white-edition",
            ),
            SeedExhibition(
                title = "헤드셋 · 이어폰 모음전",
                description = "무선 Resonanz와 유선 Oktave, 이어폰 Motiv를 연결 방식별로 모았습니다.",
                startsInDays = 3,
                lastsDays = 14,
                displayOrder = 50,
                published = true,
                slugs =
                    listOf(
                        "resonanz-wireless",
                        "resonanz-pro",
                        "resonanz-open-wireless",
                        "oktave-wired",
                        "oktave-usb-71",
                        "motiv-wireless",
                        "motiv-pro-wireless",
                        "coda-headset-stand",
                    ),
            ),
            SeedExhibition(
                title = "Coda로 마무리하는 책상",
                description = "스탠드와 행어, 충전 독, 케이블까지 책상 위를 정리하는 Coda 액세서리를 모았습니다.",
                startsInDays = 5,
                lastsDays = 14,
                displayOrder = 60,
                published = true,
                slugs =
                    listOf(
                        "coda-headset-stand-dual",
                        "coda-headset-hanger",
                        "coda-charge-dock-duo",
                        "coda-charge-stand-rondo",
                        "coda-cable-usbc-2m",
                        "coda-cable-paracord",
                        "coda-wrist-rest-mouse",
                        "coda-grip-tape",
                    ),
            ),
            SeedExhibition(
                title = "패드로 즐기는 게임",
                description = "게임패드 Rondo와 매크로 패드, 소파에서 듣는 스피커를 모은 구성입니다.",
                startsInDays = 7,
                lastsDays = 14,
                displayOrder = 70,
                published = false,
                slugs =
                    listOf(
                        "rondo-wireless",
                        "rondo-pro",
                        "rondo-mobile",
                        "rondo-wired",
                        "kadenz-pad-12",
                        "kadenz-pad-24",
                        "akkord-2ch",
                        "coda-charge-dock",
                    ),
            ),
        )

    val STRIPS =
        listOf(
            SeedStrip("Takt가 문을 열었습니다. 키보드 · 마우스 · 헤드셋 라인업을 둘러보세요", lastsDays = 30, linkTo = null, ended = true),
            SeedStrip("마우스 주간 · Akzent 무선은 한 대만 담아도 배송비가 없습니다", lastsDays = 7, linkTo = "마우스 주간"),
        )

    val SALES =
        listOf(
            SeedSale("kadenz-tkl-linear", weekly = listOf(5, 4, 4, 3, 3, 2), lastHour = listOf(3, 2)),
            SeedSale("akzent-wireless", weekly = listOf(4, 4, 3, 3, 2, 2), lastHour = listOf(2)),
            SeedSale("resonanz-wireless", weekly = listOf(4, 3, 3, 3, 2), lastHour = listOf(2, 2)),
            SeedSale("fermate-cloth-xxl", weekly = listOf(3, 3, 2, 2, 2), lastHour = listOf(1)),
            SeedSale("kadenz-pro-75-wireless", weekly = listOf(3, 3, 2, 2, 1), lastHour = listOf(2)),
            SeedSale("auftakt-wired", weekly = listOf(3, 2, 2, 2, 1), lastHour = listOf(1, 1)),
            SeedSale("oktave-wired", weekly = listOf(3, 2, 2, 2)),
            SeedSale("rondo-wireless", weekly = listOf(2, 2, 2, 2), lastHour = listOf(1)),
            SeedSale("arie-usb", weekly = listOf(3, 2, 2)),
            SeedSale("synkope-wireless", weekly = listOf(2, 2, 2), lastHour = listOf(1)),
            SeedSale("blende-fhd", weekly = listOf(2, 2, 2)),
            SeedSale("metro-full", weekly = listOf(2, 2, 1), lastHour = listOf(1)),
            SeedSale("motiv-wireless", weekly = listOf(2, 2, 1)),
            SeedSale("coda-keycap-pbt", weekly = listOf(2, 2)),
            SeedSale("kadenz-mini-60", weekly = listOf(2, 1, 1)),
            SeedSale("akzent-pro-8k", weekly = listOf(2, 1)),
            SeedSale("tenuto-tkl-wireless", weekly = listOf(2, 1)),
            SeedSale("coda-wrist-rest-tkl", weekly = listOf(1, 1, 1)),
            SeedSale("fermate-cloth-m", weekly = listOf(1, 1)),
            SeedSale("akkord-bar", weekly = listOf(1, 1)),
            SeedSale("coda-headset-stand", weekly = listOf(1, 1)),
            SeedSale("arie-mini", weekly = listOf(1)),
            SeedSale("coda-bungee", weekly = listOf(1)),
            SeedSale("synkope-wired", weekly = listOf(1)),
            SeedSale("kadenz-75-wireless-white", weekly = listOf(2, 2, 1), lastHour = listOf(2)),
            SeedSale("akzent-wireless-white", weekly = listOf(2, 1, 1), lastHour = listOf(1)),
            SeedSale("kadenz-65-wireless", weekly = listOf(2, 1, 1), lastHour = listOf(1)),
            SeedSale("resonanz-wireless-white", weekly = listOf(2, 1)),
            SeedSale("blende-light-bar", weekly = listOf(2, 1)),
            SeedSale("rondo-mobile", weekly = listOf(1, 1), lastHour = listOf(1)),
            SeedSale("resonanz-open-wireless", weekly = listOf(1, 1)),
            SeedSale("synkope-vertical-wireless", weekly = listOf(1, 1)),
            SeedSale("coda-switch-tactile-36", weekly = listOf(1, 1)),
            SeedSale("akkord-bar-mini", weekly = listOf(1)),
            SeedSale("arie-usb-white", weekly = listOf(1)),
            SeedSale("coda-cable-usbc-2m", weekly = listOf(1)),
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
