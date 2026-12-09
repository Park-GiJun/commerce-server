package com.gijun.commerce.client.web.feature.admin.exhibition

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.AdminExhibition
import com.gijun.commerce.client.core.model.AdminExhibitionPage
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.nav.AdminDisplayParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.rule.DisplayField
import com.gijun.commerce.client.core.rule.ExhibitionForm
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.promotion.DISPLAY_ACTION_PUBLISH
import com.gijun.commerce.client.web.feature.admin.promotion.DisplayOrderField
import com.gijun.commerce.client.web.feature.admin.promotion.DisplayTextField
import com.gijun.commerce.client.web.feature.admin.promotion.DisplayTimeField
import com.gijun.commerce.client.web.feature.admin.promotion.confirmDisplayAction
import com.gijun.commerce.client.web.feature.admin.promotion.displayPeriod
import com.gijun.commerce.client.web.feature.admin.promotion.displayStatusChips
import com.gijun.commerce.client.web.feature.admin.promotion.displayStatusColumns
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.feature.display.DisplayUnconnected
import com.gijun.commerce.client.web.platform.parseLocalInput
import com.gijun.commerce.client.web.ui.AdminLayout
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.IconButton
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PanelHint
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.dsObject
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.selected
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.TextArea

private const val ACTION_SHOW = "show"
private const val FIELD_PREFIX = "exhibition-"
private const val PICKER_ID = "exhibition-products"
private const val WIDTH_COUNT = 76
private const val WIDTH_SHOW = 76

private val DisplayField.exhibitionInputId: String get() = if (this == DisplayField.PRODUCTS) PICKER_ID else FIELD_PREFIX + name.lowercase()

@Composable
fun AdminExhibitionsSection() {
    if (!Backend.DEMO_MODE) {
        DisplayUnconnected(DisplayText.UNCONNECTED_ADMIN_BODY, toProducts = false)
        return
    }
    DemoAdminExhibitionsSection()
}

@Composable
private fun DemoAdminExhibitionsSection() {
    val params = AdminDisplayParams.parse(Router.search)
    val query = AdminDisplayQuery(params.status)
    var version by remember { mutableStateOf(0) }
    var page by remember(query) { mutableStateOf<Load<AdminExhibitionPage>>(Load.Loading) }
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var shown by remember(query) { mutableStateOf<AdminExhibition?>(null) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query, version) {
        if (products.isEmpty()) products = (Load.of { publishedProducts() } as? Load.Ready)?.value.orEmpty()
        page = Load.of { Backend.display.adminExhibitions(query) }
    }

    FilterChips("기획전 상태로 좁히기", displayStatusChips(AdminSection.EXHIBITIONS, params.status))
    LoadView(page, DisplayText.LOADING_EXHIBITIONS) { loaded ->
        val rows =
            remember(loaded) {
                loaded.items.map { row ->
                    dsObject(
                        "id" to row.exhibitionId,
                        "title" to row.title,
                        "productCount" to row.productCount,
                        "period" to displayPeriod(row.startsAtMillis, row.endsAtMillis),
                        "displayOrder" to row.displayOrder,
                        "status" to row.status.name,
                        "visible" to row.visible.toString(),
                    )
                }
            }
        val columns =
            remember {
                listOf(
                    GridColumn("title", "제목"),
                    GridColumn("productCount", "상품 수", width = WIDTH_COUNT, numeric = true),
                    GridColumn("show", "상품", width = WIDTH_SHOW, sortable = false, render = { _, row ->
                        actionButtonHtml(ACTION_SHOW, row.id.toString(), "보기")
                    }),
                ) + displayStatusColumns()
            }
        AdminLayout(
            panelTitle = "기획전 만들기",
            panel = { ExhibitionCreateForm(products) { version++ } },
        ) {
            val filter = params.status
            DsGrid(
                columns,
                rows,
                "id",
                if (filter == null) "기획전이 없습니다" else "${DisplayText.status(filter)} 상태의 기획전이 없습니다",
                label = "기획전 목록",
            ) { action, exhibitionId ->
                val row = loaded.items.firstOrNull { it.exhibitionId == exhibitionId } ?: return@DsGrid
                scope.attempt {
                    if (action == ACTION_SHOW) {
                        shown = Backend.display.adminExhibition(exhibitionId)
                        return@attempt
                    }
                    if (!confirmDisplayAction(action, row.title, row.status)) return@attempt
                    val changed =
                        if (action == DISPLAY_ACTION_PUBLISH) Backend.display.publishExhibition(exhibitionId) else Backend.display.endExhibition(exhibitionId)
                    toast(
                        if (changed.status == DisplayStatus.PUBLISHED) DisplayText.published(changed.title) else DisplayText.ended(changed.title),
                        Tone.Success,
                    )
                    if (shown?.exhibitionId == exhibitionId) shown = changed
                    version++
                }
            }
            val cursor = loaded.nextCursor
            if (cursor != null) {
                Div({ classes("more") }) {
                    Button("더 보기", ButtonVariant.Secondary, icon = "chevron-down", enabled = !loadingMore) {
                        loadingMore = true
                        scope.attempt {
                            try {
                                val next = Backend.display.adminExhibitions(query.copy(cursor = cursor))
                                page = Load.Ready(AdminExhibitionPage(loaded.items + next.items, next.nextCursor))
                            } finally {
                                loadingMore = false
                            }
                        }
                    }
                }
            }
            shown?.let { ExhibitionProducts(it) }
        }
    }
}

private suspend fun publishedProducts(): List<Product> {
    val found = mutableListOf<Product>()
    var cursor: String? = null
    do {
        val page = Backend.api.products(ProductQuery(size = CommerceRules.PAGE_SIZE_MAX, cursor = cursor))
        found += page.items
        cursor = page.nextCursor
    } while (cursor != null)
    return found.sortedBy { it.name }
}

@Composable
private fun ExhibitionProducts(exhibition: AdminExhibition) {
    Card("\"${exhibition.title}\"의 ${DisplayText.productCount(exhibition.productCount)}", "exhibition-products") {
        if (exhibition.description.isNotEmpty()) P({ classes("cart-hint") }) { Text(exhibition.description) }
        Ol({ classes("picked-list") }) {
            exhibition.products.forEachIndexed { index, product ->
                Li({ classes("picked-row") }) {
                    Span({ classes("picked-position") }) { Text((index + 1).toString()) }
                    Thumb(product.imageUrl, "picked-thumb")
                    Span({ classes("picked-name") }) { Text(product.name) }
                    Price(product.price, "rank-price")
                }
            }
        }
    }
}

@Composable
private fun ExhibitionCreateForm(
    products: List<Product>,
    onCreated: () -> Unit,
) {
    var form by remember { mutableStateOf(ExhibitionForm()) }
    var startText by remember { mutableStateOf("") }
    var endText by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val problems = form.problems
    val byId = remember(products) { products.associateBy { it.productId } }

    fun error(field: DisplayField): String? = DisplayText.problem(field).takeIf { submitted && field in problems }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            val request = form.toRequest()
            if (request == null) {
                DisplayField.entries.firstOrNull { it in problems }?.let { focusById(it.exhibitionInputId) }
                return@onSubmit
            }
            if (busy) return@onSubmit
            busy = true
            failure = null
            scope.attempt(onFailure = {
                failure = it
                busy = false
            }) {
                val created = Backend.display.createExhibition(request)
                form = ExhibitionForm()
                startText = ""
                endText = ""
                submitted = false
                busy = false
                toast(DisplayText.created(created.title), Tone.Success)
                onCreated()
            }
        }
    }) {
        DisplayTextField(DisplayField.TITLE.exhibitionInputId, "제목", form.title, error(DisplayField.TITLE), DisplayRules.TITLE_MAX_LENGTH) {
            form = form.copy(title = it)
        }
        FormField(DisplayField.DESCRIPTION.exhibitionInputId, "설명 (선택)", error = error(DisplayField.DESCRIPTION)) { describedBy ->
            TextArea(form.description) {
                id(DisplayField.DESCRIPTION.exhibitionInputId)
                classes("ds-textarea")
                attr("maxlength", DisplayRules.DESCRIPTION_MAX_LENGTH.toString())
                if (error(DisplayField.DESCRIPTION) != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                onInput { form = form.copy(description = it.value) }
            }
        }
        DisplayTimeField(DisplayField.STARTS_AT.exhibitionInputId, "시작 시각", startText, error(DisplayField.STARTS_AT)) {
            startText = it
            form = form.copy(startsAtMillis = parseLocalInput(it))
        }
        DisplayTimeField(DisplayField.ENDS_AT.exhibitionInputId, "끝 시각", endText, error(DisplayField.ENDS_AT)) {
            endText = it
            form = form.copy(endsAtMillis = parseLocalInput(it))
        }
        DisplayOrderField(DisplayField.DISPLAY_ORDER.exhibitionInputId, form.displayOrder, error(DisplayField.DISPLAY_ORDER)) {
            form = form.copy(displayOrder = it)
        }
        FormField(PICKER_ID, "상품 넣기", error = error(DisplayField.PRODUCTS), hint = DisplayText.exhibitionProductsRule) { describedBy ->
            Div({ classes("ds-select-native") }) {
                Select({
                    id(PICKER_ID)
                    if (error(DisplayField.PRODUCTS) != null) attr("aria-invalid", "true")
                    if (describedBy != null) attr("aria-describedby", describedBy)
                    onChange { event ->
                        val picked = event.value.orEmpty()
                        if (picked.isNotEmpty()) form = form.add(picked)
                        event.target.value = ""
                    }
                }) {
                    Option("", { selected() }) { Text(DisplayText.PICK_PRODUCT) }
                    products.filter { it.productId !in form.productIds }.forEach { product ->
                        Option(product.productId) { Text(product.name) }
                    }
                }
            }
        }
        if (form.productIds.isEmpty()) {
            PanelHint(DisplayText.NO_PRODUCTS_PICKED)
        } else {
            Ol({ classes("picked-list") }) {
                form.productIds.forEachIndexed { index, productId ->
                    val name = byId[productId]?.name ?: productId
                    Li({ classes("picked-row") }) {
                        Span({ classes("picked-position") }) { Text((index + 1).toString()) }
                        Span({ classes("picked-name") }) { Text(name) }
                        IconButton("arrow-up", "$name 앞으로") { form = form.move(productId, -1) }
                        IconButton("arrow-down", "$name 뒤로") { form = form.move(productId, 1) }
                        IconButton("x", "$name 빼기") { form = form.remove(productId) }
                    }
                }
            }
        }
        FormError(failure)
        Button("초안으로 만들기", ButtonVariant.Primary, icon = "plus", block = true, enabled = !busy, submit = true)
        PanelHint(DisplayText.NO_EDIT_HINT)
    }
}
