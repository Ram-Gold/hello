import java.util.Properties
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

val releaseKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
    ?: keystoreProperties.getProperty("storeFile")
val releaseKeystorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
    ?: keystoreProperties.getProperty("storePassword")
val releaseKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
    ?: keystoreProperties.getProperty("keyAlias")
val releaseKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")
    ?: keystoreProperties.getProperty("keyPassword")
val releaseKeystoreFile = releaseKeystorePath?.let { path ->
    val candidate = File(path)
    if (candidate.isAbsolute) candidate else rootProject.file(path)
}
val hasReleaseSigning = releaseKeystoreFile != null &&
    releaseKeystoreFile.exists() &&
    !releaseKeystorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

if (System.getenv("REQUIRE_RELEASE_SIGNING") == "true" && !hasReleaseSigning) {
    throw GradleException("Release signing credentials are required when REQUIRE_RELEASE_SIGNING=true.")
}

android {
    namespace = "com.example.hello"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.ramgold.hello"
        minSdk = 24
        targetSdk = 37
        versionCode = providers.gradleProperty("versionCode").map { it.toInt() }.orElse(1).get()
        versionName = providers.gradleProperty("versionName").orElse("0.1.0-alpha.1").get()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests {
            isReturnDefaultValues = true
        }
    }
    lint {
        checkTestSources = false
        checkDependencies = false
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_compiler_config.conf"))
}

val sqliteJniJars: Configuration = configurations.create("sqliteJniJars")

dependencies {
    sqliteJniJars(libs.androidx.sqlite.bundled.jvm)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.sqlite.bundled)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.work.runtime.ktx)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.sqlite.bundled)
    testImplementation(libs.androidx.sqlite.bundled.jvm)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.junit)
    testImplementation(libs.androidx.work.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

val extractSqliteJni = tasks.register("extractSqliteJni") {
    val jniDir = layout.buildDirectory.dir("jniLibs")
    val jniFiles = sqliteJniJars.incoming.files
    inputs.files(jniFiles)
    outputs.dir(jniDir)
    doLast {
        val outDir = jniDir.get().asFile
        outDir.mkdirs()
        val jar = jniFiles.firstOrNull { it.name.contains("sqlite-bundled-jvm") }
        if (jar != null) {
            ZipFile(jar).use { zip ->
                val entry = zip.getEntry("natives/linux_x64/libsqliteJni.so")
                if (entry != null) {
                    zip.getInputStream(entry).use { input ->
                        File(outDir, "libsqliteJni.so").outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        }
    }
}

tasks.withType<Test>().configureEach {
    dependsOn(extractSqliteJni)
    val jniDir = layout.buildDirectory.dir("jniLibs").get().asFile
    systemProperty("java.library.path", "${jniDir.absolutePath}:${System.getProperty("java.library.path")}")
}

tasks.register<Exec>("measureTabSwitchingPerformance") {
    group = "verification"
    description = "Measures bottom-navigation tab switching frame timing and jank metrics on connected physical device"
    commandLine("python3", "${rootDir}/scripts/measure_tab_switching_performance.py")
}
