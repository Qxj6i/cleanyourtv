import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val signingValues = listOf(
    System.getenv("HAIER_ONE_KEYSTORE_BASE64"),
    System.getenv("HAIER_ONE_STORE_PASSWORD"),
    System.getenv("HAIER_ONE_KEY_ALIAS"),
    System.getenv("HAIER_ONE_KEY_PASSWORD")
)
val hasAnySigningValue = signingValues.any { !it.isNullOrBlank() }
val hasAllSigningValues = signingValues.all { !it.isNullOrBlank() }
if (hasAnySigningValue && !hasAllSigningValues) {
    throw GradleException("All four HAIER_ONE signing secrets are required together.")
}
val persistentKeystore = layout.buildDirectory.file("haier-one-release.p12")
if (hasAllSigningValues) {
    val encoded = signingValues[0]!!.filter { it.isLetterOrDigit() || it in "+/=" }
    persistentKeystore.get().asFile.apply {
        parentFile.mkdirs()
        writeBytes(Base64.getDecoder().decode(encoded))
    }
}

android {
    namespace = "com.gathin.tvhome"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gathin.tvhome"
        minSdk = 26
        targetSdk = 34
        versionCode = 200
        versionName = "2.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasAllSigningValues) {
            create("haierOne") {
                storeFile = persistentKeystore.get().asFile
                storeType = "PKCS12"
                storePassword = signingValues[1]
                keyAlias = signingValues[2]
                keyPassword = signingValues[3]
            }
        }
    }

    buildTypes {
        getByName("debug") { }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasAllSigningValues) signingConfigs.getByName("haierOne")
                else signingConfigs.getByName("debug")
        }
    }

    buildFeatures { compose = true }
    composeOptions { }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isIncludeAndroidResources = true }
    lint {
        abortOnError = false
        // Work around an upstream Lifecycle lint detector crash with this Kotlin/UAST version.
        disable += "NullSafeMutableLiveData"
    }
    packaging {
        resources.excludes += setOf(
            "META-INF/AL2.0", "META-INF/LGPL2.1",
            "META-INF/*.version", "META-INF/*.kotlin_module"
        )
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.tv:tv-material:1.0.0")
    implementation("androidx.tv:tv-foundation:1.0.0")
    implementation("com.google.zxing:core:3.5.3")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:core:1.6.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
