plugins {
    id("dragoneye.jvm.library")
}

dependencies {
    api(project(":core:auth"))
    api(project(":core:dashboard"))
    api(project(":core:model"))
    api(libs.androidx.datastore.core)
    api(libs.junit)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.test)
}
