package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.rule.ProgressStep
import com.gijun.commerce.client.core.rule.StepState
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private val StepState.className: String
    get() =
        when (this) {
            StepState.DONE -> "is-done"
            StepState.CURRENT -> "is-current"
            StepState.TODO -> "is-todo"
            StepState.STOPPED -> "is-stopped"
        }

private val StepState.icon: String?
    get() =
        when (this) {
            StepState.DONE -> "check"
            StepState.STOPPED -> "x"
            StepState.CURRENT, StepState.TODO -> null
        }

@Composable
fun <T> Steps(
    label: String,
    steps: List<ProgressStep<T>>,
    vertical: Boolean = false,
    content: @Composable (ProgressStep<T>) -> Unit,
) {
    Ol({
        classes("steps")
        if (vertical) classes("is-vertical")
        attr("aria-label", label)
    }) {
        steps.forEachIndexed { index, step ->
            Li({
                classes("step", step.state.className)
                if (step.state == StepState.CURRENT || step.state == StepState.STOPPED) attr("aria-current", "step")
            }) {
                Span({ classes("step-mark") }) {
                    val icon = step.state.icon
                    if (icon != null) Icon(icon) else Span({ attr("aria-hidden", "true") }) { Text((index + 1).toString()) }
                }
                Div({ classes("step-body") }) {
                    content(step)
                    Span({ classes("sr-only") }) { Text(" (${OrderText.stepState(step.state)})") }
                }
            }
        }
    }
}
