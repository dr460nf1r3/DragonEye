plugins {
    id("dragoneye.jvm.library")
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.konsist)
}

tasks.test {
    // The tests read the source of the other modules and two documents, which Gradle does not know as an input.
    inputs
        .files(
            isolated.rootProject.projectDirectory.asFileTree.matching {
                include(
                    "**/src/**/*.kt",
                    "**/src/main/res/values*/*.xml",
                    "**/build.gradle.kts",
                    "NOTICE.md",
                    "docs/spec.md",
                )
                exclude("**/build/**")
            },
        ).withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("projectSource")
}
