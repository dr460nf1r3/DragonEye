import org.dr460nf1r3.dragoneye.buildlogic.configureCompose

// The watch has a Material library of its own, and the one of the phone must not be next to it.
plugins {
    id("org.jetbrains.kotlin.plugin.compose")
    id("dragoneye.screenshots")
}

configureCompose(
    material = "androidx-wear-compose-material3",
    optIns = listOf("androidx.wear.compose.material3.ExperimentalWearComposeMaterial3Api"),
)
