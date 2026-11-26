# Actividad: Ejecución en segundo plano — AlertaUNI (Project Group B2)

Marco teórico: `CONT3 2026B IDNP TEMA13 - Background Task` (Suárez López).
Evidencia de código: `Project-Group-B2/AlertaUNI`
(app de comunicación académica docente–estudiante; backend: Supabase Edge Functions).
Rutas relativas a `Project-Group-B2/AlertaUNI/app/src/main/java/com/erns/alertauni/`.

## Fundamentos aplicados (resumen del PDF)

- **Background ≠ otro hilo** (p.3): trabajo fuera del flujo visible de la UI.
- **Tres conceptos distintos** (p.4): corrutina (trabajo suspendible), hilo
  (dónde se ejecuta), trabajo persistente (solicitud registrada para que Android
  la programe). *Dispatcher decide dónde; Scope decide cuánto vive* (p.9).
- **Proceso ≠ UI** (p.5): la Activity puede morir sin que muera el proceso, y el
  proceso puede morir aunque el trabajo de WorkManager siga registrado.
- **`viewModelScope` se cancela al destruirse el ViewModel** (p.12): todo lo que
  viva ahí muere con la pantalla.
- **Corrutina insuficiente cuando el trabajo debe quedar registrado** (p.14): si
  el proceso termina, la corrutina desaparece; WorkManager persiste la
  *solicitud*, no un hilo esperando (p.15).
- **"App cerrada" tiene 3 significados** (p.16): en background (proceso vivo),
  proceso eliminado (WorkManager conserva el trabajo), Force Stop (bloquea
  trabajos y alarmas hasta reabrir).
- **WorkManager: ejecución eventual y confiable, NO temporizador exacto** (p.18);
  reintentos con backoff y trabajo idempotente (p.19).
- **WorkManager vs Foreground Service** (p.20): diferible/persistente vs.
  continuo/perceptible con notificación. *Foreground ≠ Activity visible* (p.24).
- **Caso mensajería académica** (p.23): enviar+confirmar → corrutina;
  reintentar pendiente con red → WorkManager; recibir nuevos → push/FCM.
- **Preguntas de diseño antes de programar** (p.25): ¿qué pasa si navega, si
  pulsa Home, si muere el proceso? ¿cuanto antes o puede esperar? ¿el usuario
  debe saber que sigue activo? ¿qué datos persisten para reanudar?

---

## Parte 1. Identificación de operaciones

### OP-1. Invitación masiva de estudiantes al curso (existente)

- **¿Qué tarea se necesita realizar?** Dar de alta en lote a los estudiantes
  seleccionados (`InviteStudentsViewModel.addSelected` → `service-invite-add`,
  hasta 20 por lote con validación en backend) y reflejar la nómina actualizada
  con badge "Nuevo" (flujo F5→F6).
- **¿En qué momento se ejecuta?** Al pulsar "agregar" en
  `InviteStudentsScreen` (docente).
- **¿Por qué en segundo plano?** Es un lote que tarda y el docente puede salir
  de la pantalla o de la app mientras se procesa; hoy vive en `viewModelScope`
  (`InviteStudentsViewModel.kt:93`, un único `launch` sin reintento: ante fallo
  solo fija `_error = "No pudimos agregar..."`), que se cancela al destruirse
  la pantalla y deja el lote en estado desconocido (pudo o no aplicarse en el
  servidor) sin nada recuperable ni reintentable. El trabajo ya fue ordenado y
  debe completarse solo.

### OP-2. Programación de mensajes/anuncios (funcionalidad futura)

> Futura: el repo publican solo de forma inmediata
> (`PostViewModel.sendPost:73-96` → `service-post-add`; estudiantes reciben vía
> `MiFirebaseService`). La programación reutiliza ese mismo POST, cambiando
> *cuándo* se dispara. La actividad permite operaciones futuras; se marca como
> tal para no presentar como existente lo que no está en código.

- **¿Qué tarea se necesita realizar?** Publicar un anuncio ya redactado en la
  fecha/hora elegida por el docente (p.ej. recordatorio de examen a las 07:00):
  llegado el momento, ejecutar el POST a `service-post-add` y disparar la
  notificación FCM a los estudiantes del curso.
- **¿En qué momento se ejecuta?** En dos tiempos: (a) al guardar la
  programación (persiste anuncio + fecha/hora + curso); (b) al cumplirse la
  fecha/hora, con la app en cualquier estado, incluso cerrada o con el
  dispositivo dormido.
- **¿Por qué en segundo plano?** El docente programa y cierra la app: nadie
  abrirá AlertaUNI a las 07:00 para pulsar "publicar". Es el caso que la teoría
  distingue en p.14–15: el trabajo debe quedar *registrado* para ejecutarse más
  adelante, sin pantalla, sin sesión y posiblemente sin proceso vivo.

---

## Parte 2. Análisis del comportamiento

### OP-1. Invitación masiva

1. **¿Debe ejecutarse mientras el usuario utiliza la aplicación?**
   Sí. Nace de una acción en pantalla y el docente espera confirmación
   (nómina + toast). El intento inicial es trabajo de UI.
2. **¿Debe continuar si cambia de pantalla o abandona la aplicación?**
   Sí. Responde a la pregunta p.25: hoy, navegar fuera destruye el ViewModel,
   cancela el `viewModelScope` (p.12) y el lote queda en estado desconocido.
   Añadir 20 alumnos es una orden ya dada; cancelarla por navegar es pérdida de
   trabajo del usuario.
3. **¿Debe ejecutarse incluso si cierra la aplicación?**
   Sí, en modo garantizado-diferido. Si el docente cierra la app, el lote debe
   completarse al volver las condiciones (proceso nuevo creado por el sistema,
   p.15). Excepción teórica: Force Stop bloquea todo hasta reabrir (p.16).
4. **¿Garantizar ejecución posterior sin Internet?**
   Sí. Aula sin cobertura + "agregar" no puede significar "rehacer la
   selección de 20 alumnos". Debe encolarse con restricción de red y reintentarse
   (caso p.23: reintentar pendiente con red → WorkManager).
5. **¿Inmediata o puede esperar?**
   Híbrida: intento inmediato para feedback rápido en UI (p.23: enviar +
   mostrar confirmación → corrutina) + vía diferida garantizada si falla o la
   pantalla muere. Los alumnos no necesitan el alta en el mismo segundo, pero
   el docente sí necesita la certeza de que se completará.

### OP-2. Programación de mensajes

1. **¿Debe ejecutarse mientras el usuario utiliza la aplicación?**
   El *disparo* sí debe funcionar con la app abierta, pero no depende de ella:
   si el docente está mirando la pantalla a la hora programada, el anuncio debe
   publicarse igual y reflejarse vía `StateFlow` → Compose (p.13).
2. **¿Debe continuar si cambia de pantalla o abandona la aplicación?**
   Sí, obligatoriamente: el escenario normal es programar de noche e irse a
   otra app. Una corrutina atada a cualquier Scope de UI nacería muerta para
   este caso (p.11–12: cada Scope muere con su dueño).
3. **¿Debe ejecutarse si cierra la aplicación?**
   Sí: es el requisito definitorio. "Publícame esto mañana a las 07:00" solo
   tiene sentido si funciona con la app cerrada y el teléfono dormido. Implica
   solicitud persistida (p.15), capaz de crear el proceso al momento de
   ejecutar. Límite honesto: tras Force Stop, nada se ejecuta hasta que el
   usuario reabra (p.16); al reabrir, las programaciones vencidas deben
   reconciliarse (publicar con marca "retrasado" o avisar al docente).
4. **¿Garantizar ejecución posterior sin Internet?**
   Sí, parcialmente: si a las 07:00 no hay red, la publicación debe quedar
   encolada con restricción de conectividad y salir al volver la red, no
   descartarse ni publicarse a medias. La garantía "a la hora exacta Y con red"
   es imposible; el diseño debe elegir qué cede (ver Parte 3).
5. **¿Inmediata o puede esperar?**
   Aquí está el punto teórico central: **la operación es diferida por
   definición, pero exige puntualidad**. Y la teoría es explícita: WorkManager
   *no es un temporizador exacto* (p.18) y creer que ejecuta a la hora indicada
   es un error conceptual frecuente (p.24); Doze y las optimizaciones pueden
   retrasar la ejecución (p.19). Si "alrededor de las 07:00" basta, puede
   esperar a la ventana del sistema; si exige exactitud (inicio de examen), se
   necesita otro mecanismo (ver Parte 3).

---

## Parte 3. Selección del mecanismo tecnológico

### OP-1 → WorkManager `OneTimeWorkRequest` (+ corrutina solo para intento inmediato y feedback)

- **¿Por qué ese mecanismo?** Encaja en los tres criterios p.20–21: trabajo
  diferible (tolera minutos), no perceptible de forma continua (nadie mira una
  notificación de "agregando alumnos" 10 minutos) y que debe sobrevivir a la
  pantalla y al proceso. El intento inmediato se conserva en `viewModelScope`
  para la confirmación rápida (p.23); si la pantalla muere o falla la red, el
  Worker registrado garantiza la entrega (p.14–15).
- **¿Qué comportamiento ofrece?** `Constraints(NetworkType.CONNECTED)` para no
  intentarlo sin red; `BackoffPolicy.EXPONENTIAL` + `Result.retry()` ante
  fallos transitorios (red, 5xx); los IDs seleccionados viajan serializados en
  el `Data` del Worker (responde a p.25: qué datos persisten para reanudar);
  la UI observa el `WorkInfo` para mostrar "agregando…/completado" y refrescar
  la nómina con el badge "Nuevo" al terminar.
- **Limitaciones/consideraciones:** el sistema decide el momento exacto dentro
  de sus ventanas (p.18) → no prometer inmediatez; **idempotencia obligatoria**
  (p.19): como un reintento repite el POST, el backend (`service-invite-add`)
  debe tolerar duplicados (alta idempotente o rechazo limpio de ya-inscritos),
  si no, un retry crea inconsistencias; errores de negocio (validación, 4xx)
  → `Result.failure()` con mensaje, nunca `retry()` infinito; `setExpedited()`
  solo si se necesita urgencia, sabiendo que en Android 12+ tiene cuotas y
  puede degradarse a trabajo normal.

### OP-2 → Decisión en dos niveles (el nivel lo define la puntualidad exigida)

**Nivel 1 — Puntualidad aproximada ("alrededor de la hora"): `OneTimeWorkRequest` con retardo inicial.**

- **¿Por qué?** Si el docente tolera ±minutos, es trabajo diferible persistente
  de libro (p.21): `setInitialDelay(hasta la fecha/hora)` +
  `Constraints(CONNECTED)`, con anuncio+curso serializados en `Data`.
- **Comportamiento:** sobrevive a cierre y reinicio; si a la hora no hay red,
  espera a tenerla en vez de fallar; al publicarse, el backend emite el FCM y
  los estudiantes lo reciben por el flujo existente (`MiFirebaseService`).
- **Limitaciones:** hora inexacta por Doze/optimizaciones (p.19); retardo
  inicial muy largo (días) es frágil conceptualmente aunque funcione; Force
  Stop lo suspende hasta reabrir (p.16).

**Nivel 2 — Puntualidad exacta ("a las 07:00:00"): `AlarmManager` + `BroadcastReceiver` que delega en trabajo inmediato.**

- **¿Por qué?** Porque la teoría prohíbe prometer exactitud con WorkManager
  (p.18, p.24). La API diseñada para "despiértame a esta hora" es `AlarmManager`
  (`setExactAndAllowWhileIdle` para atravesar Doze); el receiver debe ser
  mínimo (p.15: el componente que despierta no hace el trabajo pesado) y
  delegar el POST a un Worker expedito o corrutina de corta duración.
- **Comportamiento:** disparo a la hora exacta incluso dormido; al vencer sin
  red, encadena al Nivel 1 (encolar con `CONNECTED`) en vez de descartar.
- **Limitaciones/consideraciones:** en Android 12+ exige permiso
  `SCHEDULE_EXACT_ALARM` (el usuario puede revocarlo → diseñar fallback al
  Nivel 1 y avisarlo); cada alarma exacta cuesta batería y el sistema/tiendas
  las restringen → usar solo donde la exactitud aporte valor real (inicio de
  examen), no para todo anuncio; Force Stop también bloquea alarmas (p.16) →
  reconciliación de vencidas al reabrir, igual que en Nivel 1.

**Recomendación:** implementar Nivel 1 por defecto para todos los anuncios
programados y reservar Nivel 2 para los marcados "hora exacta" por el docente,
explicando en UI la diferencia. Así se respeta el criterio p.25 (*primero las
garantías, después la API*) en lugar de elegir una API por costumbre (p.24).

### Mecanismo descartado para ambas: Foreground Service

Se evaluó y se descarta con fundamento p.20–21 y p.24: es para trabajo
*continuo y perceptible* (música, navegación, llamada — p.23), exige
notificación persistente, permiso y tipo declarado (Android 14+, y el proyecto
usa targetSdk 36), y desde Android 12 no puede iniciarse libremente desde
background. Ninguna operación lo necesita: el lote es diferible (Worker) y el
disparo programado lo hace el sistema (alarma/push), no un proceso propio
vivo. Un FGS aquí solo añadiría notificación permanente injustificada, gasto
de batería y riesgo de detención por el sistema, sin beneficio funcional.

---

## Resumen de decisión

| Operación | Mecanismo | Rol de corrutinas |
|---|---|---|
| OP-1 Invitación masiva (existente) | `OneTimeWorkRequest` + `Constraints(CONNECTED)` + backoff exponencial; backend idempotente como prerrequisito | Intento inmediato + confirmación en UI; observa `WorkInfo` |
| OP-2 Mensajes programados (futura) | Aproximada: `OneTimeWorkRequest` + `setInitialDelay`; exacta: `AlarmManager` + receiver que delega; reconciliación de vencidas tras Force Stop | Solo reflejar estado (`StateFlow` → Compose); jamás el disparo |
