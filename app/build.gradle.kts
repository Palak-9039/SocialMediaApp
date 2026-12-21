import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services")
    id("kotlin-kapt") // Required for Hilt code generation
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.example.finalproject"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.finalproject"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"


        // Read properties file
        val properties = Properties()
        val propertiesFile = project.rootProject.file("local.properties")
        if (propertiesFile.exists()) {
            properties.load(propertiesFile.inputStream())
        }

        // Expose them to your Kotlin code
        buildConfigField(
            "String",
            "CLOUDINARY_API_KEY",
            "\"${properties.getProperty("CLOUDINARY_API_KEY")}\""
        )
        buildConfigField(
            "String",
            "CLOUDINARY_API_SECRET",
            "\"${properties.getProperty("CLOUDINARY_API_SECRET")}\""
        )
        buildConfigField(
            "String",
            "CLOUDINARY_CLOUD_NAME",
            "\"${properties.getProperty("CLOUDINARY_CLOUD_NAME")}\""
        )
        buildConfigField(
            "String",
            "CLOUDINARY_UPLOAD_PRESET",
            "\"${properties.getProperty("CLOUDINARY_UPLOAD_PRESET")}\""
        )
        buildConfigField(
            "String",
            "ONESIGNAL_APP_ID",
            "\"${properties.getProperty("ONESIGNAL_APP_ID")}\""
        )
        buildConfigField(
            "String",
            "ONESIGNAL_REST_API_KEY",
            "\"${properties.getProperty("ONESIGNAL_REST_API_KEY")}\""
        )
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.firebase.auth.ktx)
    implementation(libs.firebase.database.ktx)
    implementation(libs.firebase.firestore.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    implementation("androidx.navigation:navigation-compose:2.7.5")

    // firebase dependencies
    implementation("com.google.firebase:firebase-messaging-ktx:23.3.1")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation(platform("com.google.firebase:firebase-firestore"))
    implementation(platform("com.google.firebase:firebase-auth"))
    implementation(platform("com.google.firebase:firebase-storage"))
    implementation(platform("com.google.firebase:firebase-database"))

    // compose dependencies
    implementation("androidx.compose.runtime:runtime-livedata:1.7.6")
    implementation("androidx.compose.material:material-icons-extended:1.5.0")
    implementation(platform("androidx.compose:compose-bom:2025.05.00"))


    // retrofit for networking
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.10.0")

    // coil dependencies
    implementation("io.coil-kt.coil3:coil-compose:3.0.4")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.0.4")

    // Accompanist refresher
    implementation("com.google.accompanist:accompanist-swiperefresh:0.31.6-rc")

    // Onesignal dependencies
    implementation("com.onesignal:OneSignal:4.8.6")


    // Accompanist Pager
    implementation("com.google.accompanist:accompanist-pager:0.33.2-alpha")
    implementation("com.google.accompanist:accompanist-pager-indicators:0.33.2-alpha")


    // Dagger Hilt Core
    implementation("com.google.dagger:hilt-android:2.51.1")
    kapt("com.google.dagger:hilt-android-compiler:2.51.1")

    // Hilt for Jetpack Compose Navigation
    // This is CRITICAL for using hiltViewModel() in screens
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // Lifecycle (for ViewModel support)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
}