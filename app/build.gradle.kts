plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

android {
    namespace = "com.example.ev2pabloacuna_vicentegallardo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.ev2pabloacuna_vicentegallardo"
        minSdk = 24
        targetSdk = 37
        versionCode = 3
        versionName = "3.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // ---- URLs de los servicios que consume la app (quedan en la clase BuildConfig) ----
        // 10.0.2.2 es "localhost del computador" visto desde el emulador de Android.
        // En un teléfono físico: cambiar a 127.0.0.1 y ejecutar "adb reverse" (ver README).
        buildConfigField("String", "API_SOLICITUDES_URL", "\"http://127.0.0.1:8081/\"")
        buildConfigField("String", "API_USUARIOS_URL", "\"http://127.0.0.1:8082/\"")
        // API externa (pública): indicadores económicos de Chile
        buildConfigField("String", "API_INDICADORES_URL", "\"https://mindicador.cl/\"")
    }

    // ---- Firma digital del APK release (ver docs/APK_FIRMADO.md) ----
    signingConfigs {
        create("release") {
            storeFile = file("keystore/solicitudes-release.jks")
            storePassword = "duoc2026"
            keyAlias = "solicitudes"
            keyPassword = "duoc2026"
        }
    }

    buildTypes {
        debug {
            // Activa la medición de cobertura de las pruebas unitarias (JaCoCo)
            enableUnitTestCoverage = true
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            // Si una prueba toca sin querer una clase de Android, devuelve valores por defecto en vez de fallar
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation("androidx.navigation:navigation-compose:2.8.5")
    // Versión fijada (última publicada) para no depender de que el BOM de Compose la incluya.
    implementation("androidx.compose.material:material-icons-extended:1.7.8")

    // ---- Red: Retrofit (cliente REST) + Gson (JSON) + OkHttp (logs de las peticiones) ----
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // ---- Recurso nativo 3: ubicación GPS (FusedLocationProviderClient de Google Play Services) ----
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // ---- Pruebas unitarias: JUnit 4 + MockK (mocks) + coroutines-test ----
    testImplementation(libs.junit)
    testImplementation("io.mockk:mockk:1.13.12")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// =====================================================================================
//  Reporte de cobertura (JaCoCo)
//  Ejecutar:  .\gradlew.bat :app:jacocoTestReport
//  Reporte:   app/build/reports/jacoco/jacocoTestReport/html/index.html
//
//  Se mide la LÓGICA de la app (ViewModels, Repositories, validadores, mappers, formato).
//  Se excluye lo que no es lógica: pantallas Compose, tema, navegación, código generado
//  (Room, BuildConfig), configuración de dependencias, clases de datos sin comportamiento
//  (DTO, modelos, UiState) y los helpers de hardware (cámara/notificaciones).
// =====================================================================================
jacoco {
    toolVersion = "0.8.14"   // 0.8.14 es la primera que soporta Java 25 (la JVM que usa Gradle en este proyecto)
}

val exclusionesCobertura = listOf(
    "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
    "**/*Test*.*", "android/**/*.*",
    "**/*_Impl*.*",                              // código generado por Room
    "**/*Screen*.*", "**/ComposableSingletons*.*", // pantallas Compose
    "**/ui/components/**", "**/ui/theme/**", "**/ui/navigation/**",
    "**/MainActivity*.*", "**/SolicitudesApp*.*", "**/di/**", "**/FabricaViewModel*.*",
    "**/RetrofitClient*.*", "**/AppDatabase*.*",
    "**/nativo/**",                              // cámara, notificaciones y GPS (hardware)
    "**/dto/**", "**/domain/model/**", "**/*UiState*.*" // clases de datos sin lógica
)

tasks.register<org.gradle.testing.jacoco.tasks.JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Genera el reporte de cobertura de las pruebas unitarias (debug)."
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    // Clases compiladas (se incluyen las rutas posibles según la versión del plugin de Android)
    classDirectories.setFrom(
        fileTree(layout.buildDirectory) {
            include(
                "tmp/kotlin-classes/debug/**/*.class",
                "intermediates/built_in_kotlinc/debug/**/*.class",
                "intermediates/javac/debug/**/*.class"
            )
            exclude(exclusionesCobertura)
        }
    )
    sourceDirectories.setFrom(files("src/main/java", "src/main/kotlin"))
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include(
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
                "jacoco/testDebugUnitTest.exec"
            )
        }
    )
}
