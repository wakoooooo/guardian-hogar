import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

// Secretos leídos desde local.properties (no versionado). Ver local.properties.example
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(name: String, default: String = "") =
    "\"" + (localProps.getProperty(name) ?: default) + "\""

android {
    namespace = "cl.inacap.guardianhogar"
    compileSdk = 36

    defaultConfig {
        applicationId = "cl.inacap.guardianhogar"
        minSdk = 24            // Android 7.0 – cubre ~98 % de los dispositivos activos
        targetSdk = 36         // Android 16
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "MQTT_HOST", secret("MQTT_HOST", "broker.hivemq.com"))
        buildConfigField("int", "MQTT_PORT", localProps.getProperty("MQTT_PORT") ?: "8883")
        buildConfigField("String", "MQTT_USER", secret("MQTT_USER"))
        buildConfigField("String", "MQTT_PASS", secret("MQTT_PASS"))
        buildConfigField("String", "HOME_ID", secret("HOME_ID", "gh-demo"))
        buildConfigField("String", "HMAC_KEY", secret("HMAC_KEY", "cambiar"))
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Para la demo se firma con la clave debug; en producción usar un keystore propio
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/INDEX.LIST",
                "META-INF/io.netty.versions.properties"
            )
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.analytics)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)

    implementation(libs.hivemq.mqtt.client)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
}
