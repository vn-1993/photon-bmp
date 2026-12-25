plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

group = "dev.frijol.photonbmp"
version = "23.0.14"

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("dev.frijol.photonbmp.desktop.PhotonDesktopMainKt")
}

dependencies {
    testImplementation(libs.junit)
}

tasks.register<Jar>("fatJar") {
    group = "distribution"
    description = "Builds a runnable uber-JAR for jpackage Windows .exe packaging."
    archiveBaseName.set("PhotonBMP-desktop")
    archiveClassifier.set("all")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest {
        attributes["Main-Class"] = "dev.frijol.photonbmp.desktop.PhotonDesktopMainKt"
    }
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get()
            .filter { it.name.endsWith(".jar") }
            .map { zipTree(it) }
    })
}
