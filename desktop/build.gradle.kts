import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
    id("org.jetbrains.compose") version "1.9.3"
}

group = "com.mojam.judhur"
version = "1.0.0"

kotlin {
    jvmToolchain(21)
}

val syncSharedSources by tasks.registering(Sync::class) {
    from("../app/src/main/java") {
        exclude(
            "com/mojam/judhur/MainActivity.kt",
            "com/mojam/judhur/data/LexiconRepository.kt",
            "com/mojam/judhur/ui/MojamViewModel.kt"
        )
    }
    into(layout.buildDirectory.dir("generated/shared-src"))
}

sourceSets {
    main {
        kotlin {
            srcDir(syncSharedSources)
        }
        resources {
            srcDir("../app/src/main/assets")
            srcDir("assets")
        }
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    implementation("org.json:json:20240303")
}

compose.desktop {
    application {
        mainClass = "com.mojam.judhur.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Exe)
            packageName = "MojamAlJudhur"
            packageVersion = "1.0.0"
            description = "معجم الجذور العربية — التحليل الصرفي والمعاجم بلا إنترنت"
            vendor = "Mustafa Ajami"
            modules("java.desktop", "java.prefs", "java.logging", "jdk.crypto.ec")
            windows {
                iconFile.set(project.file("assets/app.ico"))
            }
        }
    }
}
