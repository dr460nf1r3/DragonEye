plugins {
    id("dragoneye.android.feature")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.feature.query"
}

dependencies {
    api(project(":core:query"))
}
