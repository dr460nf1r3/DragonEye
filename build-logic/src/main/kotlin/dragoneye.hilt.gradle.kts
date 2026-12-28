import org.dr460nf1r3.dragoneye.buildlogic.addHilt

plugins {
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

addHilt("hilt-android")
