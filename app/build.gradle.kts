import com.android.build.api.artifact.SingleArtifact
import java.util.zip.ZipFile
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
}
// Track HEAD as a Gradle input, including when the configuration cache is enabled.
val gitCommit = try {
    providers.exec {
        workingDir(rootDir)
        commandLine("git", "rev-parse", "--verify", "HEAD")
        isIgnoreExitValue = true
    }.standardOutput.asText.get().trim()
} catch (_: GradleException) {
    "" // Git may be unavailable when building from a source archive.
}
val shortCommit = gitCommit.takeIf { it.matches(Regex("[0-9a-f]{40}")) }
    ?.take(8) ?: "—"

// Run/Debug passes the device ABIs. AGP then selects one matching output itself.
val deviceBuild = !providers.gradleProperty("android.injected.build.abi").orNull.isNullOrBlank()
val releaseAbis = listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")

android {
    namespace = "de.jfd.straingauge"
    compileSdk = 35
    defaultConfig {
        applicationId = "de.jfd.straingauge"
        minSdk = 26
        targetSdk = 35
        versionCode = 10
        versionName = "1.4.2"
        buildConfigField("String", "GIT_COMMIT", "\"$shortCommit\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    splits {
        abi {
            isEnable = true
            reset()
            include(*releaseAbis.toTypedArray())
            isUniversalApk = true
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("org.opencv:opencv:4.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}

androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        // Never disable the output AGP selected for a connected device.
        if (deviceBuild) return@onVariants
        // Ordinary debug builds only need the universal APK.
        variant.outputs.filter { it.filters.isNotEmpty() }.forEach { it.enabled.set(false) }
    }
    onVariants(selector().withBuildType("release")) { variant ->
        // A device-targeted Run is not a five-APK distribution build.
        if (deviceBuild) return@onVariants
        val apkFolder = variant.artifacts.get(SingleArtifact.APK)
        val loader = variant.artifacts.getBuiltArtifactsLoader()
        val abis = releaseAbis.toSet()
        val destination = layout.buildDirectory.dir("outputs/nothingbox")
        val collect = tasks.register("collectReleaseApks") {
            group = "build"
            description = "Verify native libraries and collect the five NothingBox APKs."
            inputs.dir(apkFolder)
            inputs.property("abis", abis)
            // Signed and unsigned builds may share this folder. Always refresh this set.
            outputs.upToDateWhen { false }
            doLast {
                val built = checkNotNull(loader.load(apkFolder.get()))
                val outputs = built.elements.associateBy { apk ->
                    apk.filters.singleOrNull()?.identifier ?: "universal"
                }
                check(built.elements.size == abis.size + 1 && outputs.keys == abis + "universal") {
                    "Expected one universal APK and one per ABI, found ${outputs.keys}"
                }
                val copies = outputs.map { (abi, apk) ->
                    val file = File(apk.outputFile)
                    val expected = if (abi == "universal") abis else setOf(abi)
                    ZipFile(file).use { zip ->
                        val native = zip.entries().asSequence().map { it.name }
                            .filter { it.startsWith("lib/") && it.endsWith(".so") }.toSet()
                        check(native.map { it.split('/')[1] }.toSet() == expected) {
                            "Unexpected native architectures in ${file.name}"
                        }
                        for (arch in expected) {
                            for (lib in listOf("libopencv_java4.so", "libc++_shared.so")) {
                                check("lib/$arch/$lib" in native) { "Missing $arch/$lib in ${file.name}" }
                            }
                        }
                    }
                    val suffix = if (file.name.endsWith("-unsigned.apk")) "-unsigned" else ""
                    file to "NothingBox-${apk.versionName}-$abi$suffix.apk"
                }
                val dir = destination.get().asFile
                dir.mkdirs()
                for ((file, name) in copies) {
                    file.copyTo(dir.resolve(name), overwrite = true)
                    logger.lifecycle("{}  {} bytes", name, file.length())
                }
            }
        }
        tasks.matching { it.name == "assembleRelease" }.configureEach { dependsOn(collect) }
    }
}
