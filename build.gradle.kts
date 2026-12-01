plugins {
    id("java")
    id("com.gradleup.shadow") version "9.6.1"
}

// group i version są w gradle.properties

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/releases/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
    compileOnly("me.clip:placeholderapi:2.12.3")
    // Sterownik SQLite dostarcza serwer Paper w runtime, więc nie pakujemy go do jara
    compileOnly("org.xerial:sqlite-jdbc:3.49.1.0")
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(25)
    }
    processResources {
        filteringCharset = "UTF-8"
        val props = mapOf("version" to version)
        // Bez tego zmiana samej wersji nie unieważnia zadania i paper-plugin.yml w jarze zostaje ze starym numerem
        inputs.properties(props)
        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }
    shadowJar {
        archiveClassifier.set("")
    }
    jar {
        archiveClassifier.set("")
    }
    build {
        dependsOn(shadowJar)
    }
}
