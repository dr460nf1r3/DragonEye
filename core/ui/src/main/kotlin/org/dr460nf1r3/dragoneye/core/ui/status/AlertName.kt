package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.R

/** The [name] of an alert, or words that say that it has none. */
@Composable
@ReadOnlyComposable
public fun shownAlertName(name: String?): String = name ?: stringResource(R.string.look_unnamed_alert)
