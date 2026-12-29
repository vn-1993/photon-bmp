plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

// ── Fuente ÚNICA de versión (raíz): gradle.properties → photonVersionName / photonVersionCode.
// La misma que usa la APK Android. NO escribir versiones a mano en este archivo.
val photonVersionName: String = (findProperty("photonVersionName") as? String)?.takeIf { it.isNotBlank() } ?: "0.0-v0"
val photonVersionCode: String = (findProperty("photonVersionCode") as? String)?.takeIf { it.isNotBlank() } ?: "0"
// jpackage en Windows exige --app-version numérica tipo X.Y.Z: de "35.0-v26" se deriva "35.0.26".
val winAppVersion: String =
    Regex("\\d+").findAll(photonVersionName).map { it.value }.joinToString(".").ifEmpty { "1.0.0" }

group = "dev.frijol.photonbmp"
version = photonVersionName

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("dev.frijol.photonbmp.desktop.PhotonDesktopMainKt")
}

dependencies {
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.formdev:flatlaf:3.5.4")
    testImplementation(libs.junit)
}

// ── Recurso de versión en tiempo de ejecución: /photon-version.properties dentro del JAR.
// DesktopUpdateManager lo lee para saber su versión actual y compararla con GitHub Releases.
val photonVersionResourceDir = layout.buildDirectory.dir("generated-resources/photonVersion")
val generatePhotonVersionResource by tasks.registering {
    description = "Genera photon-version.properties (fuente de versión en runtime del Desktop)."
    val versionNameValue = photonVersionName
    val versionCodeValue = photonVersionCode
    val outDirProvider = photonVersionResourceDir
    inputs.property("versionName", versionNameValue)
    inputs.property("versionCode", versionCodeValue)
    outputs.dir(outDirProvider)
    doLast {
        val dir = outDirProvider.get().asFile
        dir.mkdirs()
        File(dir, "photon-version.properties").writeText(
            "versionName=$versionNameValue\nversionCode=$versionCodeValue\n"
        )
    }
}
sourceSets {
    main {
        resources.srcDir(photonVersionResourceDir)
    }
}
tasks.named("processResources") {
    dependsOn(generatePhotonVersionResource)
}

tasks.register<Jar>("fatJar") {
    group = "distribution"
    description = "Builds a runnable uber-JAR for jpackage Windows .exe packaging."
    archiveBaseName.set("PhotonBMP-desktop")
    archiveClassifier.set("all")
    // Nombre estable sin versión (PhotonBMP-desktop-all.jar): es el --main-jar fijo de jpackage.
    archiveVersion.set("")
    destinationDirectory.set(layout.buildDirectory.dir("fatjar"))
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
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

// ── Instalador Windows con jpackage (tipo exe, requiere WiX Toolset 3.x en el PATH).
// Solo puede ejecutarse EN Windows (en Linux/macOS la tarea se salta por onlyIf).
// UUID de upgrade FIJO: cada versión nueva se instala ENCIMA de la anterior, sin duplicar la app.
// NO cambiar este UUID nunca, o Windows tratará la versión nueva como otra app distinta.
val winUpgradeUuid = "4bd6eeff-0ffc-42bd-91d7-37301888566f"
val jpackageExe = File(System.getProperty("java.home"), "bin/jpackage.exe").absolutePath
val appImageDir = layout.buildDirectory.dir("jpackage/image")
val installerDir = layout.buildDirectory.dir("installer")
val installerAssetName = "PhotonBMP-win64-setup.exe"

tasks.register<Exec>("packageWindowsAppImage") {
    group = "distribution"
    description = "Crea la app-image de Windows con jpackage (paso 1 del instalador .exe)."
    dependsOn("fatJar")
    onlyIf("jpackage solo corre en Windows") {
        System.getProperty("os.name").lowercase().contains("win")
    }
    val fatJarDir = layout.buildDirectory.dir("fatjar").get().asFile
    val outDir = appImageDir.get().asFile
    doFirst {
        outDir.deleteRecursively()
        outDir.mkdirs()
    }
    commandLine(
        jpackageExe,
        "--type", "app-image",
        "--name", "Photon BMP",
        "--app-version", winAppVersion,
        "--vendor", "Frijol",
        "--description", "Photon BMP · Santoni CAD Studio",
        "--icon", project.file("src/main/resources/photon_logo.ico").absolutePath,
        "--input", fatJarDir.absolutePath,
        "--main-jar", "PhotonBMP-desktop-all.jar",
        "--dest", outDir.absolutePath,
    )
}

tasks.register<Exec>("packageWindowsInstaller") {
    group = "distribution"
    description = "Genera el instalador $installerAssetName con jpackage --type exe (Windows + WiX 3.x)."
    dependsOn("packageWindowsAppImage")
    onlyIf("jpackage tipo exe solo corre en Windows") {
        System.getProperty("os.name").lowercase().contains("win")
    }
    val outDir = installerDir.get().asFile
    val assetName = installerAssetName
    doFirst {
        outDir.mkdirs()
    }
    commandLine(
        jpackageExe,
        "--type", "exe",
        "--name", "Photon BMP",
        "--app-version", winAppVersion,
        "--vendor", "Frijol",
        "--description", "Photon BMP · Santoni CAD Studio",
        "--icon", project.file("src/main/resources/photon_logo.ico").absolutePath,
        "--app-image", File(appImageDir.get().asFile, "Photon BMP").absolutePath,
        "--dest", outDir.absolutePath,
        "--win-dir-chooser",
        "--win-menu",
        "--win-menu-group", "Photon BMP",
        "--win-shortcut",
        "--win-per-user-install",
        "--win-upgrade-uuid", winUpgradeUuid,
    )
    doLast {
        // jpackage nombra la salida "Photon BMP-<version>.exe": se renombra al asset fijo
        // que buscan el actualizador Desktop y el enlace que comparte la app Android.
        val produced = outDir.listFiles { f -> f.isFile && f.name.endsWith(".exe", ignoreCase = true) }
            ?.maxByOrNull { it.lastModified() }
            ?: throw GradleException("jpackage no produjo ningún .exe en $outDir")
        val target = File(outDir, assetName)
        if (produced.absolutePath != target.absolutePath) {
            produced.copyTo(target, overwrite = true)
        }
        println("Instalador listo: ${target.absolutePath} (${target.length()} bytes)")
    }
}
