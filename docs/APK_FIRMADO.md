# Generación del APK firmado

Este documento explica **paso a paso** cómo se firma y genera el APK de *Gestión de Solicitudes*.

## ¿Qué es firmar un APK y por qué se hace?

- Android **solo instala apps firmadas digitalmente**. La firma demuestra quién es el autor de la app.
- La firma se hace con una **llave privada** guardada en un archivo **keystore** (`.jks`).
- Si se publica una actualización, debe ir firmada **con la misma llave**; si no, Android la rechaza.
  Por eso el `.jks` y sus claves se guardan con cuidado.
- En modo *debug* Android Studio firma solo con una llave de pruebas. Para entregar o publicar
  se genera la versión **release** firmada con nuestra propia llave.

## Datos de la llave del proyecto

| Dato | Valor |
|---|---|
| Archivo keystore | `app/keystore/solicitudes-release.jks` |
| Tipo | JKS |
| Clave del keystore (`storePassword`) | `duoc2026` |
| Alias de la llave (`keyAlias`) | `solicitudes` |
| Clave de la llave (`keyPassword`) | `duoc2026` |
| Algoritmo | RSA 2048 bits |
| Validez | 10.000 días |

> Las claves están en el repositorio solo porque es un proyecto académico (la pauta pide entregar el `.jks`).
> En una app real **nunca** se suben al repositorio: se guardan en variables de entorno o en un gestor de secretos.

## 1. Cómo se creó la llave (.jks)

**Opción A: desde Android Studio**
1. `Build` → `Generate Signed App Bundle / APK…` → elegir **APK** → `Next`.
2. En *Key store path*, `Create new…`.
3. Completar: ruta `app/keystore/solicitudes-release.jks`, clave `duoc2026`, alias `solicitudes`,
   clave del alias `duoc2026`, validez 25+ años y los datos del certificado (nombre, organización, país `CL`).
4. `OK`.

**Opción B: por consola con `keytool`** (viene con el JDK). Es el comando que se usó:
```bash
keytool -genkeypair -v -keystore app/keystore/solicitudes-release.jks -storetype JKS \
  -alias solicitudes -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass duoc2026 -keypass duoc2026 \
  -dname "CN=Gestion de Solicitudes, OU=DSY1105, O=Duoc UC, L=Santiago, ST=RM, C=CL"
```

Para ver el contenido de la llave:
```bash
keytool -list -v -keystore app/keystore/solicitudes-release.jks -storepass duoc2026
```

## 2. Configuración en `app/build.gradle.kts`

```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file("keystore/solicitudes-release.jks")
            storePassword = "duoc2026"
            keyAlias = "solicitudes"
            keyPassword = "duoc2026"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")   // ← el release se firma con nuestra llave
        }
    }
}
```

## 3. Generar el APK release firmado

**Opción A: Android Studio**
1. `Build` → `Generate Signed App Bundle / APK…` → **APK** → `Next`.
2. *Key store path*: `app/keystore/solicitudes-release.jks` → `Choose existing…`.
3. Claves `duoc2026`, alias `solicitudes` → `Next`.
4. Build variant: **release** → `Create`.
5. El APK queda en `app/release/app-release.apk`.

**Opción B: Gradle** (usa la configuración del punto 2):
```powershell
.\gradlew.bat assembleRelease
```
El APK queda en `app/build/outputs/apk/release/app-release.apk`.

**Último paso:** copiar el APK a la carpeta `apk/` del repositorio con el nombre `gestion-solicitudes-release.apk`.

## 4. Verificar que quedó firmado

```bash
keytool -printcert -jarfile apk/gestion-solicitudes-release.apk
```
Debe mostrar el certificado `CN=Gestion de Solicitudes, OU=DSY1105, O=Duoc UC...`.

Con las *build-tools* del SDK también se puede usar:
```bash
apksigner verify --verbose --print-certs apk/gestion-solicitudes-release.apk
```

## 5. Instalar el APK en el emulador o en el teléfono

Arrastrar el `.apk` a la ventana del emulador, o:
```bash
adb install -r apk/gestion-solicitudes-release.apk
```
