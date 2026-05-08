fun resolveConfig(project: org.gradle.api.Project, key: String): String =
    project.findProperty(key)?.toString()?.trim().orEmpty().ifBlank {
        System.getenv(key)?.trim().orEmpty()
    }

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.heritage.data.content"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }
    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        val authBaseUrl = resolveConfig(project, "HERITAGE_AUTH_API_BASE_URL")
        val authClientId = resolveConfig(project, "HERITAGE_AUTH_CLIENT_ID")
        val remoteAuthEnabled = authBaseUrl.isNotBlank() && authClientId.isNotBlank()
        buildConfigField("boolean", "ENABLE_REMOTE_AUTH", remoteAuthEnabled.toString())
        buildConfigField("String", "AUTH_API_BASE_URL", "\"$authBaseUrl\"")
        buildConfigField("String", "AUTH_CLIENT_ID", "\"$authClientId\"")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.hilt.android)
    implementation(libs.kotlinx.coroutines.android)
    ksp(libs.androidx.hilt.compiler)
    ksp(libs.androidx.room.compiler)
    ksp(libs.hilt.compiler)

    testImplementation(project(":core:testing"))
    testImplementation(libs.androidx.room.testing)

    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
