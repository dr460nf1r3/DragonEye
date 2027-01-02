package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget

/**
 * A kept chat has the target as single fields. The first version only had annotations of a panel, in the same fields.
 */
internal object CreateAnnotationSerializer : KSerializer<SuggestedAction.CreateAnnotation> {
    override val descriptor: SerialDescriptor = Kept.serializer().descriptor

    override fun serialize(
        encoder: Encoder,
        value: SuggestedAction.CreateAnnotation,
    ) = encoder.encodeSerializableValue(Kept.serializer(), value.toKept())

    override fun deserialize(decoder: Decoder): SuggestedAction.CreateAnnotation {
        val kept = decoder.decodeSerializableValue(Kept.serializer())
        return SuggestedAction.CreateAnnotation(kept.toTarget(), kept.values)
    }

    private fun SuggestedAction.CreateAnnotation.toKept(): Kept =
        when (target) {
            is NamedTarget.Panel -> {
                Kept(
                    dashboardUid = target.target.dashboardUid,
                    dashboard = target.dashboard,
                    panelId = target.target.panelId,
                    panel = target.panel,
                    values = values,
                    place = target.place,
                )
            }

            is NamedTarget.Dashboard -> {
                Kept(dashboardUid = target.target.dashboardUid, dashboard = target.dashboard, values = values)
            }

            NamedTarget.Organisation -> {
                Kept(values = values)
            }
        }

    private fun Kept.toTarget(): NamedTarget =
        when {
            dashboardUid != null && dashboard != null && panelId != null && panel != null -> {
                NamedTarget.Panel(
                    target = AnnotationTarget.OfPanel(dashboardUid, panelId),
                    dashboard = dashboard,
                    panel = panel,
                    place = place,
                )
            }

            dashboardUid != null && dashboard != null && panelId == null && panel == null -> {
                NamedTarget.Dashboard(AnnotationTarget.OfDashboard(dashboardUid), dashboard)
            }

            listOfNotNull(dashboardUid, dashboard, panelId, panel).isEmpty() -> {
                NamedTarget.Organisation
            }

            else -> {
                throw SerializationException("The annotation has only a part of its target")
            }
        }

    @Serializable
    @SerialName("org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction.CreateAnnotation")
    private data class Kept(
        val dashboardUid: String? = null,
        val dashboard: String? = null,
        val panelId: Long? = null,
        val panel: String? = null,
        val values: AnnotationDraft,
        val place: PanelPlace? = null,
    )
}
