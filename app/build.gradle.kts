import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.plugin.compose")
 id("com.chaquo.python")
}
android {
 namespace = "com.demonbothosting.mobile"
 compileSdk = 35
 defaultConfig {
  applicationId = "com.demonbothosting.mobile"
  minSdk = 26
  targetSdk = 35
  versionCode = 2
  versionName = "0.2.0"
  // Chaquopy Python 3.13 supports 64-bit Android ABIs only.
  ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
  externalNativeBuild { cmake { cppFlags += listOf("-std=c++17"); arguments += listOf("-DANDROID_STL=c++_shared") } }
 }
 buildTypes {
  debug { versionNameSuffix = "-debug" }
  release { isMinifyEnabled = false; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") }
 }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 buildFeatures { compose = true }
 externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
 sourceSets { getByName("main") { jniLibs.srcDirs("src/main/jniLibs") } }
 packaging { jniLibs { useLegacyPackaging = false } }
}
kotlin {
 compilerOptions {
  jvmTarget.set(JvmTarget.JVM_17)
 }
}
chaquopy { defaultConfig { version = "3.13"; pip { install("discord.py==2.7.1") } } }
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.9.3")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.ui:ui-tooling-preview")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.material:material-icons-extended")
 implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
 implementation("androidx.core:core-ktx:1.15.0")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
 implementation("com.google.android.gms:play-services-ads:25.5.0")
 debugImplementation("androidx.compose.ui:ui-tooling")
}