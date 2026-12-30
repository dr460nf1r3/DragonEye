plugins {
    id("dragoneye.jvm.library")
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.konsist)
}

tasks.test {
    // The tests read the source of the other modules and some documents, which Gradle does not know as an input.
    inputs
        .files(
            isolated.rootProject.projectDirectory.asFileTree.matching {
                include(
                    "**/src/**/*.kt",
                    "**/src/main/res/drawable/*",
                    "**/src/main/res/values*/*.xml",
                    "**/*.gradle.kts",
                    "NOTICE.md",
                    "config/detekt/detekt.yml",
                    "docs/spec.md",
                    "docs/src/content/docs/images/**",
                    "docs/src/styles/colors.css",
                    "architecture-tests/screens-without-image",
                    "app/src/main/generated/baselineProfiles/*",
                )
                exclude("**/build/**")
            },
        ).withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("projectSource")
}
