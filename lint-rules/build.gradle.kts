plugins {
    id("dragoneye.jvm.library")
}

dependencies {
    compileOnly(libs.detekt.api)

    detektPlugins(libs.detekt.rules.ruleauthors)

    testImplementation(libs.detekt.api)
    testImplementation(libs.detekt.test)
    testImplementation(libs.detekt.test.utils)
    testImplementation(libs.junit)
}
