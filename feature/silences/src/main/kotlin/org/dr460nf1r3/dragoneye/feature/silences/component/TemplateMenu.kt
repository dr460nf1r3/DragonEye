package org.dr460nf1r3.dragoneye.feature.silences.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.feature.silences.R

/** The menu of a silence, on its card and in its form. */
@Composable
@ReadOnlyComposable
internal fun templateMenu(onSave: () -> Unit): Menu =
    Menu(listOf(Menu.Entry(stringResource(R.string.silences_save_template), onSave)))
