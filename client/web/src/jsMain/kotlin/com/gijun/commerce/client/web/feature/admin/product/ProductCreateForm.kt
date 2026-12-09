package com.gijun.commerce.client.web.feature.admin.product

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.rule.ProductField
import com.gijun.commerce.client.core.rule.ProductForm
import com.gijun.commerce.client.core.rule.ProductRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.feature.admin.PanelHint
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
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
import org.jetbrains.compose.web.dom.TextArea
import org.w3c.files.get

private const val FIELD_PREFIX = "product-"
private const val DESCRIPTION_ID = "product-description"
private const val PRICE_DIGITS = 12

private val ProductField.inputId: String
    get() =
        FIELD_PREFIX +
            when (this) {
                ProductField.CATEGORY -> "category"
                ProductField.NAME -> "name"
                ProductField.DESCRIPTION -> DESCRIPTION_ID
                ProductField.PRICE -> "price"
                ProductField.IMAGE_URL -> "image"
            }

@Composable
fun ProductCreateForm(
    tree: List<Category>,
    onCreated: (Product) -> Unit,
) {
    var form by remember { mutableStateOf(ProductForm()) }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    var uploading by remember { mutableStateOf(false) }
    var fileError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val leaves = CategoryTree.activeLeaves(tree)
    val problems = ProductRules.problems(form)

    fun error(field: ProductField): String? = AdminText.problem(field).takeIf { submitted && field in problems }

    if (leaves.isEmpty()) {
        PanelHint(AdminText.NO_LEAF)
        return
    }
    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            val firstWrong = ProductField.entries.firstOrNull { it in problems }
            val price = form.priceValue
            if (firstWrong != null || price == null) {
                focusById((firstWrong ?: ProductField.PRICE).inputId)
                return@onSubmit
            }
            if (busy || uploading) return@onSubmit
            busy = true
            failure = null
            scope.attempt(onFailure = {
                failure = it
                busy = false
            }) {
                val created = Backend.api.createProduct(form.categoryId, form.name, form.description, price, form.imageUrlValue)
                form = ProductForm(categoryId = form.categoryId)
                fileError = null
                submitted = false
                busy = false
                toast(AdminText.registered(created.name), Tone.Success)
                onCreated(created)
            }
        }
    }) {
        FormField(ProductField.CATEGORY.inputId, "소분류", error = error(ProductField.CATEGORY)) { describedBy ->
            Div({ classes("ds-select-native") }) {
                Select({
                    id(ProductField.CATEGORY.inputId)
                    attr("aria-required", "true")
                    if (error(ProductField.CATEGORY) != null) attr("aria-invalid", "true")
                    if (describedBy != null) attr("aria-describedby", describedBy)
                    onChange { form = form.copy(categoryId = it.value.orEmpty()) }
                }) {
                    Option("", { if (form.categoryId.isEmpty()) selected() }) { Text("소분류를 골라 주세요") }
                    leaves.forEach { leaf ->
                        Option(leaf.categoryId, { if (leaf.categoryId == form.categoryId) selected() }) {
                            Text(CategoryTree.pathName(tree, leaf.categoryId))
                        }
                    }
                }
            }
        }
        FormField(ProductField.NAME.inputId, "상품 이름", error = error(ProductField.NAME)) { describedBy ->
            Input(InputType.Text) {
                id(ProductField.NAME.inputId)
                classes("ds-input")
                attr("maxlength", CommerceRules.PRODUCT_NAME_MAX_LENGTH.toString())
                attr("autocomplete", "off")
                attr("aria-required", "true")
                if (error(ProductField.NAME) != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                value(form.name)
                onInput { form = form.copy(name = it.value) }
            }
        }
        FormField(DESCRIPTION_ID, "설명", error = error(ProductField.DESCRIPTION)) { describedBy ->
            TextArea(form.description) {
                id(DESCRIPTION_ID)
                classes("ds-textarea")
                attr("maxlength", CommerceRules.PRODUCT_DESCRIPTION_MAX_LENGTH.toString())
                if (error(ProductField.DESCRIPTION) != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                onInput { form = form.copy(description = it.value) }
            }
        }
        FormField(ProductField.PRICE.inputId, "가격(원)", error = error(ProductField.PRICE)) { describedBy ->
            Input(InputType.Text) {
                id(ProductField.PRICE.inputId)
                classes("ds-input")
                attr("inputmode", "numeric")
                attr("autocomplete", "off")
                attr("aria-required", "true")
                if (error(ProductField.PRICE) != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                value(form.price)
                onInput { event -> form = form.copy(price = event.value.filter { it in '0'..'9' }.take(PRICE_DIGITS)) }
            }
        }
        ProductImageUpload(
            uploading = uploading,
            error = fileError,
            onProgress = { running, problem ->
                uploading = running
                fileError = problem
            },
        ) { form = form.copy(imageUrl = it) }
        val previewUrl = form.imageUrlValue?.takeIf { ProductField.IMAGE_URL !in problems }
        if (uploading) PanelHint(AdminText.IMAGE_UPLOADING)
        if (previewUrl != null) {
            Div({ classes("image-preview") }) {
                Thumb(previewUrl, "image-preview-thumb")
                Button("그림 빼기", small = true, icon = "x") {
                    form = form.copy(imageUrl = "")
                    fileError = null
                }
            }
        }
        FormField(
            ProductField.IMAGE_URL.inputId,
            "대표 이미지 주소 (선택)",
            error = error(ProductField.IMAGE_URL),
            hint = "파일을 올리면 채워집니다. 밖의 주소를 직접 넣어도 되고, 비워 두면 자리 그림이 나옵니다.",
        ) { describedBy ->
            Input(InputType.Text) {
                id(ProductField.IMAGE_URL.inputId)
                classes("ds-input")
                attr("inputmode", "url")
                attr("autocomplete", "off")
                attr("placeholder", "https://… 또는 /images/…")
                if (error(ProductField.IMAGE_URL) != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                value(form.imageUrl)
                onInput { form = form.copy(imageUrl = it.value) }
            }
        }
        FormError(failure)
        Button("공개 전 상태로 등록", ButtonVariant.Primary, icon = "plus", block = true, enabled = !busy && !uploading, submit = true)
        PanelHint("등록한 상품은 표에서 \"공개\"를 눌러야 구매자에게 보입니다.")
    }
}
