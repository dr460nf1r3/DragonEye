// A module that compares images with its reference images.
plugins {
    id("io.github.takahirom.roborazzi")
}

roborazzi {
    outputDir = layout.projectDirectory.dir("src/test/screenshots")
}
