plugins {
    id("dragoneye.stack.test")
    id("org.jetbrains.kotlin.plugin.serialization")
    application
}

application {
    // The name of the start script, of the archive of a release and of the directory in it.
    applicationName = "dragoneye-relay"
    mainClass = "org.dr460nf1r3.dragoneye.relay.MainKt"
    applicationDefaultJvmArgs = listOf("-Xmx128m")
}

dependencies {
    implementation(project(":core:alerts"))
    implementation(project(":core:health"))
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

val versionFile =
    tasks.register<WriteProperties>("versionFile") {
        destinationFile = layout.buildDirectory.file("version/relay.properties")
        // scripts/release.sh writes the version only into the build script of the app.
        val script = providers.fileContents(layout.settingsDirectory.file("app/build.gradle.kts")).asText
        property("version", script.map { Regex("(?<=versionName = \")[^\"]+").find(it)?.value.orEmpty() })
    }

tasks.processResources { from(versionFile) }

tasks.distTar {
    compression = Compression.GZIP
    archiveExtension = "tar.gz"
}
