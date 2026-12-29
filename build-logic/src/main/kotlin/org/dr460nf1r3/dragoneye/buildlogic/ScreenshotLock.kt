package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

/** Lets only one task of a module use its reference images at a time. */
abstract class ScreenshotLock : BuildService<BuildServiceParameters.None>
