import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version "2.2.20"
    id("app.cash.sqldelight") version "2.1.0"
    application
}

repositories {
    google()
    mavenCentral()
}

sqldelight {
    databases {
        create("Mersenne") {
            packageName.set("de.devisnik.mersenne.data")
            schemaOutputDirectory.set(file("src/main/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
}


group = "org.example"
version = "1.0-SNAPSHOT"

// kotlin {
//     jvmToolchain {
//         languageVersion.set(JavaLanguageVersion.of(17))
//     }
// }

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("app.cash.sqldelight:sqlite-driver:2.1.0")

    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

// tasks.withType<KotlinCompile> {
//     kotlinOptions.jvmTarget = JavaLanguageVersion.of(17).toString()
// }

application {
    mainClass.set("LucasLehmerKt")
}
