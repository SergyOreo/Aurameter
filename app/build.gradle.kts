plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
}

val projectPath = rootDir.absolutePath
val isWindows = System.getProperty("os.name").startsWith("Windows")
val isInOneDrive = Regex("""(?:^|\\)OneDrive(?: - [^\\]+)?(?:\\|$)""", RegexOption.IGNORE_CASE)
    .containsMatchIn(projectPath)

// Evita que la sincronización de OneDrive bloquee archivos generados por Gradle.
if (isWindows && isInOneDrive) {
    val projectId = projectPath.hashCode().toUInt().toString(16)
    val buildPath = file("${System.getProperty("java.io.tmpdir")}/Aurameter/$projectId/app")
    layout.buildDirectory.set(buildPath)
}

android {
    namespace = "com.example.holamundo2026"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.holamundo2026"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

// Coil para cargar imágenes
    implementation("io.coil-kt:coil:2.4.0")
}
