import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvm {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.foundation)
            implementation(libs.compose.resources)
            implementation(libs.material3)
            implementation(libs.ktor.core)
            implementation(libs.kotlinx.json)
            implementation(libs.kotlinx.datetime)
        }
        jvmMain.dependencies {
            runtimeOnly(libs.ktor.cio)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.ktor.mock)
            runtimeOnly(compose.desktop.currentOs)
        }
    }
}

compose.resources {
    packageOfResClass = "tripplaner.resources"
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}
