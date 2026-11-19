---
version: 1
slug: "java-com-example-congreso-mainactivity-kt-470f5036"
primary_target: "app/src/main/java/com/example/congreso/MainActivity.kt"
related_targets: []
---

# Brief: Registro (MainActivity)

Scope: pantalla única de registro + confirmación. Mode: operate. Visitor: asistente que se autorregistra desde su celular, con prisa moderada.
Job: completar 8 campos válidos y ver confirmación con resumen. Constraints: offline-first (Room), IME sin ocultar campos ni botón, targets ≥48dp, ES-pe.

## Direction contract

THESIS: Cada registro es un boleto numerado de talonario: papel, folio rojo y talón desprendible. Rehúsa el formulario Material genérico con indicador lineal mudo.

OWN-WORLD: Fondo papel cálido, tinta azul-negra, rojo foliadora solo para folio/progreso/acción primaria; numerales tabulares mono para folio y «n de 8»; perforado y muescas solo en tarjeta de progreso y talón de confirmación.

STORY: El asistente entiende qué falta con una mirada al contador, confía porque cada sección declara su estado, y termina con un talón (folio = id real) que acredita su inscripción.

FIRST VIEWPORT: App bar «Registro» + folio; tarjeta flotante de progreso «5 de 8» con barra y faltantes; secciones Datos personales / Ubigeo / Asistencia con punto de estado; botón «Registrar asistencia» fijo sobre el IME.

FORM: Columna M3 de una pantalla, code-led, Material 3 nativo tematizado (roles, escala tipográfica, elevación tonal). seed:1fcb5b6391583048

SIGNATURE: La foliadora: el progreso es un folio vivo que al confirmar se convierte en el talón de acreditación.
