package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.annotation.StringRes
import java.time.Instant
import java.time.ZoneId

/** What the picker shows first, in the [zone] of the phone. */
internal data class PickerContent(
    @StringRes val title: Int,
    val moment: Instant,
    val zone: ZoneId,
)
