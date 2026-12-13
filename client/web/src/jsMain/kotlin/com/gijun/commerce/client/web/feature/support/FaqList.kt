package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Faq
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

private const val QUESTION_PREFIX = "faq-question-"
private const val ANSWER_PREFIX = "faq-answer-"

@Composable
fun FaqList(
    faqs: List<Faq>,
    nested: Boolean = false,
    showCategory: Boolean = true,
) {
    var open by remember(faqs.map { it.faqId }) { mutableStateOf(emptySet<String>()) }
    Ul({ classes("faq-list") }) {
        faqs.forEach { faq ->
            val expanded = faq.faqId in open
            Li({ classes("faq-item") }) {
                FaqHeading(nested) {
                    HtmlButton({
                        classes("faq-question")
                        type(ButtonType.Button)
                        id(QUESTION_PREFIX + faq.faqId)
                        attr("aria-expanded", expanded.toString())
                        attr("aria-controls", ANSWER_PREFIX + faq.faqId)
                        onClick { open = if (expanded) open - faq.faqId else open + faq.faqId }
                    }) {
                        Span({
                            classes("faq-mark")
                            attr("aria-hidden", "true")
                        }) { Text("Q") }
                        Span({ classes("faq-question-text") }) {
                            if (showCategory) Span({ classes("faq-category") }) { Text(SupportText.faqCategory(faq.category)) }
                            Span { Text(faq.question) }
                        }
                        Icon("chevron-down", "faq-chevron")
                    }
                }
                Div({
                    classes("faq-answer")
                    id(ANSWER_PREFIX + faq.faqId)
                    attr("role", "region")
                    attr("aria-labelledby", QUESTION_PREFIX + faq.faqId)
                    if (!expanded) attr("hidden", "")
                }) {
                    Span({
                        classes("faq-mark", "is-answer")
                        attr("aria-hidden", "true")
                    }) { Text("A") }
                    Div({ classes("faq-answer-text") }) {
                        faq.paragraphs.forEach { paragraph -> P { Text(paragraph) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun FaqHeading(
    nested: Boolean,
    content: @Composable () -> Unit,
) {
    if (nested) {
        H3({ classes("faq-heading") }) { content() }
    } else {
        H2({ classes("faq-heading") }) { content() }
    }
}
