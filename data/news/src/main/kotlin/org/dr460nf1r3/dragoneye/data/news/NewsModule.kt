package org.dr460nf1r3.dragoneye.data.news

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import org.dr460nf1r3.dragoneye.core.dashboard.FeedReader
import java.time.Clock
import javax.inject.Singleton

/** The client is new, so nothing that belongs to a profile can be in it. */
@Module
@InstallIn(SingletonComponent::class)
internal object NewsModule {
    @Provides
    @Singleton
    fun feeds(clock: Clock): FeedReader = HttpFeedReader(OkHttpClient(), clock)
}
