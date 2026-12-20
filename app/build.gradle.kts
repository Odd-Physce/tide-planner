import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Properties
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.room)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun requireLocalProp(key: String): String {
    val value = (localProps.getProperty(key) ?: System.getenv(key) ?: "").trim()
    if (value.isEmpty() || value.startsWith("your-") || value.contains("your_key_here")) {
        throw GradleException(
            "Missing required config '$key' in local.properties. " +
                "Copy local.properties.example to local.properties and set $key."
        )
    }
    if (key == "SUPABASE_PUBLISHABLE_KEY" && value.contains("service_role", ignoreCase = true)) {
        throw GradleException("SECURITY ERROR: Never put a Supabase service_role key in the Android app!")
    }
    return value
}

val supabaseUrl = requireLocalProp("SUPABASE_URL")
val supabasePublishableKey = requireLocalProp("SUPABASE_PUBLISHABLE_KEY")
val googleWebClientId = requireLocalProp("GOOGLE_WEB_CLIENT_ID")

android {
    namespace = "com.tide.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tide.app"
        minSdk = 35
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"$supabasePublishableKey\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
        managedDevices {
            allDevices {
                create<com.android.build.api.dsl.ManagedVirtualDevice>("pixel8GestureApi35") {
                    device = "Pixel 8"
                    apiLevel = 35
                    systemImageSource = "aosp-atd"
                }
                create<com.android.build.api.dsl.ManagedVirtualDevice>("smallPhone360Api35") {
                    device = "Small Phone"
                    apiLevel = 35
                    systemImageSource = "aosp-atd"
                }
                create<com.android.build.api.dsl.ManagedVirtualDevice>("pixelFoldApi35") {
                    device = "Pixel Fold"
                    apiLevel = 35
                    systemImageSource = "aosp-atd"
                }
                create<com.android.build.api.dsl.ManagedVirtualDevice>("pixelTabletApi35") {
                    device = "Pixel Tablet"
                    apiLevel = 35
                    systemImageSource = "aosp-atd"
                }
            }
            groups {
                create("tideMatrix") {
                    targetDevices.add(allDevices["pixel8GestureApi35"])
                    targetDevices.add(allDevices["smallPhone360Api35"])
                    targetDevices.add(allDevices["pixelFoldApi35"])
                    targetDevices.add(allDevices["pixelTabletApi35"])
                }
            }
        }
    }

    room {
        schemaDirectory("$projectDir/schemas")
    }

    sourceSets {
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    jvmToolchain(21)
}

tasks.register("verify16KbPageAlignment") {
    group = "verification"
    description = "Checks ELF LOAD segment alignment of all native libraries in app-debug.apk for 16 KB page size support."
    dependsOn("assembleDebug")
    doLast {
        val apkFile = layout.buildDirectory.file("outputs/apk/debug/app-debug.apk").get().asFile
        if (!apkFile.exists()) error("APK not found at ${apkFile.absolutePath}")
        val misalignments = mutableListOf<String>()
        ZipFile(apkFile).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (!entry.name.endsWith(".so") || !entry.name.startsWith("lib/")) continue
                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                if (bytes.size >= 64 && bytes[0] == 0x7F.toByte() && bytes[1] == 'E'.code.toByte() &&
                    bytes[2] == 'L'.code.toByte() && bytes[3] == 'F'.code.toByte()
                ) {
                    val is64 = bytes[4].toInt() == 2
                    val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                    val ePhoff = if (is64) buf.getLong(32).toInt() else buf.getInt(28)
                    val ePhentsize = buf.getShort(if (is64) 54 else 42).toInt() and 0xFFFF
                    val ePhnum = buf.getShort(if (is64) 56 else 44).toInt() and 0xFFFF
                    for (i in 0 until ePhnum) {
                        val off = ePhoff + i * ePhentsize
                        if (off + ePhentsize > bytes.size) break
                        val pType = buf.getInt(off)
                        if (pType == 1) {
                            val pAlign = if (is64) buf.getLong(off + 48) else (buf.getInt(off + 28).toLong() and 0xFFFFFFFFL)
                            if (pAlign < 16384L && entry.name.contains("arm64-v8a")) {
                                misalignments += "${entry.name}: PT_LOAD p_align=$pAlign (< 16384)"
                            }
                        }
                    }
                }
            }
        }
        if (misalignments.isNotEmpty()) {
            error("16 KB page-size alignment check failed:\n" + misalignments.joinToString("\n"))
        } else {
            logger.lifecycle("16 KB page-size alignment check passed for all arm64-v8a native libraries.")
        }
    }
}

dependencies {
    implementation(project(":parser"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.window)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    // Glance Widgets
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    // Coroutines & Serialization
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.gson)

    // Optional Supabase + Google Credential Manager (no Firebase, no play-services-auth)
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)

    // Coil 3 (avatar caching)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Unit Tests
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)

    // Instrumentation Tests
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.truth)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
