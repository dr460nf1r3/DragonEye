package org.dr460nf1r3.dragoneye.link

import androidx.compose.runtime.getValue
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.surface.setup.SetupGate

@Module
@InstallIn(SingletonComponent::class)
internal interface LinkModule {
    @Binds
    fun setupGate(gate: AppSetupGate): SetupGate
}
