plugins {
    id("dragoneye.jvm.library")
}

dependencies {
    api(project(":core:alerts"))
    api(project(":core:assistant"))
    api(project(":core:auth"))
    api(project(":core:backup"))
    api(project(":core:dashboard"))
    api(project(":core:health"))
    api(project(":core:kept"))
    api(project(":core:logs"))
    api(project(":core:model"))
    api(project(":core:notify"))
    api(project(":core:query"))
    api(project(":core:surface"))
    api(project(":core:update"))
    api(project(":core:wear"))
    api(libs.androidx.datastore.core)
    api(libs.junit)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.test)

    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
}
