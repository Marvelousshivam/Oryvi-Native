import java.util.Random
import java.util.concurrent.TimeUnit
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "space.oryvi.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "space.oryvi.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 7
        versionName = "2.0.0-beta5"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        // Shared test key, so each new test build installs over the last one without wiping data.
        getByName("debug") {
            storeFile = file("debug.jks"); storePassword = "android"; keyAlias = "debug"; keyPassword = "android"
        }
        // The real key lives outside this folder. tools/Make Beta.bat passes it in and never writes the password down.
        System.getenv("ORYVI_KEY_FILE")?.let { path ->
            create("release") {
                storeFile = file(path); storePassword = System.getenv("ORYVI_KEY_PASSWORD")
                keyAlias = "oryvi"; keyPassword = System.getenv("ORYVI_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        // A separate copy for automated phone tests, so they never touch what's in the debug app.
        create("uitest") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".uitest"
            matchingFallbacks += "debug"
        }
        release {
            signingConfig = signingConfigs.findByName("release")   // Without the key, the build works but can't be installed.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    testBuildType = "uitest"
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true; buildConfig = true }
    // Google's encrypted dependency list isn't needed in an app that promises no surprises.
    dependenciesInfo { includeInApk = false; includeInBundle = false }
}
kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.fragment:fragment-ktx:1.8.8")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.core:core-ktx:1.16.0")
    // Reads steps, sleep, heart rate and temperature that other apps keep on this phone. Only if the person connects it.
    implementation("androidx.health.connect:connect-client:1.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    androidTestImplementation(platform("androidx.compose:compose-bom:2025.06.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.health.connect:connect-testing:1.0.0-alpha03")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test:core-ktx:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    // Older versions crash on Android 16 and later.
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}

// If the file .sync/install exists on this laptop, every debug build is also installed on the connected phone.
if (rootProject.file(".sync/install").exists()) {
    tasks.matching { it.name == "assembleDebug" }.configureEach { finalizedBy("installDebug") }
    // A phone that's asleep or away isn't a broken build. The next build installs it instead.
    val adb = androidComponents.sdkComponents.adb
    tasks.matching { it.name == "installDebug" }.configureEach {
        onlyIf("a phone is connected") {
            val list = ProcessBuilder(adb.get().asFile.path, "devices").redirectErrorStream(true).start().inputStream.bufferedReader().readText()
            list.lines().any { it.trim().endsWith("\tdevice") }
        }
    }
}

// If .sync/pictures exists, the next build also walks a separate copy of the app through every screen and saves pictures.
if (rootProject.file(".sync/pictures").exists()) {
    // Written inside that file, a list of tests runs instead of all of them.
    android.defaultConfig.testInstrumentationRunnerArguments["class"] = rootProject.file(".sync/pictures").readText().trim().ifEmpty { "space.oryvi.app.AppTest,space.oryvi.app.HealthTest,space.oryvi.app.SmoothTest" }
    tasks.matching { it.name == "assembleUitestAndroidTest" }.configureEach { finalizedBy("connectedUitestAndroidTest") }
}

// A phone test that got stuck keeps its log open on the laptop, and then no new test can start. Closing the test copy of the app ends it.
val endStuckTest = tasks.register("endStuckTest") {
    val adb = androidComponents.sdkComponents.adb
    val results = layout.buildDirectory.dir("outputs/androidTest-results/connected")
    doLast {
        val locks = results.get().asFile.walk().filter { it.name.endsWith(".lck") }.toList()
        if (locks.any { !it.delete() }) {
            ProcessBuilder(adb.get().asFile.path, "shell", "am", "force-stop", "space.oryvi.app.uitest").redirectErrorStream(true).start().waitFor(20, TimeUnit.SECONDS)
            for (i in 1..60) { if (locks.all { !it.exists() || it.delete() }) break; Thread.sleep(1000) }
        }
    }
}
tasks.matching { it.name == "connectedUitestAndroidTest" }.configureEach { dependsOn(endStuckTest) }

// Real cycles for the phone tests. The study data can't be shared, so this only does something on a laptop that has the file.
// Three women, chosen by the seed, travel to the test copy of the app as "age x length.flow_length.flow".
val realCycles = rootProject.file("research/real/cycles.csv")
if (realCycles.exists()) {
    val seed = providers.gradleProperty("android.testInstrumentationRunnerArguments.seed").orNull?.toLongOrNull() ?: System.currentTimeMillis()
    val women = realCycles.readLines().drop(1).map { it.split(",") }.filter { it.size >= 9 }.groupBy { it[0] }.values.filter { it.size >= 3 }
    android.defaultConfig.testInstrumentationRunnerArguments["real"] = women.shuffled(Random(seed)).take(3).joinToString("-") { rows ->
        rows[0][2].take(2) + "x" + rows.sortedBy { it[3].toInt() }.joinToString("_") { r -> r[4] + "." + r[8].filter { it in '1'..'3' }.ifEmpty { "2" } }
    }
}

// If .sync/people-only exists, phone tests skip the walk through every screen and spend their time on people: real cycles and random taps.
// Written inside that file, a list of tests runs instead, to check one new thing quickly.
if (rootProject.file(".sync/people-only").exists() && !rootProject.file(".sync/pictures").exists()) {
    android.defaultConfig.testInstrumentationRunnerArguments["class"] = rootProject.file(".sync/people-only").readText().trim().ifEmpty { "space.oryvi.app.ExploreTest" }
}
