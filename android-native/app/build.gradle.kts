plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.android)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
}

android {
  namespace = "com.nivi.app"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.nivi.app"
    minSdk = 26
    targetSdk = 36
    // A release build takes its version from the GitHub release tag (v1.2.3), so the code never needs a version edit.
    // The update check compares this name with the newest release. Builds without a tag stay 1.0.0.
    val tag = System.getenv("NIVI_VERSION").orEmpty().removePrefix("v")
    val parts = Regex("""(\d{1,2})\.(\d{1,2})\.(\d{1,2})""").matchEntire(tag)?.groupValues?.drop(1)?.map(String::toInt)
    if (tag.isNotEmpty() && parts == null) throw GradleException("Release tag must look like v1.2.3 (each part 0 to 99), got: $tag")
    val (major, minor, patch) = parts ?: listOf(1, 0, 0)
    versionCode = major * 10000 + minor * 100 + patch
    versionName = "$major.$minor.$patch"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    buildConfigField("String", "SUPABASE_URL", "\"https://isqvbtclykhixguxtlkd.supabase.co\"")
    // Public ID of the Google "Web" OAuth client that Supabase's Google sign-in uses. It shows in every Google sign-in link.
    buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"336999699956-792d213n7k1mrso876do6v8tf50g0agn.apps.googleusercontent.com\"")
    buildConfigField("String", "SUPABASE_ANON_KEY", "\"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImlzcXZidGNseWtoaXhndXh0bGtkIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODc0NzAxODQsImV4cCI6MjEwMzA0NjE4NH0.qxAoDs4k9V3n7o-4kRHyT3GJbA7yYQ2bbeju3kmMnlM\"")
  }

  // Release signing reads the keystore from environment variables, so no secret is ever in git.
  // Without them the release APK is built unsigned (app-release-unsigned.apk).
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
      // R8 removes unused code and resources. Libraries ship their own keep rules.
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }

  buildFeatures {
    buildConfig = true
    compose = true
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  packaging {
    resources.excludes += listOf("META-INF/*.kotlin_module", "META-INF/INDEX.LIST")
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    freeCompilerArgs.add("-opt-in=kotlin.RequiresOptIn")
  }
}

// The migration test reads the exported Room schemas as test files.
android.sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
  implementation(libs.androidx.core.ktx)
  implementation(libs.pdfbox.android)
  implementation(libs.haze)
  implementation(libs.lucide)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)

  implementation(platform(libs.compose.bom))
  implementation(libs.compose.ui)
  implementation(libs.compose.ui.graphics)
  implementation(libs.compose.ui.tooling.preview)
  implementation(libs.compose.foundation)
  implementation(libs.compose.animation)
  implementation(libs.compose.material3)
  debugImplementation(libs.compose.ui.tooling)

  // Installs the speed profiles Compose ships, also for APKs installed outside the Play Store.
  implementation(libs.androidx.profileinstaller)
  implementation(libs.room.runtime)
  implementation(libs.room.ktx)
  ksp(libs.room.compiler)

  implementation(libs.work.runtime.ktx)
  implementation(libs.androidx.browser)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play)
  implementation(libs.googleid)

  implementation(libs.ktor.client.core)
  implementation(libs.ktor.client.okhttp)
  implementation(libs.ktor.client.content.negotiation)
  implementation(libs.ktor.serialization.kotlinx.json)
  androidTestImplementation(libs.ktor.client.mock)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.datetime)

  testImplementation(libs.junit)
  androidTestImplementation(libs.room.testing)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.junit)
  testImplementation(libs.truth)
  testImplementation(libs.kotlinx.coroutines.test)
}
