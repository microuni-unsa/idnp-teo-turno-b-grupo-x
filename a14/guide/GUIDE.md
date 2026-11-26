

## ACTIVIDAD EJECUCION EN SEGUNDO PLANO

## OBJETIVO
Analizar  las  funcionalidades  del  aplicativo  e  identificar  qué  operaciones  pueden  o
necesitan ejecutarse en segundo plano, determinando qué mecanismo de Android sería
el más apropiado para cada caso.

## DESARROLLO DE LA ACTIVIDAD
Parte 1. Identificación de operaciones
Analicen las funcionalidades actuales y futuras del aplicativo e identifiquen al menos 2
operaciones que podrían ejecutarse en segundo plano.
Por ejemplo:
- Envío y recepción de mensajes.
- Notificaciones de nuevos mensajes.
- Carga y descarga de archivos e imágenes.
- Sincronización de conversaciones.
- Actualización de información del usuario.
- Recuperación de mensajes pendientes.
- Otras operaciones que consideren necesarias.
Para cada operación, describan brevemente:
- ¿Qué tarea se necesita realizar?
- ¿En qué momento se ejecuta?
- ¿Por qué sería conveniente ejecutarla en segundo plano?

Parte 2. Análisis del comportamiento
Para cada operación identificada, analicen las siguientes situaciones:
- ¿La operación debe ejecutarse mientras el usuario utiliza la aplicación?
- ¿Debe  continuar  ejecutándose  si  el  usuario  cambia  de  pantalla  o  abandona  la
aplicación?
- ¿Debe ejecutarse incluso si el usuario cierra la aplicación?
- ¿Es  necesario  garantizar  que  la  operación  se  ejecute  posteriormente  si  el
dispositivo no tiene conexión a Internet?

- ¿La operación debe ejecutarse inmediatamente o puede esperar?
Justifiquen sus respuestas.

Parte 3. Selección del mecanismo tecnológico
Considerando  las  características  de  cada  operación,  determinen  qué  mecanismo  de
Android sería apropiado:
- Kotlin Coroutines.
- WorkManager.
- Foreground Service.
- Otros mecanismos de Android, si lo consideran necesario.

Para cada selección, expliquen:
- ¿Por qué eligieron ese mecanismo?
- ¿Qué comportamiento ofrece que resulta adecuado para la operación?
- ¿Qué limitaciones o consideraciones deben tener en cuenta?
