package com.gijun.commerce.client.web.feature.admin.promotion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.AdminPromotion
import com.gijun.commerce.client.core.model.AdminPromotionPage
import com.gijun.commerce.client.core.nav.AdminDisplayParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.rule.DisplayField
import com.gijun.commerce.client.core.rule.DisplayVisibility
import com.gijun.commerce.client.core.rule.PromotionForm
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.display.DisplayUnconnected
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.platform.parseLocalInput
import com.gijun.commerce.client.web.ui.AdminLayout
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PINNED_RIGHT
import com.gijun.commerce.client.web.ui.PanelHint
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.badgeHtml
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.dsObject
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.selected
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.Text

internal const val DISPLAY_ACTION_PUBLISH = "publish"
internal const val DISPLAY_ACTION_END = "end"
internal const val DISPLAY_WIDTH_PERIOD = 250
internal const val DISPLAY_WIDTH_ORDER = 64
internal const val DISPLAY_WIDTH_STATUS = 72
internal const val DISPLAY_WIDTH_VISIBLE = 84
internal const val DISPLAY_WIDTH_ACTION = 140
internal const val DISPLAY_ORDER_DIGITS = 3
private const val FIELD_PREFIX = "promotion-"
private const val PLACEMENT_ID = "promotion-placement"
private const val WIDTH_PLACEMENT = 84

internal val DisplayStatus.badge: String
    get() =
        when (this) {
            DisplayStatus.DRAFT -> "ds-badge-warning"
            DisplayStatus.PUBLISHED -> "ds-badge-success"
            DisplayStatus.ENDED -> "ds-badge-info"
        }

internal fun displayPeriod(
    startsAtMillis: Long,
    endsAtMillis: Long,
): String = formatDateTime(startsAtMillis) + " ~ " + formatDateTime(endsAtMillis)

internal fun displayActionsHtml(
    id: String,
    status: DisplayStatus,
): String =
    listOfNotNull(
        actionButtonHtml(DISPLAY_ACTION_PUBLISH, id, "공개").takeIf { DisplayVisibility.canPublish(status) },
        actionButtonHtml(DISPLAY_ACTION_END, id, DisplayText.endAction(status), danger = true).takeIf { DisplayVisibility.canEnd(status) },
    ).joinToString("")

internal fun displayStatusChips(
    section: AdminSection,
    current: DisplayStatus?,
): List<ChipLink> =
    listOf(ChipLink(AdminText.ALL, AdminDisplayParams().toUrl(section), current == null)) +
        DisplayStatus.entries.map { ChipLink(DisplayText.status(it), AdminDisplayParams(it).toUrl(section), current == it) }

internal fun displayStatusColumns(): List<GridColumn> =
    listOf(
        GridColumn("period", "기간", width = DISPLAY_WIDTH_PERIOD, sortable = false),
        GridColumn("displayOrder", "순서", width = DISPLAY_WIDTH_ORDER, numeric = true),
        GridColumn("status", "상태", width = DISPLAY_WIDTH_STATUS, render = { value, _ ->
            val status = DisplayStatus.of(value.toString()) ?: DisplayStatus.DRAFT
            badgeHtml(DisplayText.status(status), status.badge)
        }),
        GridColumn("visible", "메인 노출", width = DISPLAY_WIDTH_VISIBLE, sortable = false, render = { value, _ ->
            if (value.toString() == true.toString()) badgeHtml(DisplayText.VISIBLE, "ds-badge-brand") else DisplayText.HIDDEN
        }),
        GridColumn("action", "할 일", width = DISPLAY_WIDTH_ACTION, sortable = false, pinned = PINNED_RIGHT, render = { _, row ->
            displayActionsHtml(row.id.toString(), DisplayStatus.of(row.status.toString()) ?: DisplayStatus.ENDED)
        }),
    )

internal suspend fun confirmDisplayAction(
    action: String,
    title: String,
    status: DisplayStatus,
): Boolean =
    if (action == DISPLAY_ACTION_PUBLISH) {
        confirm("공개", "\"$title\"을(를) 공개할까요? ${DisplayText.PUBLISH_WARNING}", "공개", "돌아가기")
    } else {
        val label = DisplayText.endAction(status)
        val warning = if (status == DisplayStatus.DRAFT) DisplayText.DISCARD_WARNING else DisplayText.END_WARNING
        confirm(label, "\"$title\"을(를) ${label}할까요? $warning", label, "돌아가기", Tone.Danger)
    }

private val DisplayField.promotionInputId: String get() = FIELD_PREFIX + name.lowercase()

@Composable
fun AdminPromotionsSection() {
    if (!Backend.DEMO_MODE) {
        DisplayUnconnected(DisplayText.UNCONNECTED_ADMIN_BODY, toProducts = false)
        return
    }
    DemoAdminPromotionsSection()
}

@Composable
private fun DemoAdminPromotionsSection() {
    val params = AdminDisplayParams.parse(Router.search)
    val query = AdminDisplayQuery(params.status)
    var version by remember { mutableStateOf(0) }
    var page by remember(query) { mutableStateOf<Load<AdminPromotionPage>>(Load.Loading) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query, version) { page = Load.of { Backend.display.adminPromotions(query) } }

    FilterChips("이벤트 상태로 좁히기", displayStatusChips(AdminSection.PROMOTIONS, params.status))
    LoadView(page, DisplayText.LOADING_PROMOTIONS) { loaded ->
        val rows =
            remember(loaded) {
                loaded.items.map { row ->
                    dsObject(
                        "id" to row.promotionId,
                        "placement" to DisplayText.placement(row.placement),
                        "title" to row.title,
                        "linkUrl" to (row.linkUrl ?: AdminText.NO_VALUE),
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
                    GridColumn("placement", "자리", width = WIDTH_PLACEMENT),
                    GridColumn("title", "제목"),
                    GridColumn("linkUrl", "연결 주소", sortable = false),
                ) + displayStatusColumns()
            }
        AdminLayout(
            panelTitle = "이벤트 만들기",
            panel = { PromotionCreateForm { version++ } },
        ) {
            val filter = params.status
            DsGrid(
                columns,
                rows,
                "id",
                if (filter == null) "이벤트가 없습니다" else "${DisplayText.status(filter)} 상태의 이벤트가 없습니다",
                label = "이벤트 목록",
            ) { action, promotionId ->
                val row = loaded.items.firstOrNull { it.promotionId == promotionId } ?: return@DsGrid
                scope.attempt {
                    if (!confirmDisplayAction(action, row.title, row.status)) return@attempt
                    val changed: AdminPromotion =
                        if (action == DISPLAY_ACTION_PUBLISH) Backend.display.publishPromotion(promotionId) else Backend.display.endPromotion(promotionId)
                    toast(
                        if (changed.status == DisplayStatus.PUBLISHED) DisplayText.published(changed.title) else DisplayText.ended(changed.title),
                        Tone.Success,
                    )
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
                                val next = Backend.display.adminPromotions(query.copy(cursor = cursor))
                                page = Load.Ready(AdminPromotionPage(loaded.items + next.items, next.nextCursor))
                            } finally {
                                loadingMore = false
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromotionCreateForm(onCreated: () -> Unit) {
    var form by remember { mutableStateOf(PromotionForm()) }
    var startText by remember { mutableStateOf("") }
    var endText by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val problems = form.problems

    fun error(field: DisplayField): String? = DisplayText.problem(field).takeIf { submitted && field in problems }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            val request = form.toRequest()
            if (request == null) {
                DisplayField.entries.firstOrNull { it in problems }?.let { focusById(it.promotionInputId) }
                return@onSubmit
            }
            if (busy) return@onSubmit
            busy = true
            failure = null
            scope.attempt(onFailure = {
                failure = it
                busy = false
            }) {
                val created = Backend.display.createPromotion(request)
                form = PromotionForm(placement = form.placement)
                startText = ""
                endText = ""
                submitted = false
                busy = false
                toast(DisplayText.created(created.title), Tone.Success)
                onCreated()
            }
        }
    }) {
        FormField(PLACEMENT_ID, "자리") { _ ->
            Div({ classes("ds-select-native") }) {
                Select({
                    id(PLACEMENT_ID)
                    onChange { event -> PromotionPlacement.of(event.value)?.let { form = form.copy(placement = it) } }
                }) {
                    PromotionPlacement.entries.forEach { placement ->
                        Option(placement.name, { if (placement == form.placement) selected() }) { Text(DisplayText.placement(placement)) }
                    }
                }
            }
        }
        DisplayTextField(DisplayField.TITLE.promotionInputId, "제목", form.title, error(DisplayField.TITLE), DisplayRules.TITLE_MAX_LENGTH) {
            form = form.copy(title = it)
        }
        DisplayTextField(
            DisplayField.IMAGE_URL.promotionInputId,
            if (form.placement == PromotionPlacement.BANNER) "이미지 주소" else "이미지 주소 (선택)",
            form.imageUrl,
            error(DisplayField.IMAGE_URL),
            DisplayRules.LINK_URL_MAX_LENGTH,
            hint = if (form.placement == PromotionPlacement.BANNER) DisplayText.IMAGE_HINT_BANNER else DisplayText.IMAGE_HINT_STRIP,
            url = true,
        ) { form = form.copy(imageUrl = it) }
        DisplayTextField(
            DisplayField.LINK_URL.promotionInputId,
            "연결 주소 (선택)",
            form.linkUrl,
            error(DisplayField.LINK_URL),
            DisplayRules.LINK_URL_MAX_LENGTH,
            hint = DisplayText.LINK_HINT,
            url = true,
        ) { form = form.copy(linkUrl = it) }
        DisplayTimeField(DisplayField.STARTS_AT.promotionInputId, "시작 시각", startText, error(DisplayField.STARTS_AT)) {
            startText = it
            form = form.copy(startsAtMillis = parseLocalInput(it))
        }
        DisplayTimeField(DisplayField.ENDS_AT.promotionInputId, "끝 시각", endText, error(DisplayField.ENDS_AT)) {
            endText = it
            form = form.copy(endsAtMillis = parseLocalInput(it))
        }
        DisplayOrderField(DisplayField.DISPLAY_ORDER.promotionInputId, form.displayOrder, error(DisplayField.DISPLAY_ORDER)) {
            form = form.copy(displayOrder = it)
        }
        FormError(failure)
        Button("초안으로 만들기", ButtonVariant.Primary, icon = "plus", block = true, enabled = !busy, submit = true)
        PanelHint(DisplayText.NO_EDIT_HINT)
    }
}

@Composable
internal fun DisplayTextField(
    inputId: String,
    label: String,
    value: String,
    error: String?,
    maxLength: Int,
    hint: String? = null,
    url: Boolean = false,
    onInput: (String) -> Unit,
) {
    FormField(inputId, label, error = error, hint = hint) { describedBy ->
        Input(InputType.Text) {
            id(inputId)
            classes("ds-input")
            attr("maxlength", maxLength.toString())
            attr("autocomplete", "off")
            if (url) attr("inputmode", "url")
            if (error != null) attr("aria-invalid", "true")
            if (describedBy != null) attr("aria-describedby", describedBy)
            value(value)
            onInput { onInput(it.value) }
        }
    }
}

@Composable
internal fun DisplayTimeField(
    inputId: String,
    label: String,
    value: String,
    error: String?,
    onInput: (String) -> Unit,
) {
    FormField(inputId, label, error = error) { describedBy ->
        Input(InputType.DateTimeLocal) {
            id(inputId)
            classes("ds-input")
            attr("aria-required", "true")
            if (error != null) attr("aria-invalid", "true")
            if (describedBy != null) attr("aria-describedby", describedBy)
            value(value)
            onInput { onInput(it.value) }
        }
    }
}

@Composable
internal fun DisplayOrderField(
    inputId: String,
    value: String,
    error: String?,
    onInput: (String) -> Unit,
) {
    FormField(inputId, "노출 순서 (선택)", error = error, hint = DisplayText.ORDER_HINT) { describedBy ->
        Input(InputType.Text) {
            id(inputId)
            classes("ds-input")
            attr("inputmode", "numeric")
            attr("autocomplete", "off")
            if (error != null) attr("aria-invalid", "true")
            if (describedBy != null) attr("aria-describedby", describedBy)
            value(value)
            onInput { event -> onInput(event.value.filter { it in '0'..'9' }.take(DISPLAY_ORDER_DIGITS + 1)) }
        }
    }
}
