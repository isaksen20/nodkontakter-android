import java.util.Properties
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "no.nodkontakter"
    compileSdk = 36
    defaultConfig {
        applicationId = "no.nodkontakter"
        minSdk = 29
        targetSdk = 36
        versionCode = 5
        versionName = "0.5"
    }
    buildFeatures { compose = true; buildConfig = true }
    // Preserve compatibility with installed APKs without putting a private key in Git.
    val compatibilityKey = providers.environmentVariable("NODKONTAKTER_KEYSTORE").orNull?.let(::File)
        ?: File(System.getProperty("user.home"), ".local/share/nodkontakter/signing/compatibility.keystore")
    if (compatibilityKey.isFile) signingConfigs.getByName("debug") {
        storeFile = compatibilityKey
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.datastore:datastore-preferences:1.1.4")
    implementation("com.googlecode.libphonenumber:libphonenumber:9.0.3")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

val verifyStableCore by tasks.registering {
    group = "verification"
    description = "Refuse changes to the audio and platform core established in version 0.3"
    val baseline = rootProject.file("docs/CORE-0.3-SHA256.properties")
    inputs.file(baseline)
    val hashes = Properties().apply { baseline.inputStream().use { load(it) } }
    inputs.files(hashes.stringPropertyNames().map { rootProject.file(it) })
    doLast {
        hashes.stringPropertyNames().forEach { path ->
            val bytes = if (path == "app/src/main/AndroidManifest.xml") {
                // Only the one network permission requested for GitHub updates is allowed.
                rootProject.file(path).readText().replace(
                    "    <uses-permission android:name=\"android.permission.INTERNET\" />\n", ""
                ).toByteArray(Charsets.UTF_8)
            } else rootProject.file(path).readBytes()
            val current = MessageDigest.getInstance("SHA-256")
                .digest(bytes).joinToString("") { "%02x".format(it) }
            check(current == hashes.getProperty(path)) { "Protected 0.3 core changed: $path" }
        }
    }
}
tasks.named("preBuild") { dependsOn(verifyStableCore) }

// A successful APK build must include the regression suite and static Android checks.
tasks.matching { it.name == "assembleDebug" }.configureEach {
    dependsOn("testDebugUnitTest", "lintDebug")
}
tasks.matching { it.name == "assembleRelease" }.configureEach {
    dependsOn("testReleaseUnitTest", "lintRelease")
}
