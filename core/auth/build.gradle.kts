plugins {
    id("dragoneye.stack.test")
}

kover.reports.filters.excludes {
    // These types only have constructors, which the tests of their users reach.
    classes(
        "*.ApiResponse",
        "*.LoginRequest",
        "*.LoginResult$*",
        "*.RequestContent$*",
        "*.SessionState$*",
        "*.UserIdentity",
    )
}

dependencies {
    api(project(":core:model"))
    api(libs.androidx.datastore.core)
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
}
