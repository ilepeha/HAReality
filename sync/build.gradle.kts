plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.heritage.sync"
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
    implementation(project(":data:assets"))
    implementation(project(":data:content"))
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.javax.inject)

    testImplementation(project(":core:testing"))
    testImplementation(libs.androidx.work.testing)
}
