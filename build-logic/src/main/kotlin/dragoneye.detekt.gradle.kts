import org.dr460nf1r3.dragoneye.buildlogic.library

plugins {
    id("dev.detekt")
}

detekt {
    buildUponDefaultConfig = true
    allRules = true
    config.setFrom(isolated.rootProject.projectDirectory.file("config/detekt/detekt.yml"))
}

dependencies {
    detektPlugins(library("compose-rules-detekt"))
    detektPlugins(project(":lint-rules"))
}
