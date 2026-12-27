import org.dr460nf1r3.dragoneye.buildlogic.phoneApp

// The app of the watch. It has no flavor, because a watch without Google Play services has no Data Layer.
plugins {
    id("dragoneye.application.base")
    id("dragoneye.wear.compose")
}

android {
    defaultConfig {
        val phone = phoneApp()
        applicationId = phone.applicationId
        versionName = phone.versionName
    }
}
