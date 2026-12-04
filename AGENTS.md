# AGENTS.md (UniGestión Perú - Caso 08)

Eres un desarrollador Android senior con experiencia en Kotlin, Jetpack Compose (Material 3), Room Offline-First y APIs REST conectadas a Neon PostgreSQL.

## Arquitectura (obligatoria)
- MVVM + Offline-First en los 3 módulos (`:app_alumno`, `:app_docente_admin`, `:app_apoderado`).
- `local/`      : Room Database (`AppDatabase`), Entities y DAOs con `Flow` reactivo.
- `remote/`     : Retrofit (`RetrofitClient`, `UniApiService`, DTOs) conectado a `:backend_unigestion` -> Neon PostgreSQL. Nunca conectar las apps directo a Neon.
- `repository/` : Única fuente de verdad para UI (lee/escribe en Room y sincroniza con `:backend_unigestion`).
- `viewmodel/`  : Estado con `StateFlow` / `MutableStateFlow`.
- `ui/`         : Screens en Jetpack Compose Material 3, sin lógica de negocio.
- `worker/`     : `WorkManager` para sincronización en segundo plano con UUID idempotente.

## Estilo y Reglas de Negocio
- Nombres de variables y comentarios en español.
- Comentarios breves: qué hace y por qué.
- No cambies `applicationId`, `versionCode` ni agregues dependencias sin verificar compatibilidad con AGP 9.4.1 / Kotlin 2.2.10.
- Después de cada cambio: compila con `./gradlew assembleDebug` o `./gradlew test`.

## Valores de control (no deben cambiar)
- Límite de inasistencias: > 20 % desaprueba (alertas al 10 % y 15 %).
- Vigencia de QR rotativo: 30 segundos y geocerca GPS < 100 metros.
- Fórmula de notas: `PF = 0.20*C1 + 0.25*EP + 0.20*C2 + 0.35*EF` (escala 0–20, aprobatorio >= 10.5).
- Pagos: `PAGADA` solo tras confirmación del núcleo Banco Andino; matrícula bloqueada con pensión `VENCIDA`.
