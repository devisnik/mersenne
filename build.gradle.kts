import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version "2.2.20"
    application
}

group = "org.example"
version = "1.0-SNAPSHOT"

// kotlin {
//     jvmToolchain {
//         languageVersion.set(JavaLanguageVersion.of(17))
//     }
// }

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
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
