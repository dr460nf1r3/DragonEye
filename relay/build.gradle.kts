plugins {
    id("dragoneye.stack.test")
    id("org.jetbrains.kotlin.plugin.serialization")
    application
}

application {
    mainClass = "org.dr460nf1r3.dragoneye.relay.MainKt"
    applicationDefaultJvmArgs = listOf("-Xmx128m")
}

dependencies {
    implementation(project(":core:alerts"))
    implementation(project(":core:model"))
    implementation(project(":core:notify"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.http)
    implementation(libs.ktor.server.body.limit)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.core)
    implementation(libs.slf4j.api)

    runtimeOnly(libs.slf4j.simple)
    runtimeOnly(libs.sqlite.jdbc)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.core)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.okhttp)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okio)

    "stackTestImplementation"(libs.okhttp)
    "stackTestImplementation"(libs.tink.webpush)
}
