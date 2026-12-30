package org.dr460nf1r3.dragoneye.core.auth

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.auth.session.LoginData
import org.dr460nf1r3.dragoneye.core.backup.ProfilePart
import org.dr460nf1r3.dragoneye.core.model.ProfileData

@Module
@InstallIn(SingletonComponent::class)
internal interface LoginDataModule {
    @Binds
    @IntoSet
    fun logins(data: LoginData): ProfileData

    companion object {
        @Provides
        fun loginData(authentication: Authentication): LoginData = authentication.loginData

        @Provides
        @ElementsIntoSet
        fun backupParts(authentication: Authentication): Set<ProfilePart<*>> = authentication.backupParts
    }
}
