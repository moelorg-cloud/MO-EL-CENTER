plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.moelorg.center"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.moelorg.center"
        minSdk = 26
        targetSdk = 35
        versionCode = 11
        versionName = "1.0.1"
        // Universal APK: include every ABI supplied by the dependencies.
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    packaging { jniLibs { useLegacyPackaging = true } }
}
dependencies {
    // GeckoView's unsuffixed artifact is the multi-ABI distribution.
    implementation("org.mozilla.geckoview:geckoview:152.0.20260617213557")
    implementation("com.wireguard.android:tunnel:1.0.20260102")
    // sing-box libbox core; service lifecycle integration is being added in this branch.
    implementation("com.github.singbox-android:libbox:1.14.0")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
}
