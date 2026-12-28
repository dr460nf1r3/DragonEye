package org.dr460nf1r3.dragoneye.data.github

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.update.ReleaseSource
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object GithubModule {
    @Provides
    @Singleton
    fun releases(): ReleaseSource = GithubReleases()
}
