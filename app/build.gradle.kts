import java.util.Locale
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

fun resolveSecretForEnvironment(
    providers: org.gradle.api.provider.ProviderFactory,
    projectRoot: java.io.File,
    gradleKey: String,
    localPropertiesKey: String,
    environmentName: String
): String {
    val envSuffix = environmentName.uppercase(Locale.US)
    val envScopedGradleKey = "${gradleKey}_$envSuffix"
    val envScopedLocalKey = "${localPropertiesKey}_$envSuffix"
    return resolveSecret(
        providers = providers,
        projectRoot = projectRoot,
        gradleKey = envScopedGradleKey,
        localPropertiesKey = envScopedLocalKey
    ).ifBlank {
        resolveSecret(
            providers = providers,
            projectRoot = projectRoot,
            gradleKey = gradleKey,
            localPropertiesKey = localPropertiesKey
        )
    }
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
        manifestPlaceholders["ARCORE_API_KEY"] = ""
        manifestPlaceholders["MAPS_API_KEY"] = ""
        buildConfigField("String", "APP_ENVIRONMENT", "\"dev\"")
    }

    flavorDimensions += "environment"
    productFlavors {
        create("dev") {
            dimension = "environment"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            buildConfigField("String", "APP_ENVIRONMENT", "\"dev\"")
            manifestPlaceholders["ARCORE_API_KEY"] = resolveSecretForEnvironment(
                providers = providers,
                projectRoot = rootProject.projectDir,
                gradleKey = "HERITAGE_ARCORE_API_KEY",
                localPropertiesKey = "ARCORE_API_KEY",
                environmentName = "dev"
            )
            manifestPlaceholders["MAPS_API_KEY"] = resolveSecretForEnvironment(
                providers = providers,
                projectRoot = rootProject.projectDir,
                gradleKey = "HERITAGE_MAPS_API_KEY",
                localPropertiesKey = "MAPS_API_KEY",
                environmentName = "dev"
            )
        }
        create("stage") {
            dimension = "environment"
            applicationIdSuffix = ".stage"
            versionNameSuffix = "-stage"
            buildConfigField("String", "APP_ENVIRONMENT", "\"stage\"")
            manifestPlaceholders["ARCORE_API_KEY"] = resolveSecretForEnvironment(
                providers = providers,
                projectRoot = rootProject.projectDir,
                gradleKey = "HERITAGE_ARCORE_API_KEY",
                localPropertiesKey = "ARCORE_API_KEY",
                environmentName = "stage"
            )
            manifestPlaceholders["MAPS_API_KEY"] = resolveSecretForEnvironment(
                providers = providers,
                projectRoot = rootProject.projectDir,
                gradleKey = "HERITAGE_MAPS_API_KEY",
                localPropertiesKey = "MAPS_API_KEY",
                environmentName = "stage"
            )
        }
        create("prod") {
            dimension = "environment"
            buildConfigField("String", "APP_ENVIRONMENT", "\"prod\"")
            manifestPlaceholders["ARCORE_API_KEY"] = resolveSecretForEnvironment(
                providers = providers,
                projectRoot = rootProject.projectDir,
                gradleKey = "HERITAGE_ARCORE_API_KEY",
                localPropertiesKey = "ARCORE_API_KEY",
                environmentName = "prod"
            )
            manifestPlaceholders["MAPS_API_KEY"] = resolveSecretForEnvironment(
                providers = providers,
                projectRoot = rootProject.projectDir,
                gradleKey = "HERITAGE_MAPS_API_KEY",
                localPropertiesKey = "MAPS_API_KEY",
                environmentName = "prod"
            )
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    lint {
        lintConfig = file("lint.xml")
        checkDependencies = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

tasks.register("validateProdSecrets") {
    group = "verification"
    description = "Validates production maps/AR keys and backend endpoint configuration."
    doLast {
        val arcoreKey = resolveSecretForEnvironment(
            providers = providers,
            projectRoot = rootProject.projectDir,
            gradleKey = "HERITAGE_ARCORE_API_KEY",
            localPropertiesKey = "ARCORE_API_KEY",
            environmentName = "prod"
        )
        val mapsKey = resolveSecretForEnvironment(
            providers = providers,
            projectRoot = rootProject.projectDir,
            gradleKey = "HERITAGE_MAPS_API_KEY",
            localPropertiesKey = "MAPS_API_KEY",
            environmentName = "prod"
        )
        val authApiBaseUrl = resolveSecretForEnvironment(
            providers = providers,
            projectRoot = rootProject.projectDir,
            gradleKey = "HERITAGE_AUTH_API_BASE_URL",
            localPropertiesKey = "AUTH_API_BASE_URL",
            environmentName = "prod"
        )
        val authClientId = resolveSecretForEnvironment(
            providers = providers,
            projectRoot = rootProject.projectDir,
            gradleKey = "HERITAGE_AUTH_CLIENT_ID",
            localPropertiesKey = "AUTH_CLIENT_ID",
            environmentName = "prod"
        )
        val aiEndpoint = resolveSecretForEnvironment(
            providers = providers,
            projectRoot = rootProject.projectDir,
            gradleKey = "HERITAGE_AI_ENRICHMENT_ENDPOINT",
            localPropertiesKey = "AI_ENRICHMENT_ENDPOINT",
            environmentName = "prod"
        )
        check(arcoreKey.isNotBlank()) {
            "Missing production ARCore API key. Provide HERITAGE_ARCORE_API_KEY_PROD or ARCORE_API_KEY_PROD."
        }
        check(mapsKey.isNotBlank()) {
            "Missing production Maps API key. Provide HERITAGE_MAPS_API_KEY_PROD or MAPS_API_KEY_PROD."
        }
        check(authApiBaseUrl.startsWith("https://")) {
            "Missing/invalid production auth API URL. Provide HERITAGE_AUTH_API_BASE_URL_PROD or AUTH_API_BASE_URL_PROD."
        }
        check(authClientId.isNotBlank()) {
            "Missing production auth client id. Provide HERITAGE_AUTH_CLIENT_ID_PROD or AUTH_CLIENT_ID_PROD."
        }
        check(aiEndpoint.startsWith("https://")) {
            "Missing/invalid production AI enrichment endpoint. Provide HERITAGE_AI_ENRICHMENT_ENDPOINT_PROD or AI_ENRICHMENT_ENDPOINT_PROD."
        }
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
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
