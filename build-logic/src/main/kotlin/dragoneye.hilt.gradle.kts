import org.dr460nf1r3.dragoneye.buildlogic.library

plugins {
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

dependencies {
    add("implementation", library("hilt-android"))
    ksp(library("hilt-compiler"))
    constraints {
        ksp(library("kotlin-metadata")) {
            because("Hilt 2.61 brings kotlin-metadata-jvm 2.3.21, which cannot read the metadata of Kotlin 2.5.0")
        }
    }
}
