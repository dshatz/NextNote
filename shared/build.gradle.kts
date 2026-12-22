plugins {
    alias(libs.plugins.mp)
    alias(libs.plugins.android.lib)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.kt)
    alias(libs.plugins.koin.compiler)
    alias(libs.plugins.sqldelight)
}

kotlin {
    jvmToolchain(21)
    applyDefaultHierarchyTemplate()

    android {
        namespace = "com.dshatz.nextnote.shared"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 24
        withHostTest {}
        androidResources.enable = true
    }
    jvm()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.nextcloud.kt)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.resources)


            implementation(libs.androidx.navigation3.runtime)
            implementation(libs.androidx.navigation3.ui)
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlinx.coroutines)
            implementation(libs.settings)
            implementation(libs.compose.markdown)
            api(libs.sqldelight.runtime)
            implementation(libs.connectivity.core)
            implementation(libs.sqldelight.coroutines)
        }
        androidMain.dependencies {
            implementation(libs.sqldelight.android)
            implementation(libs.connectivity.device)
        }
        jvmMain.dependencies {
            implementation(libs.sqldelight.jvm)
            implementation(libs.connectivity.http)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native)
            implementation(libs.connectivity.device)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
    }
}

sqldelight {
    databases {
        create("NextNoteDatabase") {
            packageName.set("com.dshatz.nextnote.db")
        }
    }
}

kotlin.sourceSets.getByName("jvmTest").kotlin.srcDir("$rootDir/testing/src")

val jvmTestCompilation = kotlin.jvm().compilations.getByName("test")

tasks.named<Test>("jvmTest") {
    exclude("**/integration/**")
}

tasks.register<Test>("integrationTest") {
    description = "Runs tests against a Nextcloud server started with Docker."
    group = "verification"
    testClassesDirs = jvmTestCompilation.output.classesDirs
    classpath = jvmTestCompilation.output.allOutputs + jvmTestCompilation.runtimeDependencyFiles
    include("**/integration/**")
}
