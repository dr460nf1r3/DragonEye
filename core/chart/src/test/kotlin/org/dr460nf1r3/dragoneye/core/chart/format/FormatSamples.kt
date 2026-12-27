package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import java.time.ZoneOffset
import java.util.Locale

internal val ENGLISH_UTC = Region(Locale.ENGLISH, ZoneOffset.UTC)

internal fun numberField(
    name: String = "Value",
    labels: Map<String, String> = emptyMap(),
    displayName: String? = null,
) = Field(name = name, labels = labels, displayName = displayName, column = Column.Numbers(listOf(1.0)))

internal fun frameOf(
    vararg fields: Field,
    refId: String = "A",
    name: String? = null,
) = Frame(refId = refId, name = name, fields = fields.toList())
