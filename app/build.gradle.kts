import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties =
  Properties().apply {
    if (keystorePropertiesFile.exists()) keystorePropertiesFile.inputStream().use { load(it) }
  }
val hasSigningConfig = keystoreProperties.getProperty("storeFile") != null

// Release imza guard'ı: keystore yokken release sessizce imzasız çıkmasın.
// Debug build'leri etkilemez. CI/test için kaçış: -PallowUnsignedRelease=true
val allowUnsignedRelease =
  providers.gradleProperty("allowUnsignedRelease").map { it.equals("true", ignoreCase = true) }.orElse(false).get()
if (!hasSigningConfig && !allowUnsignedRelease) {
  val unsignedReleaseMessage =
    "Release build imzalanamıyor: keystore.properties bulunamadı veya storeFile eksik. " +
      "Yayın için proje köküne keystore.properties koyun " +
      "(storeFile, storePassword, keyAlias, keyPassword). " +
      "Yalnızca CI/test amaçlı imzasız release derlemek için -PallowUnsignedRelease=true ekleyin; " +
      "imzasız APK/AAB yayınlanamaz ve cihaza kurulamaz."
  val requestedTasks = gradle.startParameter.taskNames.map { it.substringAfterLast(':').lowercase() }
  val releasePackagingRequested =
    requestedTasks.any { name ->
      name in setOf("assemble", "bundle", "build") ||
        Regex("^(assemble|bundle|package|sign).*release.*$").matches(name)
    }
  if (releasePackagingRequested) throw GradleException(unsignedReleaseMessage)
  // Kısaltılmış task adları (örn. aR) için task graph üzerinden de yakala.
  gradle.taskGraph.whenReady {
    val packagingTasks =
      setOf("assembleRelease", "bundleRelease", "packageRelease", "packageReleaseBundle", "signReleaseBundle")
    if (allTasks.any { it.name in packagingTasks }) throw GradleException(unsignedReleaseMessage)
  }
}

android {
  namespace = "com.kutamerikano.app"
  compileSdk = 37
  defaultConfig {
    applicationId = "com.kutamerikano.app"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0.0"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    if (hasSigningConfig) {
      create("release") {
        storeFile = file(keystoreProperties.getProperty("storeFile"))
        storePassword = keystoreProperties.getProperty("storePassword")
        keyAlias = keystoreProperties.getProperty("keyAlias")
        keyPassword = keystoreProperties.getProperty("keyPassword")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (hasSigningConfig) signingConfig = signingConfigs.getByName("release")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

// Room şema geçmişi repoda tutulur (migration testleri/inceleme için).
ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.material3)
  // Tooling (yalnızca debug; @Preview'lar src/debug altında)
  debugImplementation(libs.androidx.compose.ui.tooling)
  debugImplementation(libs.androidx.compose.ui.tooling.preview)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  // BackupManager ayrıştırma testleri: android.jar'daki org.json stub'ı
  // çalışmadığı için gerçek org.json yalnız test classpath'ine girer.
  testImplementation(libs.org.json)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Database & preferences
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)
  implementation(libs.androidx.datastore.preferences)

  // Icons
  implementation(libs.androidx.compose.material.icons.extended)
}
