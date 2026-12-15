plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

fun prop(name: String) = providers.gradleProperty(name).orNull?.takeIf { it.isNotBlank() }
fun baseUrl(url: String) = "\"${url.trimEnd('/')}/\""

// API: -Pteajudo.apiUrl=... (debug) e -Pteajudo.releaseApiUrl=https://.../v1/ (release, obrigatório).
val debugUrl = prop("teajudo.apiUrl") ?: "http://127.0.0.1:8001/v1/"
val releaseUrl = prop("teajudo.releaseApiUrl").orEmpty()
// Assinatura de release (em ~/.gradle/gradle.properties, nunca no repositório):
// teajudo.keystore=/caminho/release.jks, teajudo.keystorePassword, teajudo.keyAlias, teajudo.keyPassword
val keystore = prop("teajudo.keystore")

android {
    namespace = "app.teajudo"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.teajudo"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        resourceConfigurations += listOf("pt")
    }

    signingConfigs {
        if (keystore != null) create("release") {
            storeFile = file(keystore)
            storePassword = requireNotNull(prop("teajudo.keystorePassword")) { "Falta teajudo.keystorePassword" }
            keyAlias = requireNotNull(prop("teajudo.keyAlias")) { "Falta teajudo.keyAlias" }
            keyPassword = requireNotNull(prop("teajudo.keyPassword")) { "Falta teajudo.keyPassword" }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_URL", baseUrl(debugUrl))
        }
        release {
            buildConfigField("String", "API_URL", baseUrl(releaseUrl))
            isMinifyEnabled = true
            isShrinkResources = true
            // shortcut: sem keystore configurado assina com a chave de debug (só para testar); a loja exige o próprio.
            signingConfig = signingConfigs.getByName(if (keystore != null) "release" else "debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

// Verificado só quando se constrói release, para não atrapalhar os builds de debug.
tasks.configureEach {
    if (name == "preReleaseBuild") {
        val url = releaseUrl
        doFirst { require(url.startsWith("https://")) { "Defina -Pteajudo.releaseApiUrl com um endereço https" } }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.navigation.compose)
    implementation(libs.osmdroid)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.serialization.json)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.coroutines.test)
}
