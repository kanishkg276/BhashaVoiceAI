plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization") version "1.9.22"
}

android {
    namespace = "com.bhashavoiceai"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.bhashavoiceai"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        create("debug") {
            storeFile(rootProject.file("debug.keystore"))
            storePassword("android")
            keyAlias("androiddebugkey")
            keyPassword("android")
        }
        create("release") {
            storeFile(rootProject.file("release-keystore.jks"))
            storePassword(System.getenv("RELEASE_STORE_PASSWORD") ?: "")
            keyAlias(System.getenv("RELEASE_KEY_ALIAS") ?: "")
            keyPassword(System.getenv("RELEASE_KEY_PASSWORD") ?: "")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1,LGPL3.0}"
        }
    }

    sourceSets {
        main {
            jniLibs.srcDirs("src/main/jniLibs")
            assets.srcDirs("src/main/assets")
        }
    }

    lint {
        disable("MissingTranslation", "ExtraTranslation")
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2023.10.00"))
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.1.2")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")
    implementation("com.google.dagger:hilt-android:2.49")
    kapt("com.google.dagger:hilt-compiler:2.49")

    // Room database for document library
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    implementation("androidx.room:room-rxjava2:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    // Datastore for settings
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Security Crypto for encrypted storage
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Biometric for app lock
    implementation("androidx.biometric:biometric:1.1.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // PDF generation
    implementation("com.itextpdf:itext7-core:7.2.5")

    // Logging
    implementation("androidx.startup:startup-runtime:1.1.1")
}

tasks.named("kaptKotlin") {
    dependsOn(tasks.named("kaptGenerateStubsKotlin"))
}
