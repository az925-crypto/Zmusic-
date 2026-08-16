plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

// Firebase: plugin google-services HANYA di-apply kalau google-services.json ADA.
// Plugin ini menggagalkan build kalau di-apply tanpa file itu — jadi JANGAN ditaruh
// di blok plugins{} di atas. CI/debug (tanpa file) tetap build; Firebase jadi inert
// di runtime (lihat AnalyticsManager yang nge-guard FirebaseApp.getApps()).
// File ditaruh user di app/google-services.json (di-generate dari Firebase Console).
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.zaaam.Zmusic"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zaaam.Zmusic"
        minSdk = 26
        targetSdk = 35
        // versionCode WAJIB naik tiap rilis — Android menolak update APK dengan
        // versionCode <= yang terpasang (user terpaksa uninstall = data Room hilang).
        // Konvensi: versionName X.Y.Z -> versionCode XYZ (2.2.1 -> 221)
        versionCode = 226
        versionName = "2.2.6"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // ── Signing release via env (untuk CI) ──────────────────────────────────
    // Hanya aktif kalau env ZMUSIC_KEYSTORE_PATH tersedia (di GitHub Actions,
    // di-set dari Secrets). Build lokal/HP TANPA env ini berperilaku persis
    // seperti sebelumnya: release unsigned.
    val ciKeystorePath: String? = System.getenv("ZMUSIC_KEYSTORE_PATH")
    if (ciKeystorePath != null) {
        signingConfigs {
            create("release") {
                storeFile = file(ciKeystorePath)
                storePassword = System.getenv("ZMUSIC_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ZMUSIC_KEY_ALIAS")
                keyPassword = System.getenv("ZMUSIC_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
        // Generate BuildConfig.VERSION_NAME → dipakai layar About & Settings
        // supaya versi yang tampil selalu ikut versionName (tak lagi hardcode/meleset).
        buildConfig = true
    }

    packaging {
        jniLibs {
            keepDebugSymbols += "**/*.so"
        }
    }
}

// Semua versi dari gradle/libs.versions.toml — JANGAN hardcode versi di sini.
// Versi di toml sudah disamakan dengan versi yang terbukti nge-build (tidak ada upgrade).
dependencies {
    // Core Library Desugaring
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    // AppCompat
    implementation(libs.androidx.appcompat)

    // Media3 (ExoPlayer)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // NewPipeExtractor
    implementation(libs.newpipe.extractor)

    // OkHttp
    implementation(libs.okhttp)

    // Image loader
    implementation(libs.coil.compose)

    // Palette API
    implementation(libs.androidx.palette)

    // Compose BOM (ui/material3/icons tanpa versi — diatur BOM)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Firebase Analytics (versi diatur Firebase BoM). Lihat AnalyticsManager —
    // dependency aman ada walau google-services.json belum dipasang (inert).
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)

    debugImplementation(libs.androidx.ui.tooling)
}
