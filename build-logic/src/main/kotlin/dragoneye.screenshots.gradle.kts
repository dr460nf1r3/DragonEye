import org.dr460nf1r3.dragoneye.buildlogic.ScreenshotLock

// A module that compares images with its reference images.
plugins {
    id("io.github.takahirom.roborazzi")
}

roborazzi {
    outputDir = layout.projectDirectory.dir("src/test/screenshots")
}

// The tests of two flavors share the images. Roborazzi replaces the reference images after the tests of one flavor, and
// the tests of the other one cannot read them at this moment.
val screenshotLock =
    gradle.sharedServices.registerIfAbsent("screenshots of $path", ScreenshotLock::class) {
        maxParallelUsages = 1
    }
tasks.named { it.startsWith("finalizeTestRoborazzi") }.configureEach { usesService(screenshotLock) }

// Roborazzi copies the images to the build directory, and back after each run, also from the build cache. An image that
// was deleted or moved to another module would come back.
tasks.withType<Test>().configureEach {
    usesService(screenshotLock)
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
