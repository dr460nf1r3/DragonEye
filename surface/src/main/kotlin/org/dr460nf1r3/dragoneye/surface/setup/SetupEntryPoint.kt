package org.dr460nf1r3.dragoneye.surface.setup

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** The activity has no Hilt annotation, because the tests of this module have no Hilt application. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface SetupEntryPoint {
    fun viewModel(): WidgetSetupViewModel

    fun gate(): SetupGate
}

internal val Context.setup: SetupEntryPoint
    get() = EntryPointAccessors.fromApplication<SetupEntryPoint>(this)
