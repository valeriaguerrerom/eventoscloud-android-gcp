plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Configuración del proyecto de Firebase / Google Cloud.
// Por defecto usa un proyecto "demo-" que solo existe en Firebase Emulator Suite (pruebas y CI).
// Para el proyecto real se pasan los valores de google-services.json como propiedades de Gradle:
//   ./gradlew assembleRelease -PfirebaseProjectId=... -PfirebaseAppId=... -PfirebaseApiKey=... -PusarEmulador=false
fun prop(nombre: String, porDefecto: String) = (project.findProperty(nombre) as String?) ?: porDefecto

android {
    namespace = "com.valeria.eventoscloud"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.valeria.eventoscloud"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${prop("firebaseProjectId", "demo-eventoscloud")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${prop("firebaseAppId", "1:123456789012:android:0a1b2c3d4e5f6a7b")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${prop("firebaseApiKey", "demo-api-key")}\"")
        buildConfigField("boolean", "USAR_EMULADOR", prop("usarEmulador", "true"))
        buildConfigField("String", "HOST_EMULADOR", "\"${prop("hostEmulador", "10.0.2.2")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Firebase (Google Cloud): autenticación y base de datos Cloud Firestore
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
