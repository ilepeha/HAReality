plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.heritage.core.ar"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }
    defaultConfig {
        minSdk = 24
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.arcore)
    implementation(libs.mlkit.barcode)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(project(":core:testing"))
}
