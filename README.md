# UniGestión Perú — App Alumno (`:app_alumno`)

Aplicación Android (Kotlin + Jetpack Compose Material 3) del **Caso 08: Educación Superior (Huancayo)**.

## Arquitectura
- **MVVM + Offline-First**: `ui/screens/` → `viewmodel/` → `data/repository/` → `data/local/` (Room) + `data/remote/` (Retrofit + Cloud Firestore) + `worker/` (`SyncWorker`).
- **Sincronización idempotente**: toda operación offline (`MATRICULA`, `ASISTENCIA`, `JUSTIFICACION`, `PENSION`) genera un `uuidOperacion` único.

## Funcionalidades Clave
- **Inicio y Resumen Académico**: créditos matriculados, estado de matrícula y alertas al 10 % y 15 % de inasistencias.
- **Catálogo y Matrícula (RF-A07 / RF-A08)**: 30 cursos con filtros por facultad, ciclo y modalidad; bloqueo automático ante pensiones `VENCIDA` (RN-05).
- **Control de Asistencia QR + GPS (RN-01 / RN-03)**: QR rotativo cada 30 s y geocerca `< 100 m`; semáforo de inasistencias (Verde `<10 %`, Ámbar `10–20 %`, Rojo `>20 %`).
- **Justificaciones**: carga de evidencia (foto/PDF) con descuento automático al aprobarse (RN-02).
- **Pensiones**: pago QR y código de recaudación confirmado por Banco Andino (RN-04).

## Cómo ejecutar
1. Abrir `UniGestion-Peru` en Android Studio.
2. Colocar `google-services.json` en `app_alumno/` (excluido de Git por `.gitignore` y `.aiexclude`).
3. Ejecutar `:app_alumno` en emulador o dispositivo (`alumno@uni.pe` / `alumno123`).
