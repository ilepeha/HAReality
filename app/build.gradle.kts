import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

fun resolveSecret(
    providers: org.gradle.api.provider.ProviderFactory,
    projectRoot: java.io.File,
    gradleKey: String,
    localPropertiesKey: String
): String {
    val fromGradleProperty = providers.gradleProperty(gradleKey).orNull?.trim().orEmpty()
    if (fromGradleProperty.isNotEmpty()) return fromGradleProperty

    val secretsProperties = Properties()
    val secretsPropertiesFile = projectRoot.resolve("secrets.properties")
    if (secretsPropertiesFile.exists()) {
        secretsPropertiesFile.inputStream().use(secretsProperties::load)
        val fromSecretsProperties = secretsProperties.getProperty(localPropertiesKey, "").trim()
        if (fromSecretsProperties.isNotEmpty()) return fromSecretsProperties
    }

    val localProperties = Properties()
    val localPropertiesFile = projectRoot.resolve("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use(localProperties::load)
        val fromLocalProperties = localProperties.getProperty(localPropertiesKey, "").trim()
        if (fromLocalProperties.isNotEmpty()) return fromLocalProperties
    }

    return System.getenv(gradleKey)?.trim().orEmpty()
}

android {
    namespace = "com.heritage.app"

    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.heritage.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0-m1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["ARCORE_API_KEY"] = resolveSecret(
            providers = providers,
            projectRoot = rootProject.projectDir,
            gradleKey = "HERITAGE_ARCORE_API_KEY",
            localPropertiesKey = "ARCORE_API_KEY"
        )
        manifestPlaceholders["MAPS_API_KEY"] = resolveSecret(
            providers = providers,
            projectRoot = rootProject.projectDir,
            gradleKey = "HERITAGE_MAPS_API_KEY",
            localPropertiesKey = "MAPS_API_KEY"
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":data:assets"))
    implementation(project(":data:content"))
    implementation(project(":sync"))
    implementation(project(":feature:arviewer"))
    implementation(project(":feature:home"))
    implementation(project(":feature:scanner"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:story"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(project(":core:testing"))
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.navigation.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
}
