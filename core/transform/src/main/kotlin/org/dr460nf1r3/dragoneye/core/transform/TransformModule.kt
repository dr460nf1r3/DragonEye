package org.dr460nf1r3.dragoneye.core.transform

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer
import org.dr460nf1r3.dragoneye.core.transform.feature.FEATURE_STEPS
import org.dr460nf1r3.dragoneye.core.transform.standard.STANDARD_STEPS

@Module
@InstallIn(SingletonComponent::class)
internal object TransformModule {
    @Provides
    fun transformer(): PanelTransformer = panelTransformer()
}

/** With all transformations of the app. */
public fun panelTransformer(): PanelTransformer = StepPipeline(STANDARD_STEPS + FEATURE_STEPS)
