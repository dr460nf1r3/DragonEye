package org.dr460nf1r3.dragoneye.installed

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.BuildConfig
import org.dr460nf1r3.dragoneye.R
import org.dr460nf1r3.dragoneye.core.update.InstalledApp
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object InstalledAppModule {
    @Provides
    @Singleton
    fun installedApp(
        @ApplicationContext context: Context,
    ): InstalledApp {
        val name = BuildConfig.VERSION_NAME
        val version = checkNotNull(ReleaseVersion.parse(name)) { "The version $name is not major.minor.patch" }
        return InstalledApp(version, flavor = BuildConfig.FLAVOR) {
            context.resources
                .openRawResource(R.raw.app_changelog)
                .bufferedReader()
                .use { it.readText() }
        }
    }
}
