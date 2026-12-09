package com.gijun.commerce.client.web.feature.admin.product

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ImageFileType
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.nav.AdminProductParams
import com.gijun.commerce.client.core.rule.ImageFileProblem
import com.gijun.commerce.client.core.rule.ImageFileRules
import com.gijun.commerce.client.core.rule.ProductField
import com.gijun.commerce.client.core.rule.ProductForm
import com.gijun.commerce.client.core.rule.ProductRules
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.catalog.ProductPage
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.platform.ImageFiles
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
import com.gijun.commerce.client.web.ui.escapeHtml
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
import org.w3c.dom.HTMLInputElement
import org.w3c.files.get

private const val ACTION_PUBLISH = "publish"
private const val FIELD_PREFIX = "product-"
private const val DESCRIPTION_ID = "product-description"
private const val IMAGE_FILE_ID = "product-image-file"
private const val WIDTH_ID = 84
private const val WIDTH_IMAGE = 56
private const val WIDTH_PRICE = 110
private const val WIDTH_STATUS = 84
private const val WIDTH_ACTION = 84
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

private val ProductStatus.badge: String
    get() =
        when (this) {
            ProductStatus.DRAFT -> "ds-badge-warning"
            ProductStatus.PUBLISHED -> "ds-badge-success"
        }

@Composable
fun AdminProductsSection() {
    val params = AdminProductParams.parse(Router.search)
    val query = AdminProductQuery(params.status)
    var page by remember(query) { mutableStateOf<Load<ProductPage>>(Load.Loading) }
    var tree by remember { mutableStateOf<List<Category>>(emptyList()) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query) {
        if (tree.isEmpty()) tree = (Load.of { Backend.api.adminCategories() } as? Load.Ready)?.value.orEmpty()
        page = Load.of { Backend.api.adminProducts(query) }
    }

    fun shows(product: Product): Boolean = params.status == null || params.status == product.status

    fun merge(changed: Product) {
        val shown = (page as? Load.Ready)?.value ?: return
        val known = shown.items.any { it.productId == changed.productId }
        val items =
            when {
                known -> shown.items.mapNotNull { if (it.productId != changed.productId) it else changed.takeIf(::shows) }
                shows(changed) -> listOf(changed) + shown.items
                else -> shown.items
            }
        page = Load.Ready(shown.copy(items = items))
    }

    FilterChips(
        "상품 상태로 좁히기",
        listOf(ChipLink(AdminText.ALL, AdminProductParams().toUrl(), params.status == null)) +
            ProductStatus.entries.map { ChipLink(AdminText.status(it), AdminProductParams(it).toUrl(), params.status == it) },
    )
    LoadView(page, "상품을 불러오는 중") { loaded ->
        val rows =
            remember(loaded, tree) {
                loaded.items.map { product ->
                    dsObject(
                        "productId" to product.productId,
                        "imageUrl" to product.imageUrl.orEmpty(),
                        "name" to product.name,
                        "category" to CategoryTree.pathName(tree, product.categoryId).ifEmpty { product.categoryId },
                        "price" to product.price.toDouble(),
                        "status" to product.status.name,
                    )
                }
            }
        val columns =
            remember {
                listOf(
                    GridColumn("productId", "상품 ID", width = WIDTH_ID),
                    GridColumn("imageUrl", "그림", width = WIDTH_IMAGE, sortable = false, render = { value, _ ->
                        val url = value.toString()
                        if (url.isEmpty()) "" else "<img class=\"grid-thumb\" src=\"${escapeHtml(Backend.imageSrc(url))}\" alt=\"\" loading=\"lazy\" />"
                    }),
                    GridColumn("name", "이름"),
                    GridColumn("category", "분류"),
                    GridColumn("price", "가격(원)", width = WIDTH_PRICE, numeric = true),
                    GridColumn("status", "상태", width = WIDTH_STATUS, render = { value, _ ->
                        val status = ProductStatus.of(value.toString()) ?: ProductStatus.DRAFT
                        badgeHtml(AdminText.status(status), status.badge)
                    }),
                    GridColumn("action", "할 일", width = WIDTH_ACTION, sortable = false, pinned = PINNED_RIGHT, render = { _, row ->
                        val status = ProductStatus.of(row.status.toString()) ?: ProductStatus.PUBLISHED
                        if (ProductRules.canPublish(status)) actionButtonHtml(ACTION_PUBLISH, row.productId.toString(), "공개") else ""
                    }),
                )
            }
        AdminLayout(
            panelTitle = "상품 등록",
            panel = { ProductCreateForm(tree) { merge(it) } },
        ) {
            val filter = params.status
            DsGrid(
                columns,
                rows,
                "productId",
                if (filter == null) "상품이 없습니다" else "${AdminText.status(filter)} 상태의 상품이 없습니다",
                label = "상품 목록",
            ) { action, productId ->
                val product = loaded.items.firstOrNull { it.productId == productId } ?: return@DsGrid
                if (action != ACTION_PUBLISH) return@DsGrid
                scope.attempt {
                    val agreed =
                        confirm(
                            title = "상품 공개",
                            message = "\"${product.name}\"을(를) 공개할까요? ${AdminText.PRODUCT_PUBLISH_WARNING}",
                            confirmText = "공개",
                            cancelText = "돌아가기",
                        )
                    if (agreed) {
                        val published = Backend.api.publishProduct(productId)
                        merge(published)
                        toast(AdminText.published(published.name), Tone.Success)
                    }
                }
            }
            val cursor = loaded.nextCursor
            if (cursor != null) {
                Div({ classes("more") }) {
                    Button("더 보기", ButtonVariant.Secondary, icon = "chevron-down", enabled = !loadingMore) {
                        loadingMore = true
                        scope.attempt {
                            try {
                                val next = Backend.api.adminProducts(query.copy(cursor = cursor))
                                val shown = (page as? Load.Ready)?.value ?: loaded
                                val known = shown.items.map { it.productId }.toSet()
                                page = Load.Ready(ProductPage(shown.items + next.items.filter { it.productId !in known }, next.nextCursor))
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
private fun ProductCreateForm(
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
        FormField(IMAGE_FILE_ID, "대표 이미지 올리기 (선택)", error = fileError, hint = AdminText.IMAGE_FILE_HINT) { describedBy ->
            Input(InputType.File) {
                id(IMAGE_FILE_ID)
                classes("file-input")
                attr("accept", ImageFileType.ACCEPT)
                if (uploading) attr("disabled", "")
                if (fileError != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                onChange { event ->
                    val input = event.target.unsafeCast<HTMLInputElement>()
                    val picked = input.files?.get(0) ?: return@onChange
                    uploading = true
                    fileError = null
                    scope.attempt(onFailure = {
                        fileError = it
                        uploading = false
                    }) {
                        val tooLarge = !CommerceRules.isImageFileSize(picked.size.toInt().coerceAtLeast(1))
                        val image = if (tooLarge) null else ImageFiles.read(picked)
                        val problem = if (image == null) ImageFileProblem.TOO_LARGE else ImageFileRules.problem(image.bytes)
                        if (image == null || problem != null) {
                            fileError = AdminText.problem(problem ?: ImageFileProblem.TOO_LARGE)
                        } else {
                            val uploaded = Backend.api.uploadProductImage(image)
                            form = form.copy(imageUrl = uploaded.imageUrl)
                            toast(AdminText.IMAGE_UPLOADED, Tone.Success)
                        }
                        input.value = ""
                        uploading = false
                    }
                }
            }
        }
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
