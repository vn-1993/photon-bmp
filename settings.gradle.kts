pluginManagement {
  repositories {
    maven { url = uri("http://[::1]:8765/google"); isAllowInsecureProtocol = true }
    maven { url = uri("http://[::1]:8765/gplugin"); isAllowInsecureProtocol = true }
    maven { url = uri("http://[::1]:8765/central"); isAllowInsecureProtocol = true }
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    maven { url = uri("http://[::1]:8765/google"); isAllowInsecureProtocol = true }
    maven { url = uri("http://[::1]:8765/central"); isAllowInsecureProtocol = true }
  }
}

rootProject.name = "Photon"
include(":app")
