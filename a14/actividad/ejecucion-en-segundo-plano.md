# Actividad: Ejecución en segundo plano en AlertaUNI, Project Group B2

El marco teórico es el documento CONT3 2026B IDNP TEMA13 - Background Task de Suárez López, citado por página. La evidencia de código es el proyecto AlertaUNI, aplicación de comunicación académica entre docentes y estudiantes cuyo backend usa Supabase Edge Functions. Las rutas de código se indican relativas a Project-Group-B2/AlertaUNI/app/src/main/java/com/erns/alertauni/.

## Fundamentos aplicados

- El trabajo en segundo plano no equivale a ejecutar en otro hilo: se trata de trabajo fuera del flujo visible de la interfaz de usuario (UI), p. 3.
- Corrutina, hilo y trabajo persistente son tres conceptos distintos, p. 4: la corrutina es trabajo suspendible, el hilo es el lugar donde se ejecuta y el trabajo persistente es una solicitud registrada para que Android la programe. El Dispatcher decide dónde se ejecuta y el Scope decide cuánto vive, p. 9.
- El proceso no es lo mismo que la UI, p. 5: la Activity puede morir sin que muera el proceso, y el proceso puede morir aunque el trabajo de WorkManager siga registrado.
- El viewModelScope se cancela al destruirse el ViewModel, p. 12: todo lo que viva en ese alcance muere con la pantalla.
- La corrutina resulta insuficiente cuando el trabajo debe quedar registrado, p. 14: si el proceso termina, la corrutina desaparece. WorkManager persiste la solicitud en lugar de mantener un hilo esperando, p. 15.
- La expresión app cerrada tiene tres significados, p. 16: aplicación en segundo plano con proceso vivo, proceso eliminado con el trabajo conservado por WorkManager, y Force Stop, la detención forzada desde los ajustes, que bloquea trabajos y alarmas hasta reabrir.
- WorkManager ofrece ejecución eventual y confiable, no un temporizador exacto, p. 18; admite reintentos con backoff y exige trabajo idempotente, p. 19.
- WorkManager frente a Foreground Service, p. 20: trabajo diferible y persistente frente a trabajo continuo y perceptible con notificación. Que un servicio esté en primer plano no significa que su Activity esté visible, p. 24.
- En el caso de mensajería académica, p. 23, enviar y confirmar corresponde a una corrutina, reintentar lo pendiente con red corresponde a WorkManager y recibir mensajes nuevos corresponde a notificaciones push con Firebase Cloud Messaging (FCM).
- Antes de programar conviene responder las preguntas de diseño de la página 25: qué pasa si el usuario navega, si pulsa Home, si muere el proceso; si el trabajo urge o puede esperar; si el usuario debe saber que sigue activo; y qué datos persisten para reanudar.

## Parte 1. Identificación de operaciones

### OP-1. Invitación masiva de estudiantes al curso, operación existente

La tarea consiste en dar de alta en lote a los estudiantes seleccionados mediante InviteStudentsViewModel.addSelected hacia service-invite-add, hasta 20 por lote con validación en el backend, y reflejar la nómina actualizada con la insignia Nuevo. Se ejecuta al pulsar agregar en InviteStudentsScreen, pantalla del docente.

El traslado a segundo plano se justifica porque el lote tarda y el docente puede salir de la pantalla o de la aplicación mientras se procesa. Hoy el envío vive en el viewModelScope, en InviteStudentsViewModel.kt línea 93, con un único launch sin reintento que ante un fallo solo asigna a _error el mensaje No pudimos agregar... Al destruirse la pantalla ese alcance se cancela y el lote queda en estado desconocido, pues pudo o no haberse aplicado en el servidor, sin nada recuperable ni reintentable. El trabajo ya fue ordenado y debe completarse solo.

### OP-2. Programación de mensajes y anuncios, funcionalidad futura

La programación de anuncios es una funcionalidad futura: el repositorio actual solo publica de forma inmediata mediante PostViewModel.sendPost, líneas 73 a 96, hacia service-post-add, y los estudiantes reciben los avisos mediante MiFirebaseService. La programación reutiliza ese mismo POST y solo cambia el momento del disparo.

La tarea consiste en publicar un anuncio ya redactado en la fecha y hora elegida por el docente, por ejemplo un recordatorio de examen a las 07:00. Llegado el momento, el sistema ejecuta el POST a service-post-add y dispara la notificación FCM a los estudiantes del curso.

La ejecución ocurre en dos tiempos. Primero, al guardar la programación, que persiste el anuncio con su fecha, hora y curso. Después, al cumplirse la fecha y hora, con la aplicación en cualquier estado, incluso cerrada o con el dispositivo dormido.

El segundo plano se justifica porque el docente programa y cierra la aplicación: nadie abrirá AlertaUNI a las 07:00 para pulsar publicar. Es el caso que la teoría distingue en las páginas 14 y 15, donde el trabajo debe quedar registrado para ejecutarse más adelante sin pantalla, sin sesión y posiblemente sin proceso vivo.

## Parte 2. Análisis del comportamiento

### OP-1. Invitación masiva

1. ¿Debe ejecutarse mientras el usuario utiliza la aplicación? Sí: nace de una acción en pantalla y el docente espera confirmación en la nómina y en un aviso emergente. El intento inicial es trabajo de UI.
2. ¿Debe continuar si el usuario cambia de pantalla o abandona la aplicación? Sí. Hoy, navegar fuera destruye el ViewModel y cancela el viewModelScope, p. 12, con lo que el lote queda en estado desconocido. Añadir 20 alumnos es una orden ya dada y cancelarla por navegar equivale a perder trabajo del usuario.
3. ¿Debe ejecutarse incluso si el usuario cierra la aplicación? Sí, en modo garantizado pero diferido. Si el docente cierra la aplicación, el lote debe completarse cuando vuelvan las condiciones, en un proceso nuevo creado por el sistema, p. 15. La excepción es el Force Stop, que bloquea todo hasta reabrir, p. 16.
4. ¿Es necesario garantizar la ejecución posterior si no hay Internet? Sí. Un aula sin cobertura combinada con pulsar agregar no puede obligar a rehacer la selección de 20 alumnos. El lote debe encolarse con restricción de red y reintentarse, que es el caso de reintentar lo pendiente con red mediante WorkManager, p. 23.
5. ¿La operación debe ejecutarse inmediatamente o puede esperar? La respuesta es híbrida: un intento inmediato da confirmación rápida en la UI, pues enviar y mostrar confirmación corresponde a una corrutina, p. 23, y una vía diferida garantizada cubre el fallo de red o la muerte de la pantalla. Los alumnos no necesitan el alta en el mismo segundo, pero el docente necesita la certeza de que se completará.

### OP-2. Programación de mensajes

1. ¿Debe ejecutarse mientras el usuario utiliza la aplicación? El disparo debe funcionar con la aplicación abierta, pero no depende de ella: si el docente mira la pantalla a la hora programada, el anuncio se publica igual y se refleja mediante StateFlow hacia Compose, p. 13.
2. ¿Debe continuar si el usuario cambia de pantalla o abandona la aplicación? Sí, obligatoriamente: el escenario normal es programar de noche e irse a otra aplicación. Una corrutina atada a cualquier Scope de UI nacería muerta para este caso, pues cada Scope muere con su dueño, p. 11-12.
3. ¿Debe ejecutarse si el usuario cierra la aplicación? Sí, pues es el requisito definitorio: el pedido "Publícame esto mañana a las 07:00" solo tiene sentido si funciona con la aplicación cerrada y el teléfono dormido. Eso implica una solicitud persistida, p. 15, capaz de crear el proceso al momento de ejecutar. Como límite, tras un Force Stop nada se ejecuta hasta que el usuario reabra, p. 16; al reabrir, las programaciones vencidas deben reconciliarse, sea publicándolas con la marca de retrasado o avisando al docente.
4. ¿Es necesario garantizar la ejecución posterior si no hay Internet? Sí, parcialmente: si a las 07:00 no hay red, la publicación debe quedar encolada con restricción de conectividad y salir al volver la red, en lugar de descartarse o publicarse a medias. La garantía de hora exacta y red a la vez es imposible, así que el diseño debe elegir qué cede, como se detalla en la Parte 3.
5. ¿La operación debe ejecutarse inmediatamente o puede esperar? El punto teórico central es que la operación es diferida por definición pero exige puntualidad. La teoría es explícita: WorkManager no es un temporizador exacto, p. 18, y creer que ejecuta a la hora indicada es un error conceptual frecuente, p. 24; Doze y las optimizaciones del sistema pueden retrasar la ejecución, p. 19. Si basta con publicar alrededor de las 07:00, la operación puede esperar a la ventana del sistema; si exige exactitud, como el inicio de un examen, se necesita otro mecanismo, detallado en la Parte 3.

## Parte 3. Selección del mecanismo tecnológico

### OP-1: OneTimeWorkRequest de WorkManager con corrutina solo para el intento inmediato

La elección encaja en los tres criterios de las páginas 20 y 21: trabajo diferible que tolera minutos, no perceptible de forma continua, pues nadie mira 10 minutos una notificación de agregando alumnos, y capaz de sobrevivir a la pantalla y al proceso. El intento inmediato se conserva en el viewModelScope para la confirmación rápida, p. 23; si la pantalla muere o falla la red, el Worker registrado garantiza la entrega, p. 14-15.

El mecanismo ofrece Constraints con NetworkType.CONNECTED para no intentarlo sin red, BackoffPolicy con espera exponencial y Result.retry ante fallos transitorios de red o errores 5xx; los identificadores seleccionados viajan serializados en el Data del Worker, que son los datos que persisten para reanudar según la página 25. La UI observa el WorkInfo para mostrar el estado de agregando o completado y refresca la nómina con la insignia Nuevo al terminar.

Como limitaciones, el sistema decide el momento exacto dentro de sus ventanas, p. 18, así que no cabe prometer inmediatez. La idempotencia es obligatoria, p. 19: como un reintento repite el POST, el backend en service-invite-add debe tolerar duplicados, sea con alta idempotente o con rechazo limpio de los ya inscritos; de lo contrario, un reintento crea inconsistencias. Los errores de negocio, como fallos de validación o respuestas 4xx, devuelven Result.failure con mensaje y nunca un reintento infinito. El método setExpedited solo conviene si se necesita urgencia, sabiendo que en Android 12 y superiores tiene cuotas y puede degradarse a trabajo normal.

### OP-2: decisión en dos niveles según la puntualidad exigida

El primer nivel cubre la puntualidad aproximada, publicar alrededor de la hora, con OneTimeWorkRequest y retardo inicial. Si el docente tolera unos minutos de margen, se trata del trabajo diferible persistente de libro, p. 21: setInitialDelay hasta la fecha y hora con Constraints de conexión, y anuncio y curso serializados en Data. Este nivel sobrevive al cierre y al reinicio; si a la hora no hay red, espera a tenerla en vez de fallar; al publicarse, el backend emite el FCM y los estudiantes lo reciben por el flujo existente de MiFirebaseService. Sus límites son la hora inexacta por Doze y las optimizaciones, p. 19, la fragilidad conceptual de un retardo inicial muy largo aunque funcione, y que el Force Stop lo suspende hasta reabrir, p. 16.

El segundo nivel cubre la puntualidad exacta, publicar a las 07:00:00, con AlarmManager y un BroadcastReceiver que delega en trabajo inmediato. La teoría prohíbe prometer exactitud con WorkManager, p. 18 y 24, y la interfaz de programación (API) diseñada para despertar a una hora es AlarmManager, con setExactAndAllowWhileIdle para atravesar Doze. El receiver debe ser mínimo, pues el componente que despierta no hace el trabajo pesado, p. 15, y delega el POST en un Worker expedito o en una corrutina de corta duración. El disparo ocurre a la hora exacta incluso dormido, y al vencer sin red encadena al primer nivel, encolando con restricción de conexión en vez de descartar.

Este nivel exige en Android 12 y superiores el permiso SCHEDULE_EXACT_ALARM, que el usuario puede revocar, por lo que conviene avisar al docente y degradar al primer nivel en ese caso. Cada alarma exacta cuesta batería y el sistema y las tiendas las restringen, así que solo compensa donde la exactitud aporte valor real, como el inicio de un examen, y no para todo anuncio. El Force Stop también bloquea las alarmas, p. 16, de modo que al reabrir corresponde la misma reconciliación de vencidas del primer nivel.

La recomendación es implementar el primer nivel por defecto para todos los anuncios programados y reservar el segundo para los marcados con hora exacta por el docente, explicando la diferencia en la UI. Así se respetan primero las garantías y después la elección de API, p. 25, en lugar de elegir una API por costumbre, p. 24.

### Mecanismo descartado para ambas operaciones: Foreground Service

Se evaluó y se descarta con fundamento en las páginas 20, 21 y 24: sirve para trabajo continuo y perceptible como la música, la navegación o las llamadas, p. 23, y exige notificación persistente, permiso y tipo declarado en Android 14 y superiores, mientras el proyecto usa targetSdk 36; además, desde Android 12 no puede iniciarse libremente desde el segundo plano. Ninguna operación lo necesita: el lote es diferible y corresponde a un Worker, y el disparo programado lo hace el sistema mediante alarma o push, no un proceso propio vivo. Un servicio en primer plano aquí solo añadiría una notificación permanente injustificada, gasto de batería y riesgo de detención por el sistema, sin beneficio funcional.

## Resumen de decisión

| Operación | Mecanismo | Rol de corrutinas |
|---|---|---|
| OP-1 Invitación masiva, existente | OneTimeWorkRequest con Constraints de conexión y backoff exponencial; backend idempotente como prerrequisito | Intento inmediato y confirmación en UI; observa el WorkInfo |
| OP-2 Mensajes programados, futura | Puntualidad aproximada: OneTimeWorkRequest con retardo inicial; puntualidad exacta: AlarmManager con receiver que delega; reconciliación de vencidas tras Force Stop | Solo reflejar estado mediante StateFlow hacia Compose; nunca el disparo |
