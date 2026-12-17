plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.android)
}

android {
  namespace = "com.nivi.capture"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.nivi.capture"
    minSdk = 26
    targetSdk = 36
    // Raised by hand only when the helper changes. It does not follow the release tag,
    // so people reinstall the helper only when it really changed.
    versionCode = 1
    versionName = "1.0.0"
  }

  // Same key as Nivi, from the same environment variables. Nivi can read the helper's messages
  // only when both apps carry the same signature. Locally both use the machine's debug key.
  val keystore = System.getenv("NIVI_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
  signingConfigs {
    if (keystore != null) create("release") {
      storeFile = keystore
      storePassword = System.getenv("NIVI_KEYSTORE_PASSWORD")
      keyAlias = System.getenv("NIVI_KEY_ALIAS")
      keyPassword = System.getenv("NIVI_KEY_PASSWORD")
    }
  }

  buildTypes {
    release {
      if (keystore != null) signingConfig = signingConfigs.getByName("release")
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }

  buildFeatures { buildConfig = true }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
}

kotlin {
  compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
  testImplementation(libs.junit)
  testImplementation(libs.truth)
}
