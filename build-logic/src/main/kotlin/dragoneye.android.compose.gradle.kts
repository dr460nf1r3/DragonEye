import org.dr460nf1r3.dragoneye.buildlogic.configureCompose

plugins {
    id("org.jetbrains.kotlin.plugin.compose")
    id("dragoneye.screenshots")
}

configureCompose(
    material = "androidx-compose-material3",
    optIns =
        listOf(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
        ),
)
