package com.gijun.commerce.client.web.feature.admin.product

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ImageFileType
import com.gijun.commerce.client.core.rule.ImageFileProblem
import com.gijun.commerce.client.core.rule.ImageFileRules
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.platform.ImageFiles
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLInputElement
import org.w3c.files.get

private const val IMAGE_FILE_ID = "product-image-file"

@Composable
fun ProductImageUpload(
    uploading: Boolean,
    error: String?,
    onProgress: (uploading: Boolean, error: String?) -> Unit,
    onUploaded: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    FormField(IMAGE_FILE_ID, AdminLabelText.IMAGE_FILE_OPTIONAL, error = error, hint = AdminText.imageFileHint) { describedBy ->
        Input(InputType.File) {
            id(IMAGE_FILE_ID)
            classes("file-input")
            attr("accept", ImageFileType.ACCEPT)
            if (uploading) attr("disabled", "")
            if (error != null) attr("aria-invalid", "true")
            if (describedBy != null) attr("aria-describedby", describedBy)
            onChange { event ->
                val input = event.target.unsafeCast<HTMLInputElement>()
                val picked = input.files?.get(0) ?: return@onChange
                onProgress(true, null)
                scope.attempt(onFailure = { onProgress(false, it) }) {
                    var failure: String? = null
                    try {
                        val tooLarge = !CommerceRules.isImageFileSize(picked.size.toInt().coerceAtLeast(1))
                        val image = if (tooLarge) null else ImageFiles.read(picked)
                        val problem = if (image == null) ImageFileProblem.TOO_LARGE else ImageFileRules.problem(image.bytes)
                        if (image == null || problem != null) {
                            failure = AdminText.problem(problem ?: ImageFileProblem.TOO_LARGE)
                        } else {
                            val uploaded = Backend.api.uploadProductImage(image)
                            onUploaded(uploaded.imageUrl)
                            toast(AdminText.IMAGE_UPLOADED, Tone.Success)
                        }
                    } finally {
                        input.value = ""
                    }
                    onProgress(false, failure)
                }
            }
        }
        Span({
            classes("ds-field-hint", "upload-status")
            attr("role", "status")
        }) { Text(if (uploading) AdminText.IMAGE_UPLOADING else "") }
    }
}
