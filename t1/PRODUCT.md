# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Asistente a un congreso que se autorregistra desde su propio celular Android. Llena el formulario una sola vez, con prisa moderada (fila de ingreso o registro previo al evento) y espera confirmación inmediata de que quedó inscrito.

## Product Purpose

App sencilla "Congreso" para registrar asistentes al congreso. El asistente ingresa datos personales, ubigeo, dirección, grupo sanguíneo y tipo de asistente; la app valida, guarda localmente en Room y muestra confirmación con el resumen del registrado. Éxito = formulario completado sin errores ni confusión, registro persistido y confirmación visible.

Alcance deliberado: solo la interfaz de registro (formulario + confirmación). Sin lista de inscritos, sin búsqueda, sin backend.

## Positioning

Registro congresal offline-first en una sola pantalla nativa: ubigeo peruano en cascada departamento → provincia → distrito que garantiza datos consistentes sin conexión, con persistencia local Room inmediata.

## Operating Context

Formulario de registro de una sola pantalla con desplazamiento, usado en el celular del propio asistente, posiblemente con conectividad intermitente en el recinto del evento. Campos: nombres, apellidos, departamento, provincia, distrito, dirección, grupo sanguíneo, tipo (profesional / estudiante / general). Estructura fija: cabecera con folio + barra flotante de progreso (n de 8 + barra lineal, sin subtítulo de faltantes) persistente sobre el desplazamiento; botón de envío fijo que cambia de color mientras el formulario está incompleto. Los desplegables de ubigeo llevan búsqueda; tipo de asistente es grupo segmentado excluyente. El teclado (IME) debe convivir sin ocultar el campo activo ni el botón; el contenido respeta barras de sistema (status + navegación).

## Capabilities and Constraints

- Formulario de registro con los 8 campos confirmados: nombres, apellidos, departamento, provincia, distrito, dirección, grupo sanguíneo, tipo de asistente.
- Barra flotante de progreso de llenado: contador n/8 + barra lineal, persistente sobre el formulario sin cubrir campos ni el botón de envío.
- Ubigeo en cascada con catálogo Perú completo (25 departamentos, provincias y distritos): provincia depende de departamento, distrito depende de provincia; cambiar un nivel superior reinicia los inferiores.
- Tipo de asistente: selector de 3 opciones excluyentes (profesional / estudiante / general).
- Grupo sanguíneo: opciones cerradas (O−, O+, A−, A+, B−, B+, AB−, AB+).
- Validación por campo con mensajes en español antes de guardar; sin guardado parcial inválido.
- Persistencia local con Room (KSP); confirmación con resumen del registrado tras guardar + acción "Registrar otro"; sin edición posterior.
- Tono de bienvenida: la confirmación se siente como acreditación al congreso, verificable de un vistazo.
- Stack existente (no negociable en este init): Kotlin + Jetpack Compose Material 3, `com.example.congreso`, minSdk 24, single-activity (MainActivity).
- Material Design 3 gobierna estructura, navegación e interacción; edge-to-edge con window insets (barras de sistema + IME).
- Sin backend, sin lista de inscritos, sin exportación de datos.
- Sin decidir: política de datos duplicados.

## Brand Commitments

Nombre de app existente: "Congreso" (`@string/app_name`). Sin compromisos de voz, assets ni identidad más allá del scaffold actual. Español (Perú) en todo el copy de la interfaz. Tono de bienvenida al congreso: registrarse culmina en una acreditación verificable de un vistazo.

## Evidence on Hand

Scaffold Android funcional en `t1/` (Gradle + Compose Material 3, placeholder `Greeting` en `MainActivity.kt`); sin contenido real, testimonios, logos ni datos de asistentes. Nada que preservar visualmente; nada que fabricar como prueba social.

## Product Principles

1. Una pantalla, cero desvíos: todo el registro ocurre en un solo flujo lineal sin navegación secundaria.
2. Datos consistentes sin conexión: el ubigeo en cascada y las listas cerradas eliminan entradas inválidas en origen.
3. Confirmación explícita: ningún registro termina sin resumen visible que el asistente pueda verificar.
4. Offline-first real: Room persiste antes de confirmar; la red nunca bloquea el registro.

## Accessibility & Inclusion

Público general peruano en celulares propios: targets táctiles ≥ 48 dp, tipos en `sp` que respeten escala de fuente del sistema, errores asociados a su campo y legibles con TalkBack, contraste Material 3 en tema claro y oscuro.
