#import "/components/@unsareport/standard-report/lib.typ": standard-report

#show: standard-report.with(
  pretitle: "ACTIVIDAD",
  title: [EJECUCIÓN EN SEGUNDO PLANO],
  course: "INTRODUCCIÓN AL DESARROLLO DE NUEVAS PLATAFORMAS",
  group: "TURNO B",
  teacher: "ERNESTO MAURO SUAREZ LOPEZ",
  activity_code: "A14",
  authors: (
    "JARA MAMANI, MARIEL ALISSON",
    "MESTAS ZEGARRA, CHRISTIAN RAUL",
    "QUISPE CONDORI, ALVARO RAUL",
    "SEQUEIROS CONDORI, LUIS GUSTAVO",
  ),
)

= Identificación de operaciones

Se identifican dos operaciones candidatas a segundo plano en AlertaUNI: la invitación masiva de estudiantes, ya implementada, y la programación de mensajes y anuncios, propuesta como funcionalidad futura.

== Invitación masiva de estudiantes al curso

- ¿Qué tarea se necesita realizar? Dar de alta en lote a los estudiantes seleccionados mediante InviteStudentsViewModel.addSelected hacia service-invite-add, hasta 20 por lote con validación en el servidor, y actualizar la nómina con la insignia Nuevo.
- ¿En qué momento se ejecuta? Al pulsar agregar en la pantalla InviteStudentsScreen del docente.
- ¿Por qué sería conveniente ejecutarla en segundo plano? El envío del lote tarda y el docente puede cambiar de pantalla o salir de la aplicación mientras se procesa. Actualmente la llamada corre en viewModelScope, en InviteStudentsViewModel.kt línea 93, dentro de un único launch sin reintentos que ante un fallo muestra el mensaje No pudimos agregar. Si la pantalla se destruye, el alcance se cancela y el lote queda en estado desconocido.

El siguiente fragmento muestra el envío actual dentro de viewModelScope, sin registro persistente ni reintentos.

```kotlin
viewModelScope.launch {
    studentRepository.addInvite(
        InviteAddRequest(courseCatalogId = courseCatalogId, userIds = ids)
    ).onSuccess { result ->
        onDone(result.added)
    }.onFailure {
        _error.value = "No pudimos agregar. Inténtalo de nuevo."
    }
}
```

La @fig-op1-actual resume el problema actual: al abandonar la pantalla, el ViewModel se destruye, la corrutina se cancela y no queda constancia de si el lote se aplicó en el servidor.

#figure(
  image("img/op1_actual.png", width: 65%),
  caption: [Flujo actual de invitación masiva con cancelación al destruir la pantalla],
) <fig-op1-actual>

== Programación de mensajes y anuncios

- ¿Qué tarea se necesita realizar? Publicar un anuncio redactado previamente en la fecha y hora elegida por el docente, por ejemplo un recordatorio de examen a las 07:00. Al cumplirse el horario, el sistema ejecuta el POST hacia service-post-add y dispara la notificación Firebase Cloud Messaging, en adelante FCM, a los estudiantes del curso mediante MiFirebaseService. Hoy PostViewModel.sendPost, líneas 111 a 171, solo publica de forma inmediata.
- ¿En qué momento se ejecuta? En dos tiempos: primero al guardar la programación con su fecha, hora y curso, y después al alcanzarse la fecha y hora indicadas, con la aplicación abierta, cerrada o el dispositivo en reposo.
- ¿Por qué sería conveniente ejecutarla en segundo plano? El docente programa el anuncio con antelación y cierra la aplicación. La publicación debe ocurrir a la hora fijada sin depender de una pantalla abierta ni de un proceso activo.

El siguiente fragmento muestra la publicación inmediata actual en PostViewModel, acoplada a viewModelScope.

```kotlin
viewModelScope.launch {
    repository.sendPost(postRequest).onSuccess {
        _postState.value = PostState.Saved
        getPost()
    }.onFailure { error ->
        _postState.value = PostState.UnSaved
        _userMessage.value = "No se pudo publicar el anuncio: ${error.message}"
    }
}
```

= Análisis del comportamiento

Cada operación se evalúa frente a las cinco situaciones de uso para definir sus garantías antes de elegir el mecanismo.

== Invitación masiva

- ¿Debe ejecutarse mientras el usuario utiliza la aplicación? Sí. La acción parte de la pantalla y el docente espera confirmación rápida en la nómina y en un aviso emergente.
- ¿Debe continuar si el usuario cambia de pantalla o abandona la aplicación? Sí. Navegar fuera destruye el ViewModel y cancela el viewModelScope. Una vez confirmada la selección de hasta 20 estudiantes, la orden debe completarse aunque el docente salga de esa vista.
- ¿Debe ejecutarse incluso si el usuario cierra la aplicación? Sí, de forma diferida y garantizada. Si el docente cierra la aplicación, el sistema debe completar el envío en un proceso nuevo cuando se cumplan las condiciones, salvo que exista un Force Stop.
- ¿Es necesario garantizar su ejecución posterior si no hay conexión a Internet? Sí. Si el docente pulsa agregar sin cobertura, el lote debe encolarse con restricción de red y reintentarse al volver la conexión para evitar que pierda la selección o repita el proceso.
- ¿Debe ejecutarse inmediatamente o puede esperar? Admite un enfoque híbrido: un intento inmediato en corrutina da respuesta rápida si hay red y pantalla abierta, mientras una vía diferida garantizada cubre caídas de red o cierre de la aplicación.

== Programación de mensajes

- ¿Debe ejecutarse mientras el usuario utiliza la aplicación? Sí. Si el docente está viendo la aplicación a la hora programada, el anuncio se publica igual y la interfaz de usuario, en adelante UI, se actualiza mediante StateFlow hacia Compose.
- ¿Debe continuar si el usuario cambia de pantalla o abandona la aplicación? Sí. Lo habitual es programar el anuncio y pasar a otra aplicación o apagar la pantalla; una corrutina ligada a la UI se cancelaría de inmediato.
- ¿Debe ejecutarse incluso si el usuario cierra la aplicación? Sí. Programar un aviso para las 07:00 requiere que el sistema despierte la operación en un proceso nuevo aunque la aplicación esté cerrada y el teléfono en reposo. Tras un Force Stop nada se ejecuta hasta reabrir la aplicación, momento en que deben reconciliarse las programaciones vencidas.
- ¿Es necesario garantizar su ejecución posterior si no hay conexión a Internet? Sí. Si a la hora programada no hay red, el sistema debe marcar la publicación como pendiente para enviarla en cuanto vuelva la conectividad e informar el retraso si corresponde.
- ¿Debe ejecutarse inmediatamente o puede esperar? Se ejecuta en un momento futuro específico y requiere puntualidad exacta en el disparo, por ejemplo al inicio de una evaluación.

= Selección del mecanismo tecnológico

De acuerdo con el comportamiento requerido, se selecciona WorkManager para la invitación masiva y AlarmManager para la programación de mensajes.

== Invitación masiva

- ¿Por qué se eligió este mecanismo? Se elige OneTimeWorkRequest de WorkManager, conservando la corrutina en viewModelScope solo para el intento inmediato. La operación es diferible, no necesita una notificación continua en barra de estado y debe sobrevivir al cierre de la pantalla y del proceso.
- ¿Qué comportamiento ofrece que resulta adecuado para la operación? Permite definir Constraints con NetworkType.CONNECTED para esperar conectividad, aplicar BackoffPolicy con espera exponencial mediante Result.retry ante fallos de red o errores 5xx, y pasar los identificadores en el Data del Worker. Además, la UI observa WorkInfo para mostrar el progreso y refrescar la nómina con la insignia Nuevo al finalizar.
- ¿Qué limitaciones o consideraciones deben tenerse en cuenta? El sistema decide la ventana exacta de ejecución, por lo que no garantiza inmediatez absoluta tras un fallo. Como los reintentos repiten la petición, el endpoint service-invite-add debe ser idempotente para evitar duplicados o inconsistencias. Los errores de validación o respuestas 4xx deben devolver Result.failure sin reintentar. El uso de setExpedited queda sujeto a cuotas en Android 12 y superiores.

La @fig-op1-diseno ilustra el flujo propuesto con intento inmediato en corrutina y respaldo garantizado en WorkManager.

#figure(
  image("img/op1_diseno.png", width: 85%),
  caption: [Diseño propuesto para la invitación masiva con intento inmediato y Worker garantizado],
) <fig-op1-diseno>

Para implementar este respaldo, el Worker recibe los identificadores del curso y de los estudiantes en inputData, invoca studentRepository.addInvite y decide si la tarea finaliza o se reintenta según el resultado.

```kotlin
@HiltWorker
class InviteStudentsWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val studentRepository: StudentRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val courseId = inputData.getString("courseCatalogId") ?: return Result.failure()
        val ids = inputData.getStringArray("userIds")?.toList() ?: return Result.failure()

        return studentRepository.addInvite(
            InviteAddRequest(courseCatalogId = courseId, userIds = ids)
        ).fold(
            onSuccess = { Result.success() },
            onFailure = { error ->
                if (error is IOException) Result.retry() else Result.failure()
            }
        )
    }
}
```

Desde InviteStudentsViewModel, cuando el intento inmediato falla por red o la pantalla se cierra antes de completar la llamada, se encola la solicitud con restricción de conectividad y espera exponencial.

```kotlin
val constraints = Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)
    .build()

val request = OneTimeWorkRequestBuilder<InviteStudentsWorker>()
    .setInputData(workDataOf("courseCatalogId" to courseCatalogId, "userIds" to ids.toTypedArray()))
    .setConstraints(constraints)
    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
    .build()

WorkManager.getInstance(context).enqueue(request)
```

== Programación de mensajes

- ¿Por qué se eligió este mecanismo? Se elige AlarmManager porque la operación exige disparar el anuncio a una hora exacta elegida por el docente, incluso con el dispositivo en reposo y la aplicación cerrada.
- ¿Qué comportamiento ofrece que resulta adecuado para la operación? El método setExactAndAllowWhileIdle despierta un BroadcastReceiver en el instante programado atravesando el modo Doze. El receptor delega el POST a service-post-add en una corrutina de corta duración usando goAsync, guardando los datos del anuncio de forma local.
- ¿Qué limitaciones o consideraciones deben tenerse en cuenta? Desde Android 12 se requiere el permiso SCHEDULE_EXACT_ALARM, que el usuario puede revocar desde los ajustes, por lo que la aplicación debe verificarlo y avisar al docente si falta. Además, las alarmas no persisten automáticamente tras un reinicio del dispositivo ni tras un Force Stop: es necesario registrar un receptor para BOOT_COMPLETED que reprograme las alarmas pendientes.

La @fig-op2-diseno resume el flujo propuesto con AlarmManager y BroadcastReceiver.

#figure(
  image("img/op2_diseno.png", width: 65%),
  caption: [Diseño propuesto para la programación de anuncios con AlarmManager],
) <fig-op2-diseno>

Al guardar la programación, se registra la alarma exacta con el identificador del borrador o anuncio local para que el sistema despierte la aplicación en la fecha elegida.

```kotlin
val intent = Intent(context, ScheduledPostReceiver::class.java)
    .putExtra("scheduledPostId", scheduledPost.id)

val pendingIntent = PendingIntent.getBroadcast(
    context,
    scheduledPost.id.toInt(),
    intent,
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)

alarmManager.setExactAndAllowWhileIdle(
    AlarmManager.RTC_WAKEUP,
    scheduledPost.triggerAtMillis,
    pendingIntent
)
```

Cuando la alarma se dispara, ScheduledPostReceiver usa goAsync para ejecutar el envío en segundo plano sin bloquear el hilo principal y libera el receptor al terminar.

```kotlin
@AndroidEntryPoint
class ScheduledPostReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: PostRepository
    @Inject lateinit var scheduledPostDao: ScheduledPostDao

    override fun onReceive(context: Context, intent: Intent) {
        val postId = intent.getLongExtra("scheduledPostId", -1L)
        if (postId == -1L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val post = scheduledPostDao.getById(postId) ?: return@launch
                repository.sendPost(post.toPostRequest())
                    .onSuccess { scheduledPostDao.markSent(postId) }
                    .onFailure { scheduledPostDao.markPendingRetry(postId) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
```
