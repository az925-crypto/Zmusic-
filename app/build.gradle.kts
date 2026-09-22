import com.github.megatronking.stringfog.plugin.StringFogExtension

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
    id("stringfog")
}

// StringFog via buildscript classpath (mavenCentral 5.2.0) — bukan via portal
apply(plugin = "stringfog")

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
        // 228 (2.2.8) CACAT: force close saat startup (Hilt ViewModel di-strip R8).
        // Naik ke 229 agar user yang telanjur pasang 228 bisa update tanpa uninstall.
        versionCode = 229
        versionName = "2.2.9"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // ── Signing release via env (untuk CI) ──────────────────────────────────
    // Hanya aktif kalau env ZMUSIC_KEYSTORE_PATH tersedia (di GitHub Actions,
    // di-set dari Secrets). Build lokal/HP TANPA env ini berperilaku persis
    // seperti sebelumnya: release unsigned.
    val ciKeystorePath: String? = System.getenv("ZMUSIC_KEYSTORE_PATH")
    if (!ciKeystorePath.isNullOrBlank()) {
        // Fail-fast dengan pesan jelas kalau env pendamping belum di-set
        // (sebelumnya NPE kriptik saat signing dieksekusi).
        fun signingEnv(name: String): String {
            val v = System.getenv(name)
            if (v.isNullOrBlank()) error("$name belum di-set padahal ZMUSIC_KEYSTORE_PATH ada")
            return v
        }
        signingConfigs {
            create("release") {
                storeFile = file(ciKeystorePath)
                storePassword = signingEnv("ZMUSIC_KEYSTORE_PASSWORD")
                keyAlias = signingEnv("ZMUSIC_KEY_ALIAS")
                keyPassword = signingEnv("ZMUSIC_KEY_PASSWORD")
            }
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

// ── StringFog — encrypt string di package app ──────────────────────────
// Mode xor ringan, hanya fog com.zaaam.Zmusic.* agar lib tidak kena refleksi.
configure<StringFogExtension> {
    implementation = "com.github.megatronking.stringfog.xor.StringFogImpl"
    enable = true
    fogPackages = arrayOf("com.zaaam.Zmusic")
}

// Semua versi dari gradle/libs.versions.toml — JANGAN hardcode versi di sini.
// Versi di toml sudah disamakan dengan versi yang TERBUKTI nge-build (tidak ada upgrade).
// Pengecualian: StringFog plugin+runtime versinya juga dicatat di root build.gradle.kts
// (blok buildscript tak bisa baca version catalog) — jaga keduanya tetap sama.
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

    // Liquid Glass — backdrop blur asli (Haze 1.0.2, API v1: rememberHazeState/hazeSource/hazeEffect;
    // 1.0.2 dipilih karena toolchain-nya pas dengan project: Kotlin 2.0.21, AGP 8.7.x, Compose 1.7.x,
    // compileSdk 35. Haze 1.7.x butuh compileSdk 37 → checkDebugAarMetadata gagal.)
    implementation(libs.haze)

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

    // StringFog xor runtime — wajib untuk decrypt di release
    implementation(libs.stringfog.xor)

    debugImplementation(libs.androidx.ui.tooling)
}
