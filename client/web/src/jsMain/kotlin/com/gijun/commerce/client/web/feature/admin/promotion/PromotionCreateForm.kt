package com.gijun.commerce.client.web.feature.admin.promotion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.core.rule.DisplayField
import com.gijun.commerce.client.core.rule.PromotionForm
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.feature.admin.PanelHint
import com.gijun.commerce.client.web.feature.admin.display.DisplayOrderField
import com.gijun.commerce.client.web.feature.admin.display.DisplayTextField
import com.gijun.commerce.client.web.feature.admin.display.DisplayTimeField
import com.gijun.commerce.client.web.platform.parseLocalInput
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.selected
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.Text

private const val FIELD_PREFIX = "promotion-"
private const val PLACEMENT_ID = "promotion-placement"

private val DisplayField.promotionInputId: String get() = FIELD_PREFIX + name.lowercase()

@Composable
fun PromotionCreateForm(onCreated: () -> Unit) {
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
