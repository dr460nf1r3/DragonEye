// A module that compares images with its reference images.
plugins {
    id("io.github.takahirom.roborazzi")
}

roborazzi {
    outputDir = layout.projectDirectory.dir("src/test/screenshots")
}

// Roborazzi copies the images to the build directory, and back after each run, also from the build cache. An image that
// was deleted or moved to another module would come back.
tasks.withType<Test>().configureEach {
    val references = layout.projectDirectory.dir("src/test/screenshots").asFile
    val copies = layout.buildDirectory.dir("intermediates/roborazzi")
    doFirst {
        val all =
            copies
                .get()
                .asFile
                .listFiles()
                .orEmpty()
        all.filterNot { references.resolve(it.name).exists() }.forEach { it.delete() }
    }
}
