plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Assinatura da release: no GitHub Actions vem dos secrets (ver .github/workflows/release.yml).
val chaveArquivo = System.getenv("FAZTUDO_KEYSTORE")
val chaveSenha = System.getenv("FAZTUDO_KEYSTORE_SENHA")
val chaveAlias = System.getenv("FAZTUDO_KEY_ALIAS")
val chaveAliasSenha = System.getenv("FAZTUDO_KEY_SENHA")

android {
    namespace = "io.github.andrexagris.faztudo"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "io.github.andrexagris.faztudo"
        minSdk = 26
        targetSdk = 37
        versionCode = 6
        versionName = "0.4.0"
    }

    signingConfigs {
        if (chaveArquivo != null) {
            create("release") {
                storeFile = file(chaveArquivo)
                storePassword = chaveSenha
                keyAlias = chaveAlias
                keyPassword = chaveAliasSenha
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (chaveArquivo != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // Testes de banco e de tela sem emulador (Robolectric): precisam dos recursos do app.
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "768m"
            // ./gradlew testDebugUnitTest --tests '*FotosTest' -Pfotos=/pasta grava uma imagem de cada tela.
            val fotos = (project.findProperty("fotos") as String?).orEmpty()
            it.inputs.property("fotos", fotos)
            it.systemProperty("fotos", fotos)
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            if (fotos.isNotEmpty()) it.systemProperty("roborazzi.test.record", "true")
        }
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

kotlin { jvmToolchain(17) }

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":opendesign"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.serialization.json)
    // Só o gerador de QR Code (cobrança Pix) entra no APK; o leitor é usado nos testes.
    implementation(libs.zxing.core)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
