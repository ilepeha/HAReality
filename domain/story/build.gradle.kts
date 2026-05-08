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
    namespace = "com.heritage.domain.story"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }
    defaultConfig {
        minSdk = 24
        val aiEndpoint = resolveConfig(project, "HERITAGE_AI_ENRICHMENT_ENDPOINT")
        buildConfigField("String", "AI_ENRICHMENT_ENDPOINT", "\"$aiEndpoint\"")
        buildConfigField("int", "AI_HTTP_TIMEOUT_MS", "8000")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(libs.hilt.android)
    implementation(libs.javax.inject)
    implementation(libs.kotlinx.coroutines.android)
    ksp(libs.hilt.compiler)

    testImplementation(project(":core:testing"))
}
