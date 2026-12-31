package org.dr460nf1r3.dragoneye.core.ui.time

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R
import java.time.Instant
import java.time.ZoneId

/** Says that all times around it are in this zone. */
@Composable
@ReadOnlyComposable
public fun ZoneId.text(): String = stringResource(R.string.ui_zone, id)

/** When the server gave the data. It has no age, because a reader sees it at any time later. */
@Composable
@ReadOnlyComposable
public fun dataFrom(
    readAt: Instant,
    zone: ZoneId,
): String = stringResource(R.string.ui_data_from, timeText(zone).moment(readAt))
