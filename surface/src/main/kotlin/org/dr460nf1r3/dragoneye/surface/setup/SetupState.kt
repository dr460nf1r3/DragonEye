package org.dr460nf1r3.dragoneye.surface.setup

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.variableview.VariableSource
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content

internal data class SetupState(
    val step: Step = Step.PROFILE,
    val content: Content = Content.Loading,
    val isBackPossible: Boolean = false,
    /** The app lock is on, so the widget that the user sets up now will hide its value. */
    val isValueHidden: Boolean = false,
    /** The panels of this widget are charts and not values. */
    val hasCharts: Boolean = false,
) {
    enum class Step { PROFILE, DASHBOARD, PANEL, VARIABLES }

    sealed interface Content {
        data object Loading : Content

        data class Failed(
            val error: StackError,
        ) : Content

        /** An empty list means that nothing fits. */
        @Immutable
        data class Choices(
            val all: List<SetupChoice>,
        ) : Content

        /** The variables of the [panel], which has its values when the user saves them. */
        data class Variables(
            val panel: String,
            val source: VariableSource,
            val isBusy: Boolean = false,
            /** The dashboard does not have the panel with these values. */
            val isPanelMissing: Boolean = false,
        ) : Content {
            val hasVariables: Boolean get() =
                source.dashboard.isNotEmpty() ||
                    source.sections.any { it.value.isNotEmpty() }
        }

        /** The widget has its choice, so the screen can close. */
        data object Done : Content
    }
}

internal fun SetupState.isChoosable(id: String): Boolean =
    content is Content.Choices && content.all.any { it.id == id && it.refusal == null }
