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
    maven("https://repo.extendedclip.com/releases/") {
        content { includeGroup("me.clip") }
    }
    // ModelEngine tylko z repozytorium Lumine (inne repo nie są o niego pytane)
    exclusiveContent {
        forRepository { maven("https://mvn.lumine.io/repository/maven-public/") }
        filter { includeGroup("com.ticxo.modelengine") }
    }
    // Nexo tylko z repozytorium Nexo
    exclusiveContent {
        forRepository { maven("https://repo.nexomc.com/releases") }
        filter { includeGroup("com.nexomc") }
    }
    // PacketEvents (hologramy na pakietach) tylko z repozytorium CodeMC
    exclusiveContent {
        forRepository { maven("https://repo.codemc.io/repository/maven-releases/") }
        filter { includeGroup("com.github.retrooper") }
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
    compileOnly("me.clip:placeholderapi:2.12.3")
    // Opcjonalne modele na skrzynkach; ModelEngine dostarcza serwer
    compileOnly("com.ticxo.modelengine:ModelEngine:R4.2.0")
    // Opcjonalny wygląd kluczy z przedmiotów Nexo (material: nexo:<id>); Nexo dostarcza serwer
    compileOnly("com.nexomc:nexo:1.30.2") { isTransitive = false }
    // Opcjonalne hologramy na pakietach (tekst osobny dla każdego gracza); PacketEvents dostarcza serwer
    compileOnly("com.github.retrooper:packetevents-api:2.15.1") { isTransitive = false }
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
        // Tekstury z domyślnej paczki Minecrafta (folder obok projektu) dla okna animacji ROLL: ikony nagród
        // (item/, block/), cyfry (font/ascii.png), pasek szybkiego wyboru, ramka wybranego slotu i ramka osiągnięcia.
        // Bez tego folderu okno działa, ale bez ikon i z zastępczymi teksturami slotu/wskaźnika
        from(rootDir.resolve("../default-pack-26.4/assets/minecraft/textures")) {
            include("item/**/*.png", "block/**/*.png", "font/ascii.png", "colormap/grass.png",
                    "gui/sprites/hud/hotbar.png", "gui/sprites/hud/hotbar_selection.png",
                    "gui/sprites/advancements/task_frame_unobtained.png")
            into("vanilla-textures")
        }
        // Definicje przedmiotów i modele bloków: z nich plugin rysuje ikony bloków 3D jak w ekwipunku
        from(rootDir.resolve("../default-pack-26.4/assets/minecraft")) {
            include("items/*.json", "models/block/**/*.json")
            into("vanilla-models")
        }
        // Definicje zwykłej czcionki: z nich plugin składa powiększoną czcionkę nazwy nagrody nad paskiem ROLL
        from(rootDir.resolve("../default-pack-26.4/assets/minecraft/font/include")) {
            include("default.json", "space.json")
            into("vanilla-fonts")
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
