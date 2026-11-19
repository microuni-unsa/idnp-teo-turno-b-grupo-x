package com.example.congreso.data

object Catalogos {
    val gruposSanguineos = listOf("O−", "O+", "A−", "A+", "B−", "B+", "AB−", "AB+")
    val tipos = listOf("Profesional", "Estudiante", "General")
}

object Validacion {
    fun nombres(valor: String): String? = textoPersona(valor, "nombres")
    fun apellidos(valor: String): String? = textoPersona(valor, "apellidos")

    fun direccion(valor: String): String? = when {
        valor.isBlank() -> "Ingresa tu dirección."
        valor.trim().length < 5 -> "La dirección es muy corta."
        else -> null
    }

    fun seleccion(valor: String, campo: String): String? =
        if (valor.isBlank()) "Selecciona $campo." else null

    fun tipo(valor: String): String? =
        if (valor !in Catalogos.tipos) "Elige tu tipo de asistente." else null

    fun grupo(valor: String): String? =
        if (valor !in Catalogos.gruposSanguineos) "Elige tu grupo sanguíneo." else null

    private fun textoPersona(valor: String, campo: String): String? = when {
        valor.isBlank() -> "Ingresa tus $campo."
        valor.trim().length < 2 -> "Tus $campo son muy cortos."
        valor.any { it.isDigit() } -> "Tus $campo no deben tener números."
        else -> null
    }
}
