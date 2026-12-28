package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.dashboard.GrafanaFiles
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoFiles
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.plain
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.withTexts
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import javax.inject.Inject

private const val FIELD_LOOKUP = "fieldLookup"

/** The transformations of a panel, with the zones and the files that they need. */
internal class PanelSteps
    @Inject
    constructor(
        private val transformer: PanelTransformer,
        private val files: GrafanaFiles,
        private val device: DeviceZone,
        private val work: PanelWork,
    ) {
        /** The transformations that the app does not have. */
        fun missingIn(transformations: List<Transformation>) = transformer.missingIn(transformations)

        /**
         * The [data] of a source with an unknown transformation stays as it is, because it is not what the other
         * transformations expect. The [values] are null if the period of the panel is not valid.
         */
        suspend fun transformed(
            panel: Panel,
            data: PanelData,
            values: Interpolation?,
            view: DashboardView,
        ): Outcome<PanelData> =
            if (values == null || panel.transformations.isEmpty() || data.unsupportedTransformations.isNotEmpty()) {
                Outcome.Success(data)
            } else {
                val transformations = panel.transformations.map { it.with(values) }
                val zones = view.zonesOf(panel).copy(tables = tablesFor(transformations, view.profile))
                work.stoppable { transformer.transform(data, transformations, zones) }
            }

        private suspend fun tablesFor(
            transformations: List<Transformation>,
            profile: Profile,
        ): Map<String, String> {
            val lookups = transformations.filter { it.id == FIELD_LOOKUP }
            val paths =
                lookups.mapTo(linkedSetOf()) { lookup ->
                    GeoFiles.gazetteerPath((lookup.options["gazetteer"] as? JsonPrimitive)?.contentOrNull)
                }
            return paths
                .mapNotNull { path -> (files.text(profile, path) as? Outcome.Success)?.run { path to value } }
                .toMap()
        }

        private fun DashboardView.zonesOf(panel: Panel): PanelTransformer.Zones {
            val own = device.current()
            return PanelTransformer.Zones(panel = resolved.dashboard.zoneOf(panel).toZoneId(own), device = own)
        }
    }

private fun Transformation.with(values: Interpolation): Transformation =
    copy(options = options.withTexts(values::plain), filter = filter?.withTexts(values::plain))
