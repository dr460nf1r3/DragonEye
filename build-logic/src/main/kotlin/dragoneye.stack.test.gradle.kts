import dev.detekt.gradle.Detekt
import org.dr460nf1r3.dragoneye.buildlogic.library
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    id("dragoneye.jvm.library")
}

val stackTest = "stackTest"
val stackLogin = ":testing:stack"
val defaultState = isolated.rootProject.projectDirectory.dir(".dev/stack")
val stateDirectory = providers.environmentVariable("DRAGONEYE_STATE").orElse(defaultState.toString())
val domain = providers.environmentVariable("DRAGONEYE_DOMAIN").orElse("127.0.0.1.sslip.io")

testing {
    suites {
        register<JvmTestSuite>(stackTest) {
            useJUnit(library("junit").map { it.version.orEmpty() })
            dependencies {
                implementation(project())
                implementation(library("kotlinx-coroutines-test"))
                // The login to the stack tests itself with the same suite.
                if (path != stackLogin) implementation(project(stackLogin))
            }
            targets.configureEach {
                testTask.configure {
                    description = "Runs the tests that need the running test stack."
                    inputs.property("stackState", stateDirectory)
                    inputs.property("stackDomain", domain)
                    outputs.upToDateWhen { false }
                    outputs.doNotCacheIf("The result depends on the running test stack") { true }
                    // The message says how to start the stack, and the stack trace hides it.
                    testLogging {
                        exceptionFormat = TestExceptionFormat.FULL
                        showCauses = false
                        showStackTraces = false
                    }
                    environment("DRAGONEYE_STATE", stateDirectory.get())
                    environment("DRAGONEYE_DOMAIN", domain.get())
                }
            }
        }
    }
}

kotlin.target.compilations.named(stackTest) {
    // Like a unit test, the suite can wire the classes that only Hilt creates in the app.
    associateWith(kotlin.target.compilations["main"])
}

kover {
    currentProject {
        // The coverage must not depend on a running test stack.
        instrumentation.disabledForTestTasks.add(stackTest)
        sources.excludedSourceSets.add(stackTest)
    }
}

tasks.named<Detekt>("detektStackTest") {
    config.from(isolated.rootProject.projectDirectory.file("config/detekt/other-tests.yml"))
}

tasks.check {
    // detekt with type resolution also compiles the suite.
    dependsOn("detektStackTest")
}
