import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)            // procesador de anotaciones (Hilt, Room)
    alias(libs.plugins.hilt)           // inyección de dependencias
    alias(libs.plugins.google.services) // lee app/google-services.json
    alias(libs.plugins.baselineprofile) // usa el perfil generado por :baselineprofile
}

android {
    namespace = "com.jjas.labpomodoro"
    // 37.1: lo pide Compose 1.13 (BOM 2026.12)
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.jjas.labpomodoro"
        minSdk = 26
        targetSdk = 36
        versionCode = 16
        versionName = "1.12"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // AdMob: en debug, siempre los IDs de prueba oficiales de Google (hacer clic en anuncios
        // reales propios puede suspender la cuenta); los reales solo en release
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
        buildConfigField("String", "AD_BANNER_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
        buildConfigField("String", "AD_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
    }

    // Llave de subida a Play: android/keystore.properties (no se sube a git) con storeFile,
    // storePassword, keyAlias y keyPassword. Sin ese archivo, el release se firma con la llave de
    // debug para poder probarlo en el emulador (Play rechaza esos paquetes)
    val keystoreFile = rootProject.file("keystore.properties")
    val uploadKey = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use(::load) }
    signingConfigs {
        if (!uploadKey.isEmpty) {
            create("upload") {
                storeFile = rootProject.file(uploadKey.getProperty("storeFile"))
                storePassword = uploadKey.getProperty("storePassword")
                keyAlias = uploadKey.getProperty("keyAlias")
                keyPassword = uploadKey.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 encoge y ofusca el código y quita los recursos que no se usan
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
            // AdMob de Lab Pomodoro (no son secretos: van dentro de la app publicada)
            manifestPlaceholders["admobAppId"] = "ca-app-pub-9843969378937419~7427910282"
            buildConfigField("String", "AD_BANNER_ID", "\"ca-app-pub-9843969378937419/8985543694\"")
            buildConfigField("String", "AD_INTERSTITIAL_ID", "\"ca-app-pub-9843969378937419/4586124520\"")
        }
    }
    // AGP 9 compila Kotlin de forma nativa y toma el jvmTarget de aquí
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Inglés por defecto (values/) y español (values-es/). Genera la lista de idiomas para que
    // Android 13+ deje elegir el idioma de la app en sus ajustes; el default va en resources.properties
    androidResources {
        generateLocaleConfig = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Los esquemas exportados de Room sirven a los tests de migración
    sourceSets.getByName("androidTest").assets.directories.add("$projectDir/schemas")
}

ksp {
    // Room exporta el esquema de la BD (útil para migraciones en la Fase 1)
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Instala el Baseline Profile al instalar desde Play (y en pruebas locales)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    // AndroidX base
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose + Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // Lifecycle / ViewModel / Navegación
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    // La navegación trae la 1.7.3, que choca con room-testing (AbstractMethodError); se sube a la estable
    implementation(libs.kotlinx.serialization.core)

    // Fase 5: compras (Pro), anuncios y consentimiento de privacidad para anuncios
    implementation(libs.billing.ktx)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    // Lugares (Pro): ubicación aproximada al iniciar el plan
    implementation(libs.play.services.location)

    // Corrutinas + DataStore
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.datastore.preferences)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.analytics)

    // Google Sign-In (Credential Manager)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)

    // Enlace con la app del reloj (Wear OS)
    implementation(libs.play.services.wearable)

    // Tests
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // org.json viene en Android; en los tests de JVM hace falta la implementación real
    testImplementation(libs.org.json)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

// Variantes que crea el plugin de Baseline Profile a partir de release (nonMinifiedRelease para
// generar el perfil, benchmarkRelease para medir): firmadas con la clave de depuración (se instalan
// encima de debug sin borrar datos) y con los anuncios de prueba, porque corren en un emulador y
// nunca deben pedir anuncios reales
androidComponents {
    onVariants(selector().all()) { variant ->
        val type = variant.buildType ?: return@onVariants
        if (type.startsWith("nonMinified") || type.startsWith("benchmark")) {
            variant.signingConfig.setConfig(android.signingConfigs.getByName("debug"))
            variant.manifestPlaceholders.put("admobAppId", "ca-app-pub-3940256099942544~3347511713")
            variant.buildConfigFields?.put("AD_BANNER_ID", com.android.build.api.variant.BuildConfigField("String", "\"ca-app-pub-3940256099942544/9214589741\"", null))
            variant.buildConfigFields?.put("AD_INTERSTITIAL_ID", com.android.build.api.variant.BuildConfigField("String", "\"ca-app-pub-3940256099942544/1033173712\"", null))
        }
    }
}

// Reportes de estabilidad de Compose (qué se puede saltar al recomponer), solo si se piden:
// ./gradlew :app:assembleBenchmarkRelease -PcomposeReports=true
composeCompiler {
    if (project.findProperty("composeReports") == "true") {
        reportsDestination = layout.buildDirectory.dir("compose_reports")
        metricsDestination = layout.buildDirectory.dir("compose_reports")
    }
}
