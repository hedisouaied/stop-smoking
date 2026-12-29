import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    android {
        namespace = "com.stopsmoking.shared"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 33
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        androidResources { enable = true } // carries the font
        withHostTest { isIncludeAndroidResources = true }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.cmp.runtime)
            implementation(libs.cmp.foundation)
            implementation(libs.cmp.ui)
            implementation(libs.cmp.material3)
            implementation(libs.cmp.icons)
            implementation(libs.cmp.resources)
            implementation(libs.cmp.lifecycle.runtime)
            implementation(libs.cmp.lifecycle.viewmodel)
            implementation(libs.cmp.navigation)
            implementation(libs.coroutines.core)
            implementation(libs.serialization.json)
            api(libs.datetime)
            api(libs.room.runtime)
            api(libs.datastore.core)
        }
        androidMain.dependencies {
            implementation(libs.activity.compose)
            implementation(libs.coroutines.android)
            implementation(libs.datastore)
            implementation(libs.sqlite.framework)
        }
        iosMain.dependencies {
            implementation(libs.cryptography.cryptokit)
            // iOS's own SQLite lacks functions that Room's driver for it refers to.
            implementation(libs.sqlite.bundled)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.test.core)
            implementation(libs.test.ext)
        }
    }
}

compose.resources {
    packageOfResClass = "com.stopsmoking.shared.resources"
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    listOf("kspAndroid", "kspIosArm64", "kspIosSimulatorArm64").forEach { add(it, libs.room.compiler) }
}
