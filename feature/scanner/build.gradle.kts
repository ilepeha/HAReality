plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.heritage.feature.scanner"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }
    defaultConfig {
        minSdk = 24
        val cameraStrongThreshold = providers
            .gradleProperty("HERITAGE_CAMERA_RECOGNITION_STRONG_THRESHOLD")
            .orElse("0.72")
            .get()
        val cameraSoftThreshold = providers
            .gradleProperty("HERITAGE_CAMERA_RECOGNITION_SOFT_THRESHOLD")
            .orElse("0.5")
            .get()
        buildConfigField("double", "CAMERA_RECOGNITION_STRONG_THRESHOLD", cameraStrongThreshold)
        buildConfigField("double", "CAMERA_RECOGNITION_SOFT_THRESHOLD", cameraSoftThreshold)
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(project(":core:designsystem"))
    implementation(project(":core:model"))
    implementation(project(":data:content"))
    implementation(project(":domain:recognition"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.hilt.android)
    implementation(libs.mlkit.barcode)
    implementation(libs.mlkit.image.labeling)
    implementation(libs.kotlinx.coroutines.android)
    ksp(libs.hilt.compiler)
}
