plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val supabaseProjectUrl = providers.gradleProperty("MMBAZAAR_SUPABASE_URL")
    .orElse(providers.environmentVariable("MMBAZAAR_SUPABASE_URL"))
    .getOrElse("https://bxffcrmelmrtircrmipp.supabase.co")
val supabasePublishableKey = providers.gradleProperty("MMBAZAAR_SUPABASE_PUBLISHABLE_KEY")
    .orElse(providers.environmentVariable("MMBAZAAR_SUPABASE_PUBLISHABLE_KEY"))
    .getOrElse("sb_publishable_E6FplUTsFTU367R1LfTVuw_ntugc_yu")

fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.mmbazaar.admin"
    compileSdk = 36

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.mmbazaar.admin"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "SUPABASE_PROJECT_URL", buildConfigString(supabaseProjectUrl))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", buildConfigString(supabasePublishableKey))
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
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}


dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.exifinterface:exifinterface:1.4.1")
    implementation("androidx.biometric:biometric:1.1.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
