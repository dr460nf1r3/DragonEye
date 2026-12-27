plugins {
    id("dragoneye.jvm.library")
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.konsist)
}

tasks.test {
    // Konsist reads the source of the other modules, which Gradle does not know as an input.
    inputs
        .files(
            isolated.rootProject.projectDirectory.asFileTree.matching {
                include("**/src/**/*.kt", "NOTICE.md")
                exclude("**/build/**")
            },
        ).withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("projectSource")
}
