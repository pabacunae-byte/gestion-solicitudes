# Gestión de Solicitudes: app móvil + microservicios

**Asignatura:** DSY1105 · Desarrollo de Aplicaciones Móviles. Evaluación Final Transversal (Encargo).

## Contexto del proyecto

Una empresa de servicios web (desarrollo de sitios, hosting, correo y marketing digital) recibía los requerimientos
de sus clientes por correo y WhatsApp, y se le perdían. **Gestión de Solicitudes** ordena ese proceso:

1. El **cliente (solicitante)** registra su solicitud desde el teléfono, con foto de evidencia y ubicación.
2. El **supervisor** la revisa y se la asigna a un **técnico**.
3. El **técnico** la atiende y va cambiando su estado (*En proceso* → *Resuelta*).
4. El **supervisor** la cierra. El **administrador** gestiona las cuentas y los roles.

La app (Kotlin + Jetpack Compose) se conecta a **dos microservicios propios en Spring Boot** (usuarios y solicitudes)
y consume una **API externa** (indicadores económicos de mindicador.cl) para cotizar servicios en UF o en dólares.

## 1. Integrantes

| Nombre | Rol | Tareas principales |
|---|---|---|
| Pablo Acuña | App móvil (frontend) | Diseño visual y logo, pantallas en Jetpack Compose y navegación, ViewModels (MVVM), formularios con validación, recursos nativos (cámara, GPS y notificaciones), generación del APK firmado |
| Vicente Gallardo | Backend e integración | Microservicios Spring Boot (usuarios y solicitudes), base de datos, endpoints y permisos por rol, recuperación de clave, conexión de la app con Retrofit y API externa (mindicador.cl), pruebas unitarias, documentación |

Ambos integrantes participaron en la planificación en Trello, en las pruebas de la app completa y en la revisión del código del otro.

**N° de equipo:** 14

- Repositorio GitHub (público): _(pegar enlace)_
- Planificación en Trello: _(pegar enlace)_

---

## 2. Roles de usuario y permisos

La app tiene **4 roles** con privilegios diferenciados. Cada cuenta nueva parte como *Solicitante* y el
*Administrador* puede cambiarle el rol. Los permisos se aplican **en la app** (qué botones se ven) y **en los
microservicios** (que responden 403 si el rol no puede hacer la acción).

| Acción | Solicitante | Técnico | Supervisor | Administrador |
|---|:---:|:---:|:---:|:---:|
| Ver solicitudes | Las suyas | Las asignadas | Todas | Todas |
| Crear solicitud (con foto y GPS) | ✓ | | | |
| Editar contenido | Las suyas, si siguen *Recibida* | | | |
| Cambiar estado | | Asignadas: *En proceso* / *Resuelta* | Cualquier estado, incluido *Cerrada* | Cualquier estado |
| Asignar o reasignar técnico | | | ✓ | ✓ |
| Eliminar solicitud | Las suyas, si siguen *Recibida* | | | Cualquiera |
| Gestionar usuarios (rol, eliminar) | | | | ✓ |
| Perfil, cambio de clave e indicadores | ✓ | ✓ | ✓ | ✓ |

**Cuentas de prueba** (las crea el microservicio de usuarios al arrancar; en el login se tocan para llenar el formulario):

| Rol | Correo | Clave |
|---|---|---|
| Solicitante | `alumno@demo.cl` | `demo123` |
| Técnico | `tecnico@demo.cl` | `tecnico123` |
| Supervisor | `supervisor@demo.cl` | `super123` |
| Administrador | `admin@demo.cl` | `admin123` |

---

## 3. Funcionalidades

- **Inicio de sesión** contra el microservicio de usuarios. Las claves se guardan con hash BCrypt. Si los datos fallan, el formulario se sacude y el teléfono vibra.
- **Registro de usuarios**, con validación de nombre, correo y confirmación de clave (409 si el correo ya existe).
- **Recuperación de contraseña** en dos pasos: el correo genera un código de 6 dígitos que vence en 15 minutos y se guarda con hash; luego se ingresan el código y la clave nueva.
  - *Simulación:* el proyecto no tiene servidor de correo, así que el código llega como **notificación del teléfono**. Si las notificaciones están desactivadas, se muestra en pantalla.
- **Modificación de perfil:** nombre, correo y cambio de clave (verificando la actual). Disponible para los 4 roles.
- **CRUD de solicitudes según el rol:**
  - Lista con filtros por estado.
  - Detalle con las acciones permitidas para ese rol.
  - Formulario validado campo por campo.
  - Cambio de estado y asignación de técnico.
  - Eliminación con confirmación.
- **Gestión de usuarios** (solo administrador): cambiar el rol de cada cuenta o eliminarla. El administrador no puede quitarse su propio rol ni eliminarse.
- **API externa (mindicador.cl)** con Retrofit: UF, dólar, euro, UTM e IPC del día.
- **Personalización visual:** logo propio (ícono de la app y logo en las pantallas), paleta de la marca (azul, verde azulado y ámbar) y nombre de la app.
- **Animaciones:**
  - Transiciones deslizantes entre pantallas.
  - Aparición escalonada de las tarjetas.
  - Mensajes de error que aparecen con fundido.
  - "Sacudida" del login.
  - Paso animado en "Recuperar clave".
  - Color del estado que cambia con animación.
  - `animateItem` en las listas.
  - Botones que muestran su estado de carga.

---

## 4. Arquitectura

### App móvil (MVVM)

```
app/src/main/java/com/example/ev2pabloacuna_vicentegallardo/
├── SolicitudesApp.kt          # Application: crea el AppContainer una sola vez
├── MainActivity.kt            # Única Activity: tema + navegación
├── di/AppContainer.kt         # Inyección manual: Room, Retrofit, repositorios, sesión, recursos del dispositivo
│
├── data/                      # ── MODEL: de dónde vienen los datos ──
│   ├── local/                 # Room: SolicitudEntity, SolicitudDao, AppDatabase, mapper  (ALMACENAMIENTO LOCAL)
│   ├── remote/                # Retrofit: APIs, dto/, RemoteMappers, ErrorRed (HTTP → ErrorDominio),
│   │                          #   SesionInterceptor (agrega X-Usuario-Id y X-Rol a cada petición)
│   ├── repository/            # SolicitudRepository (servidor + caché), UsuarioRepository, IndicadoresRepository
│   └── session/               # SesionManager (usuario conectado y su rol)
├── domain/                    # ── MODEL: reglas del negocio (Kotlin puro, sin Android) ──
│   ├── model/                 # Rol (jerarquía de roles), Solicitud, Usuario, Ubicacion, Indicador, Catalogos...
│   ├── validation/            # Login, Registro, Solicitud, Perfil y Recuperacion Validator
│   ├── error/ErrorDominio.kt  # Errores con significado: SinConexion, NoAutorizado, SinPermiso, Conflicto...
│   ├── Notificador.kt, GestorEvidencias.kt, ServicioUbicacion.kt, PermisoNotificaciones.kt  # Interfaces del dispositivo
│   └── FormatoIndicadores.kt
├── nativo/                    # Implementaciones Android: cámara, notificaciones y GPS
│
└── ui/                        # ── VIEW + VIEWMODEL: una pareja por pantalla ──
    ├── login/        LoginScreen            + LoginViewModel
    ├── registro/     RegistroScreen         + RegistroViewModel
    ├── recuperar/    RecuperarClaveScreen   + RecuperarClaveViewModel
    ├── menu/         MenuScreen             + MenuViewModel          (opciones según el rol)
    ├── solicitud/    ListaSolicitudesScreen + ListaSolicitudesViewModel
    │                 SolicitudFormScreen    + SolicitudFormViewModel  (cámara + GPS)
    ├── detalle/      DetalleSolicitudScreen + DetalleSolicitudViewModel (acciones según el rol)
    ├── perfil/       PerfilScreen           + PerfilViewModel
    ├── usuarios/     AdminUsuariosScreen    + AdminUsuariosViewModel  (solo administrador)
    ├── indicadores/  IndicadoresScreen      + IndicadoresViewModel    (API externa)
    ├── MensajesUi.kt                         # Buzón de mensajes (Snackbar) entre pantallas
    ├── components/ navigation/ theme/
    └── FabricaViewModel.kt
```

### ¿Por qué MVVM y cómo se respeta?

| Capa | Responsabilidad | Regla que se cumple en el proyecto |
|---|---|---|
| **View** (`*Screen.kt`) | Dibujar el estado y avisar los eventos del usuario | No llama a Retrofit, Room, repositorios ni a la sesión. Solo observa `uiState` (StateFlow) y llama funciones del ViewModel. |
| **ViewModel** (`*ViewModel.kt`) | Estado de la pantalla y lógica de presentación | No usa `Context` ni clases de Android. Recibe sus dependencias por constructor y sobrevive a la rotación. Hay **un ViewModel por pantalla**. |
| **Model** (`data/` + `domain/`) | Datos y reglas del negocio | Los repositorios son la única puerta a los datos y traducen los errores de red a `ErrorDominio`, así el ViewModel no conoce HTTP. |

**Gestión de estado desacoplada:** cada pantalla tiene un `uiState` inmutable (`data class`) en un `StateFlow`.
La View lo observa con `collectAsState()` y nunca lo modifica directamente.

**Validaciones en la lógica:** las reglas de cada formulario están en `domain/validation/` (Kotlin puro).
El ViewModel las aplica y la View solo muestra el ícono y el mensaje de error de cada campo.

**Recursos del dispositivo:** el ViewModel usa interfaces del dominio (`GestorEvidencias`, `ServicioUbicacion`,
`Notificador`, `PermisoNotificaciones`), cuya implementación Android está en `nativo/`. La View solo lanza lo que
Android exige lanzar desde la UI (abrir la cámara, pedir permisos, abrir Ajustes) y le entrega el resultado al ViewModel.

**Flujo de datos (ejemplo: el técnico resuelve una solicitud):**
`DetalleSolicitudScreen` → `DetalleSolicitudViewModel.onCambiarEstado()` → `SolicitudRepository.cambiarEstado()` →
Retrofit `PATCH /api/solicitudes/{id}/estado` (con `X-Rol: TECNICO`) → se guarda en Room → el `Flow` de Room avisa →
el detalle, la lista y el contador del menú se actualizan solos.

### Programación orientada a objetos

| Concepto | Dónde se aplica |
|---|---|
| **Herencia** | `Rol` (clase sellada) → `Solicitante`, `Tecnico` y `Gestor` (abstracta) → `Supervisor` y `Administrador` (herencia de 2 niveles). Además, `ErrorDominio` (hereda de `Exception`) → `SinConexion`, `SinPermiso`, `Conflicto`, etc. |
| **Polimorfismo** | Cada rol **sobrescribe** `puedeVer()`, `puedeEditar()`, `estadosPermitidos()`... La app pregunta `usuario.rol.puedeEditar(solicitud)` sin preguntar nunca qué rol es. El mismo filtro `rol.puedeVer()` decide qué ve cada uno en la lista. |
| **Interfaces** | `ServicioUbicacion`, `Notificador`, `GestorEvidencias`: el ViewModel depende de la interfaz; Android entrega una implementación y las pruebas, un mock. |
| **Encapsulamiento** | Estado privado (`MutableStateFlow`) expuesto como solo lectura (`StateFlow`); la clave nunca sale del microservicio (solo su hash). |
| **Manejo de excepciones** | Los repositorios traducen `HttpException`/`IOException` a `ErrorDominio`. Los ViewModels las capturan y muestran un mensaje claro. Los microservicios usan `@RestControllerAdvice` (400/401/403/404/409). |

### Almacenamiento local vs externo

| | **Local: Room (SQLite en el teléfono)** | **Externo: MySQL de cada microservicio** |
|---|---|---|
| Qué guarda | Copia (caché) de las solicitudes que el servidor le mostró al usuario conectado | Usuarios, roles, claves (hash), códigos de recuperación y todas las solicitudes |
| Para qué | Que las pantallas se actualicen solas (Flow), se abran al instante y sigan mostrando datos si se cae la conexión | Fuente de verdad compartida por todos los usuarios y roles |
| Quién escribe | Solo el repositorio, **después** de que el servidor confirma | Los microservicios, aplicando reglas y permisos |
| Al cerrar sesión | Se borra (el siguiente usuario no ve datos ajenos) | Se mantiene |

La justificación es que los datos que comparten varias personas (supervisor, técnico y solicitante) **tienen** que
vivir en el servidor. El teléfono solo guarda una copia para la experiencia de uso. Por eso la app nunca escribe en
Room algo que el servidor no haya aceptado.

### Recursos nativos

| Recurso | Dónde se usa | Permiso y seguridad |
|---|---|---|
| **Cámara** | Foto de evidencia en el formulario | Intent del sistema (`TakePicture`) + `FileProvider` privado: no requiere el permiso `CAMERA` |
| **GPS (ubicación)** | "Agregar mi ubicación" en el formulario. "Ver en el mapa" en el detalle abre la app de mapas | `ACCESS_FINE/COARSE_LOCATION` pedidos en tiempo de ejecución, solo al tocar el botón. Si se rechaza, la solicitud se registra igual |
| **Notificaciones** | Aviso al registrar o actualizar una solicitud y "correo simulado" con el código de recuperación | `POST_NOTIFICATIONS` (Android 13+) pedido en tiempo de ejecución, con opción de abrir Ajustes si se rechaza |

### Microservicios (Spring Boot 3, Java 17)

```
microservicios/<servicio>/src/main/java/cl/duoc/<servicio>/
├── controller/   # Endpoints REST (@RestController)
├── service/      # Lógica, reglas de negocio y permisos por rol
├── repository/   # Acceso a datos (Spring Data JPA)
├── model/        # Entidades JPA (tablas) + enum Rol
├── dto/          # Request/Response con validaciones (@NotBlank, @Size, @Email, @Pattern...)
├── seguridad/    # Actor (quién hace la petición) y nombres de los encabezados
├── exception/    # Excepciones + GlobalExceptionHandler → {"mensaje": "..."}
└── config/       # DataLoader (datos de prueba), BCrypt y reloj (usuarios)
```

| Microservicio | Puerto | Base de datos | Responsabilidad |
|---|---|---|---|
| `usuarios-service` | 8082 | `usuarios_db` | Registro, login, recuperación de clave, perfil, roles |
| `solicitudes-service` | 8081 | `solicitudes_db` | Solicitudes, estados, asignación de técnicos y permisos por rol |

Cada microservicio tiene **su propia base de datos** y no depende del otro. Por eso las solicitudes guardan el id
**y el nombre** del solicitante y del técnico: así se muestran sin consultar al otro servicio.

**Identificación de quien hace la petición:** después del login, la app agrega a cada llamada los encabezados
`X-Usuario-Id` y `X-Rol` (`SesionInterceptor`). Los microservicios los usan para aplicar los permisos: sin
encabezados responden 401, y con un rol sin permiso responden 403.
*Simplificación académica:* en producción esto se haría con un token firmado (JWT con Spring Security), para que
nadie pueda inventar su rol.

---

## 5. Endpoints utilizados

### Microservicio `usuarios-service` (http://localhost:8082)

| Método | Endpoint | Uso en la app | Quién | Respuestas |
|---|---|---|---|---|
| `POST` | `/api/auth/login` | Login | Público | 200 · 400 · 401 |
| `POST` | `/api/auth/recuperar` | Recuperar clave (paso 1) | Público | 200 con el código · 404 |
| `POST` | `/api/auth/restablecer` | Recuperar clave (paso 2) | Público | 200 · 400 · 409 código inválido o vencido |
| `POST` | `/api/usuarios` | Crear cuenta | Público | 201 · 400 · 409 correo repetido |
| `GET` | `/api/usuarios?rol=TECNICO` | Elegir técnico / gestionar usuarios | Supervisor, Admin | 200 · 403 |
| `GET` | `/api/usuarios/{id}` | (Swagger) | Dueño, Supervisor, Admin | 200 · 403 · 404 |
| `PUT` | `/api/usuarios/{id}/perfil` | Mi perfil | El mismo usuario | 200 · 400 · 403 · 409 |
| `PUT` | `/api/usuarios/{id}/clave` | Mi perfil (cambiar clave) | El mismo usuario | 204 · 400 · 403 · 409 clave actual incorrecta |
| `PUT` | `/api/usuarios/{id}/rol` | Gestionar usuarios | Admin | 200 · 403 · 409 |
| `DELETE` | `/api/usuarios/{id}` | Gestionar usuarios | Admin | 204 · 403 · 404 · 409 |

### Microservicio `solicitudes-service` (http://localhost:8081)

| Método | Endpoint | Uso en la app | Quién | Respuestas |
|---|---|---|---|---|
| `GET` | `/api/solicitudes` | Lista (el servidor filtra según el rol) | Todos | 200 · 401 |
| `GET` | `/api/solicitudes/{id}` | (Swagger) | Según el rol | 200 · 403 · 404 |
| `POST` | `/api/solicitudes` | Registrar solicitud | Solicitante | 201 · 400 · 403 |
| `PUT` | `/api/solicitudes/{id}` | Editar solicitud | Dueño, si está *Recibida* | 200 · 400 · 403 · 409 |
| `PATCH` | `/api/solicitudes/{id}/estado` | Cambiar estado | Técnico asignado, Supervisor, Admin | 200 · 403 · 409 |
| `PATCH` | `/api/solicitudes/{id}/asignacion` | Asignar técnico | Supervisor, Admin | 200 · 400 · 403 · 409 |
| `DELETE` | `/api/solicitudes/{id}` | Eliminar | Dueño (si *Recibida*), Admin | 204 · 403 · 404 · 409 |

Todos estos endpoints piden los encabezados `X-Usuario-Id` y `X-Rol`. Ejemplo de `POST /api/solicitudes`:
```http
POST /api/solicitudes
X-Usuario-Id: 1
X-Rol: SOLICITANTE
Content-Type: application/json

{
  "titulo": "Sitio web caído",
  "descripcion": "El sitio corporativo no carga desde esta mañana",
  "categoria": "Incidente técnico",
  "servicio": "Sitio web corporativo",
  "evidenciaUri": null,
  "latitud": -33.4378,
  "longitud": -70.6505,
  "solicitanteNombre": "Alumno Demo"
}
```

Documentación interactiva (Swagger UI): http://localhost:8081/swagger-ui.html y http://localhost:8082/swagger-ui.html

### API externa: mindicador.cl

| Método | Endpoint | Uso en la app |
|---|---|---|
| `GET` | `https://mindicador.cl/api` | Pantalla "Indicadores del día" (UF, dólar, euro, UTM, IPC) |

**Diferencia con los microservicios:** la API externa es de un tercero, pública y de solo lectura. La app solo la
consulta y la muestra: no la guarda en Room y **no le envía** los encabezados de sesión (usa un cliente HTTP aparte).
Los microservicios son nuestros: definimos sus endpoints, sus reglas, sus permisos y su base de datos.

---

## 6. Pasos para ejecutar

### Requisitos
- Android Studio actualizado (AGP 9.4) con Android SDK 37, y un emulador **con Google Play** (para el GPS) con Android 7.0 (API 24) o superior.
- JDK 17 o superior para los microservicios. Sirve el JDK que trae Android Studio: `JAVA_HOME` debe apuntar a él.
- MySQL 8 en `localhost:3306` (usuario `root` sin clave por defecto). Si no tienes MySQL, usa el perfil **h2** (paso 1-B).

### 1. Levantar los microservicios
Hay que abrir **una terminal por microservicio**.

**A) Con MySQL** (las bases `usuarios_db` y `solicitudes_db` se crean solas):
```powershell
cd microservicios\usuarios-service
.\mvnw.cmd spring-boot:run
```
```powershell
cd microservicios\solicitudes-service
.\mvnw.cmd spring-boot:run
```
Si tu MySQL tiene otro usuario o clave, defínelos antes de ejecutar: `$env:DB_USERNAME="root"; $env:DB_PASSWORD="tu_clave"`.

> **Si ya habías ejecutado la versión anterior (EP4) con MySQL**, borra las bases para partir con los datos de prueba
> nuevos (las 4 cuentas y las solicitudes de ejemplo con ids que calzan):
> `DROP DATABASE usuarios_db; DROP DATABASE solicitudes_db;`

**B) Sin MySQL (base en memoria H2, se borra al detenerlo):**
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```
Levanta siempre primero `usuarios-service`. También se pueden ejecutar desde IntelliJ IDEA con la clase `*ServiceApplication`.

### 2. Ejecutar la app
1. Abrir la carpeta del proyecto en Android Studio y esperar el *Gradle Sync*.
2. Iniciar el emulador (o conectar el teléfono por USB con la depuración USB activada).
3. **Conectar el dispositivo con los microservicios.** La app apunta a `http://127.0.0.1:8081/` y `http://127.0.0.1:8082/`,
   así que hay que redirigir esos puertos al computador con `adb reverse` (sirve igual para emulador y para teléfono físico):
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8081 tcp:8081
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8082 tcp:8082
   ```
   ⚠️ Hay que repetirlo **cada vez** que se reinicia el emulador o se reconecta el teléfono.
4. Presionar **Run ▶ 'app'**.
5. En el login, tocar una de las **cuentas de prueba** (una por rol) e ingresar.
6. **GPS en el emulador:** botón `⋮` (Extended controls) → *Location* → elegir un punto → *Set location*.

*Alternativa solo para emulador (sin `adb reverse`):* en `app/build.gradle.kts` cambiar `127.0.0.1` por `10.0.2.2`
(la dirección del computador vista desde el emulador) en `API_SOLICITUDES_URL` y `API_USUARIOS_URL`.

Si la app se cierra al abrir después de actualizarla, desinstálala del dispositivo y vuelve a ejecutarla.

### 3. Pruebas unitarias y cobertura
**App (JUnit + MockK + coroutines-test):**
```powershell
.\gradlew.bat :app:jacocoTestReport
```
Ejecuta todas las pruebas y genera el reporte de cobertura en `app/build/reports/jacoco/jacocoTestReport/html/index.html`.

**Microservicios (JUnit 5 + Mockito + MockMvc):**
```powershell
cd microservicios\usuarios-service; .\mvnw.cmd test
cd ..\solicitudes-service; .\mvnw.cmd test
```

---

## 7. Pruebas unitarias

| | Pruebas | Resultado |
|---|---|---|
| App móvil | 240 | Cobertura JaCoCo de la lógica: **96 % de instrucciones, 91 % de ramas, 95 % de líneas** |
| `usuarios-service` | 54 | Servicio (Mockito, BCrypt real, reloj fijo) + controladores (MockMvc) |
| `solicitudes-service` | 42 | Servicio (permisos por rol) + controlador (MockMvc) |

| Módulo probado (app) | Qué se prueba | Qué se mockea |
|---|---|---|
| `Rol` | Permisos de cada rol (polimorfismo), herencia `Gestor`, conversión desde el servidor | — |
| `DetalleSolicitudViewModel` | Acciones visibles por rol, cambiar estado, asignar técnico, eliminar (ok / 404 / rechazo), doble toque | `SolicitudRepository`, `UsuarioRepository` (MockK) |
| `SolicitudFormViewModel` | Crear / editar, validación en vivo, rol sin permiso, cámara y GPS (con y sin permiso, error, doble toque) | Repositorio, `Notificador`, `GestorEvidencias`, `ServicioUbicacion` |
| `RecuperarClaveViewModel` | Pasos 1 y 2, código por notificación o en pantalla, cuenta inexistente, código vencido | `UsuarioRepository`, `Notificador` |
| `PerfilViewModel` | Detección de cambios, validación, correo repetido, cambio de clave (ok / clave actual mala) | `UsuarioRepository` |
| `AdminUsuariosViewModel` | Cargar, reintentar, cambiar rol, eliminar, errores, un cambio a la vez | `UsuarioRepository` |
| `MenuViewModel` | Opciones según el rol, contador, cierre de sesión que borra la caché, permiso de notificaciones | Repositorios, `PermisoNotificaciones` |
| `ListaSolicitudesViewModel` | Lista y título por rol, filtros, refrescar (ok / sin red / doble toque) | `SolicitudRepository` |
| `LoginViewModel` / `RegistroViewModel` | Validación, credenciales, cuentas demo, volver de recuperar clave, correo repetido | `UsuarioRepository` |
| `SolicitudRepository` | Filtro por rol, servidor primero y luego caché, 403/404/409, limpiar caché | `SolicitudApi` (Retrofit), `SolicitudDao` (Room) |
| `UsuarioRepository` | Sesión, recuperación, perfil (actualiza la sesión), administración | `UsuarioApi` (Retrofit) |
| `SesionInterceptor`, `ErrorRed`, validadores, mappers | Encabezados de sesión, traducción de errores HTTP, reglas y conversiones | Cadena de OkHttp |

La cobertura con **JaCoCo** se mide sobre la lógica: ViewModels, repositorios, validadores, mappers y dominio.
Se excluyen del reporte, porque no son lógica, las pantallas Compose, el tema, la navegación, el código generado
(Room, BuildConfig), la configuración de dependencias, las clases de datos sin comportamiento (DTO, modelos, UiState)
y el código de hardware (`nativo/`). La lista exacta de exclusiones está en `app/build.gradle.kts`.

---

## 8. APK firmado y llave (.jks)

- APK release firmado: [`apk/gestion-solicitudes-release.apk`](apk/gestion-solicitudes-release.apk)
- Llave: `app/keystore/solicitudes-release.jks` (alias `solicitudes`)
- Configuración: bloque `signingConfigs` en `app/build.gradle.kts`
- Paso a paso de la generación y verificación: [`docs/APK_FIRMADO.md`](docs/APK_FIRMADO.md)

![APK firmado](docs/img/apk-firmado.png)

![Llave .jks](docs/img/keystore.png)

---

## 9. Trabajo colaborativo

- **GitHub:** el historial de commits muestra el aporte de cada integrante. Para ver el resumen por persona:
  ```powershell
  git shortlog -sn --all
  ```
  _(pegar aquí el resultado o una captura)_
- **Trello:** tablero con las tareas repartidas entre los dos integrantes. _(pegar enlace o captura)_

---

## 10. Tecnologías

**App:** Kotlin · Jetpack Compose · Material 3 · Navigation Compose · ViewModel + StateFlow · Coroutines ·
Room · Retrofit 2 + Gson + OkHttp · Google Play Services Location · JUnit 4 · MockK · kotlinx-coroutines-test · JaCoCo

**Microservicios:** Java 17 · Spring Boot 3.3 (Web, Data JPA, Validation) · MySQL / H2 · BCrypt · springdoc-openapi (Swagger) ·
JUnit 5 · Mockito · MockMvc
