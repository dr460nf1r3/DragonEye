package org.dr460nf1r3.dragoneye.core.device

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import org.dr460nf1r3.dragoneye.core.model.KeptContent

@Module
@InstallIn(SingletonComponent::class)
internal interface KeptContentModule {
    /** The flavor `foss` has none. */
    @Multibinds
    fun contents(): Set<KeptContent>
}
