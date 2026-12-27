// Maven Central answers the address ranges of cloud machines with status 429. Google hosts a mirror of it.
val mirror = "https://maven-central.storage-download.googleapis.com/maven2/"

fun RepositoryHandler.useMirror() {
    withType<MavenArtifactRepository>().configureEach {
        if (url.host == "repo.maven.apache.org") setUrl(mirror)
    }
}

settingsEvaluated {
    pluginManagement.repositories.useMirror()
    @Suppress("UnstableApiUsage")
    dependencyResolutionManagement.repositories.useMirror()
}

allprojects {
    tasks.withType<Test>().configureEach {
        systemProperty("robolectric.dependency.repo.url", mirror)
    }
}
