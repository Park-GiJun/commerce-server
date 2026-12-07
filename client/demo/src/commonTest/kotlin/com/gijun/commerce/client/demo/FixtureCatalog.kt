package com.gijun.commerce.client.demo

internal object FixtureCatalog {
    const val IMAGE = "/images/products/fixture.webp"
    private const val RECEIPT_KEY = "fixture"

    private class Leaf(
        val name: String,
        val products: List<Item>,
        val active: Boolean = true,
    )

    private class Item(
        val name: String,
        val description: String,
        val price: Long,
        val stock: Long,
        val published: Boolean = true,
        val image: Boolean = true,
    )

    private val TREE: List<Pair<String, List<Pair<String, List<Leaf>>>>> =
        listOf(
            "식품" to
                listOf(
                    "과일" to
                        listOf(
                            Leaf(
                                "사과 · 배",
                                listOf(
                                    Item("부사 사과 3kg", "아삭하고 단맛이 진한 가정용 사과입니다.", 18_900, 40),
                                    Item("신고 배 5kg", "과즙이 많은 선물용 배입니다.", 34_000, 25),
                                ),
                            ),
                            Leaf(
                                "감귤",
                                listOf(
                                    Item("제주 감귤 4.5kg", "새콤달콤한 노지 감귤입니다.", 15_800, 60),
                                    Item("한라봉 3kg", "향이 진한 한라봉입니다. 지금은 재고가 없습니다.", 29_500, 0),
                                ),
                            ),
                        ),
                    "음료" to
                        listOf(
                            Leaf(
                                "커피",
                                listOf(
                                    Item("에티오피아 원두 500g", "꽃향과 산미가 있는 중배전 원두입니다.", 21_000, 30),
                                    Item("드립백 커피 30개입", "한 잔씩 내려 마시는 드립백입니다.", 16_500, 80),
                                ),
                            ),
                            Leaf(
                                "차",
                                listOf(
                                    Item("제주 녹차 티백 50개입", "깔끔한 맛의 녹차 티백입니다.", 9_800, 100),
                                ),
                            ),
                        ),
                ),
            "생활" to
                listOf(
                    "주방" to
                        listOf(
                            Leaf(
                                "조리 도구",
                                listOf(
                                    Item("스테인리스 프라이팬 28cm", "인덕션에 쓸 수 있는 통삼중 프라이팬입니다.", 52_000, 15),
                                    Item("실리콘 조리 도구 5종", "뒤집개 · 국자 · 주걱 · 집게 · 거품기 묶음입니다.", 19_900, 45),
                                ),
                            ),
                            Leaf(
                                "식기",
                                listOf(
                                    Item("도자기 면기 2개입", "지름 20cm 면기입니다.", 24_000, 20),
                                ),
                            ),
                        ),
                    "욕실" to
                        listOf(
                            Leaf(
                                "수건",
                                listOf(
                                    Item("호텔 수건 10장", "40수 면 200g 수건입니다.", 39_000, 35),
                                ),
                            ),
                        ),
                ),
            "디지털" to
                listOf(
                    "컴퓨터 주변기기" to
                        listOf(
                            Leaf(
                                "키보드",
                                listOf(
                                    Item("기계식 키보드 87키", "적축 스위치를 쓴 텐키리스 키보드입니다.", 89_000, 12),
                                    Item("무선 키보드 슬림", "블루투스로 세 대까지 잇는 얇은 키보드입니다.", 45_000, 3),
                                ),
                            ),
                            Leaf(
                                "마우스",
                                listOf(
                                    Item("무선 마우스", "소리가 작은 무소음 마우스입니다.", 27_000, 50),
                                    Item("버티컬 마우스", "손목을 세워 잡는 마우스입니다. 공개 전입니다.", 38_000, 0, published = false),
                                ),
                            ),
                        ),
                    "음향" to
                        listOf(
                            Leaf(
                                "이어폰",
                                listOf(
                                    Item("무선 이어폰", "주변 소리를 줄여 주는 무선 이어폰입니다.", 129_000, 18),
                                ),
                            ),
                        ),
                ),
            "시즌 기획" to
                listOf(
                    "명절 선물" to
                        listOf(
                            Leaf(
                                "선물 세트",
                                listOf(
                                    Item("견과 선물 세트", "분류가 닫힌 뒤에도 팔리는 상품입니다.", 42_000, 8),
                                ),
                                active = false,
                            ),
                        ),
                ),
        )

    private val LATER: List<Pair<String, Item>> =
        listOf(
            "사과 · 배" to Item("홍로 사과 2kg", "새콤한 맛이 도는 햇사과입니다.", 14_900, 30),
            "감귤" to Item("천혜향 2kg", "껍질이 얇고 과즙이 많은 천혜향입니다.", 32_000, 20),
            "감귤" to Item("레드향 3kg 선물용", "알이 굵은 선물용 레드향입니다.", 54_000, 10),
            "커피" to Item("콜드브루 원액 1L", "물이나 우유에 타 마시는 원액입니다.", 13_900, 40),
            "커피" to Item("캡슐 커피 100개입", "세 가지 맛을 섞은 대용량 캡슐입니다.", 58_000, 25),
            "차" to Item("얼그레이 홍차 100g", "베르가못 향을 입힌 잎차입니다.", 12_500, 35),
            "차" to Item("보이차 357g", "오래 묵힌 병차입니다.", 65_000, 6),
            "조리 도구" to Item("무쇠 냄비 22cm", "열을 오래 머금는 법랑 무쇠 냄비입니다.", 78_000, 9),
            "식기" to Item("유리 밀폐 용기 6종", "오븐과 전자레인지에 쓸 수 있는 용기입니다. 이미지가 없는 상품입니다.", 28_900, 40, image = false),
            "식기" to Item("수저 세트 4인", "스테인리스 수저 네 벌입니다.", 17_000, 55),
            "수건" to Item("발 매트 2장", "물기를 빨리 먹는 규조토 느낌의 면 매트입니다.", 11_900, 70),
            "수건" to Item("샤워 가운", "도톰한 면 테리 가운입니다.", 59_000, 14),
            "마우스" to Item("게이밍 마우스", "버튼 여섯 개와 가벼운 몸체의 유선 마우스입니다.", 64_000, 22),
            "이어폰" to Item("유선 이어폰", "3.5mm 단자를 쓰는 기본 이어폰입니다.", 15_000, 90),
            "이어폰" to Item("무선 헤드폰", "귀를 덮는 소음 차단 헤드폰입니다.", 198_000, 7),
        )

    fun state(now: Long): DemoState {
        var state = DemoState()
        TREE.forEach { (largeName, middles) ->
            val large = state.createCategory(largeName, null, now).also { state = it.state }.value
            val middleIds =
                middles.map { (middleName, leaves) ->
                    val middle = state.createCategory(middleName, large.categoryId, now).also { state = it.state }.value
                    leaves.forEach { leaf -> state = state.seedLeaf(leaf, middle.categoryId, now) }
                    middle.categoryId
                }
            val allClosed = middles.all { (_, leaves) -> leaves.none { it.active } }
            if (allClosed) {
                middleIds.forEach { state = state.deactivateCategory(it, now).state }
                state = state.deactivateCategory(large.categoryId, now).state
            }
        }
        LATER.forEach { (leafName, item) ->
            val leaf = state.categories.first { it.name == leafName }
            state = state.seedItem(leaf.categoryId, item, now)
        }
        return state
    }

    private fun DemoState.seedLeaf(
        leaf: Leaf,
        parentId: String,
        now: Long,
    ): DemoState {
        var state = this
        val category = state.createCategory(leaf.name, parentId, now).also { state = it.state }.value
        leaf.products.forEach { item -> state = state.seedItem(category.categoryId, item, now) }
        if (!leaf.active) state = state.deactivateCategory(category.categoryId, now).state
        return state
    }

    private fun DemoState.seedItem(
        categoryId: String,
        item: Item,
        now: Long,
    ): DemoState {
        val image = IMAGE.takeIf { item.image }
        val created = createProduct(categoryId, item.name, item.description, item.price, image, now)
        if (!item.published) return created.state
        val published = created.state.publishProduct(created.value.productId, now).state
        return if (item.stock > 0) published.receiveStock(RECEIPT_KEY, created.value.productId, item.stock).state else published
    }
}
