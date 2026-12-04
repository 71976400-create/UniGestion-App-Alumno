# Journeys de Prueba UI — UniGestión Perú (Caso 08)

## Journey 1: Toma de Asistencia QR Rotativo (30s) y Semáforo
1. Abre **App Docente/Admin** e inicia sesión como `docente@uni.pe`.
2. Ve a **QR de Asistencia**, selecciona el curso `C1` e inicia la sesión.
3. Abre **App Alumno** e inicia sesión como `alumno@uni.pe`.
4. Ve a **Asistencia QR y Semáforo**, selecciona la sesión `C1` y ubicación **En el aula (~0 m)**.
5. Toca **Escanear QR de Sesión** y luego **Confirmar Asistencia**.
6. Toca **Simular QR >30s** y verifica que el sistema rechaza el token caducado.
# Verificar
- La asistencia queda registrada como `ASISTIO` y sincronizada en Firestore/Neon.
- El semáforo muestra el % actualizado y las faltas restantes antes del 20 %.

## Journey 2: Bloqueo de Matrícula por Deuda y Pago QR con Banco Andino
1. En **App Alumno**, ve a **Cursos y Matrícula** e intenta matricularte en `C7 · Redes de Computadoras`.
2. Verifica el bloqueo por tener una pensión `VENCIDA` (`2026-02`).
3. Abre **App Apoderado** (`apoderado@uni.pe`) o ve a **Pensiones** en **App Alumno** y paga con QR la pensión `2026-02`.
4. Regresa a **Cursos y Matrícula** en **App Alumno** y confirma la matrícula en `C7`.
# Verificar
- La pensión pasa a `PAGADA` con número de operación `AND-XXXXXX`.
- La matrícula se desbloquea y el curso `C7` aparece al instante en **Asistencia QR** y en **App Apoderado**.

## Journey 3: Alerta Temprana ML-01 y Calificaciones C1/EP/C2/EF
1. En **App Docente/Admin**, abre **Alumnos en Riesgo (ML-01)** y mueve los sliders del simulador (18 % faltas, parcial 9, pensión vencida).
2. Toca **Programar Tutoría** para un alumno en riesgo alto.
3. Abre **Gestión de Calificaciones**, edita `C1, EP, C2, EF` y guarda el acta.
# Verificar
- El promedio final ponderado (`20% C1 + 25% EP + 20% C2 + 35% EF`) se actualiza en Firestore/Neon y es visible en **App Alumno** y **App Apoderado**.
