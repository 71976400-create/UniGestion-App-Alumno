# UniGestión Perú · App Alumno — Caso 08 (Huancayo)

Aplicación Android nativa desarrollada en **Kotlin + Jetpack Compose + Material 3 + Room + Retrofit + Cloud Firestore** bajo arquitectura **MVVM estricta con Offline-First**, conectada a `backend_unigestion` (**Node.js + Neon PostgreSQL**) y al núcleo **Banco Andino**.

---

## Funcionalidades Completas (`:app_alumno`)

- **Autenticación y Registro (`LoginScreen.kt` + `AuthRepository.kt`)**: Inicio de sesión por rol (`alumno@uni.pe` / `alumno123`) y registro con hash **SHA-256** (`HashUtil.kt`) persistido en Room.
- **Catálogo de 30 Cursos y Matrícula (`CursosScreen.kt` + `AcademicoRepository.kt`)**: Filtros reactivos por facultad, ciclo y modalidad (`RF-A08`), validación de vacantes y bloqueo automático ante pensiones `VENCIDA` (`RN-05` / `RF-A07`).
- **Control de Asistencia QR 30 s + GPS (`AsistenciaScreen.kt` + `QRScannerView`)**: Selección dinámica de sesiones activas de todos los cursos matriculados, verificación de código QR rotativo de **30 segundos** (`RN-03`), geocerca GPS `< 100 m` (`RF-A01`) y soporte Offline-First con `UUID` (`RF-A02`).
- **Semáforo de Inasistencias (`ResumenInasistencia`)**: Cálculo reactivo en Room con alertas preventivas al **10 %** y **15 %**, límite de desaprobación al **20 %** (`RN-01`) y faltas restantes.
- **Justificaciones con Evidencia (`AsistenciaScreen.kt`)**: Carga de foto o PDF mediante `ActivityResultContracts.GetContent`, descontando faltas aprobadas del porcentaje (`RN-02`).
- **Pensiones y Banco Andino (`PensionesScreen.kt`)**: Pago con QR o código de recaudación; el estado cambia a `PAGADA` únicamente tras confirmación bancaria (`RN-04`).

---

## Arquitectura MVVM + Offline-First

```mermaid
flowchart LR
    UI["Jetpack Compose UI\n(AsistenciaScreen, CursosScreen)"] -->|Eventos| VM["ViewModels\n(AcademicoViewModel)"]
    VM -->|StateFlow| UI
    VM -->|Corrutinas| REPO["Repositories\n(AcademicoRepository, SyncRepository)"]
    REPO -->|Offline-First| ROOM[("Room SQLite Local\nAppDatabase + OperacionPendiente")]
    REPO -->|HTTPS JSON / UUID| API["API Node (Render)\nbackend_unigestion -> Neon"]
    REPO -->|Tiempo Real| FS[("Cloud Firestore\nunigestion-peru-a2c3c")]
    ROOM -->|SyncWorker| API
```

---

## Capturas

![App Alumno Preview](docs/capturas/app_alumno_preview.svg)

---

## Cómo ejecutarlo (sin claves en el repositorio)

1. Clonar el repositorio y abrir la carpeta raíz en **Android Studio**.
2. Colocar tu archivo `google-services.json` dentro de `app_alumno/` *(excluido por `.gitignore` y `.aiexclude`)*.
3. Configurar `BASE_URL` en `app_alumno/.../data/remote/RetrofitClient.kt` (`http://10.0.2.2:3000/` en emulador o URL de Render).
4. Ejecutar pruebas unitarias y compilar:

```bash
./gradlew :app_alumno:testDebugUnitTest :app_alumno:assembleDebug
```
