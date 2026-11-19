package com.example.congreso.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.congreso.data.Catalogos
import com.example.congreso.data.CongresoDb
import com.example.congreso.data.Departamento
import com.example.congreso.data.Registro
import com.example.congreso.data.Ubigeo
import com.example.congreso.data.Validacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RegistroUi(
    val nombres: String = "",
    val apellidos: String = "",
    val departamento: String = "",
    val provincia: String = "",
    val distrito: String = "",
    val direccion: String = "",
    val grupoSanguineo: String = "",
    val tipo: String = "",
)

data class ErroresUi(
    val nombres: String? = null,
    val apellidos: String? = null,
    val departamento: String? = null,
    val provincia: String? = null,
    val distrito: String? = null,
    val direccion: String? = null,
    val grupoSanguineo: String? = null,
    val tipo: String? = null,
) {
    val hayAlguno: Boolean
        get() = listOf(
            nombres, apellidos, departamento, provincia,
            distrito, direccion, grupoSanguineo, tipo,
        ).any { it != null }
}

sealed interface EstadoEnvio {
    data object Listo : EstadoEnvio
    data object Guardando : EstadoEnvio
    data class Confirmado(val folio: Long, val registro: Registro) : EstadoEnvio
    data class Fallo(val mensaje: String) : EstadoEnvio
}

class RegistroViewModel(app: Application) : AndroidViewModel(app) {
    var formulario by mutableStateOf(RegistroUi())
        private set
    var errores by mutableStateOf(ErroresUi())
        private set
    var envio by mutableStateOf<EstadoEnvio>(EstadoEnvio.Listo)
        private set
    var intentosFallidos by mutableStateOf(0)
        private set
    var catalogo by mutableStateOf<List<Departamento>>(emptyList())
        private set

    val grupos: List<String> = Catalogos.gruposSanguineos
    val tipos: List<String> = Catalogos.tipos

    init {
        viewModelScope.launch {
            catalogo = withContext(Dispatchers.IO) { Ubigeo.cargar(getApplication()) }
        }
    }

    val provinciasDisponibles: List<String>
        get() = catalogo.firstOrNull { it.nombre == formulario.departamento }
            ?.provincias.orEmpty().map { it.nombre }

    val distritosDisponibles: List<String>
        get() = catalogo.firstOrNull { it.nombre == formulario.departamento }
            ?.provincias?.firstOrNull { it.nombre == formulario.provincia }
            ?.distritos.orEmpty()

    val camposCompletos: Int
        get() = listOf(
            formulario.nombres.isNotBlank(),
            formulario.apellidos.isNotBlank(),
            formulario.departamento.isNotBlank(),
            formulario.provincia.isNotBlank(),
            formulario.distrito.isNotBlank(),
            formulario.direccion.isNotBlank(),
            formulario.grupoSanguineo.isNotBlank(),
            formulario.tipo.isNotBlank(),
        ).count { it }

    fun cambiarNombres(v: String) { formulario = formulario.copy(nombres = v); revalidarSiHayErrores(::validarTextos) }
    fun cambiarApellidos(v: String) { formulario = formulario.copy(apellidos = v); revalidarSiHayErrores(::validarTextos) }
    fun cambiarDireccion(v: String) { formulario = formulario.copy(direccion = v); revalidarSiHayErrores(::validarTextos) }

    fun elegirDepartamento(v: String) {
        if (v == formulario.departamento) return
        formulario = formulario.copy(departamento = v, provincia = "", distrito = "")
        revalidarSiHayErrores(::validarUbigeo)
    }

    fun elegirProvincia(v: String) {
        if (v == formulario.provincia) return
        formulario = formulario.copy(provincia = v, distrito = "")
        revalidarSiHayErrores(::validarUbigeo)
    }

    fun elegirDistrito(v: String) {
        formulario = formulario.copy(distrito = v)
        revalidarSiHayErrores(::validarUbigeo)
    }

    fun elegirGrupo(v: String) { formulario = formulario.copy(grupoSanguineo = v); revalidarSiHayErrores(::validarListas) }
    fun elegirTipo(v: String) { formulario = formulario.copy(tipo = v); revalidarSiHayErrores(::validarListas) }

    fun registrar() {
        val e = ErroresUi(
            nombres = Validacion.nombres(formulario.nombres),
            apellidos = Validacion.apellidos(formulario.apellidos),
            departamento = Validacion.seleccion(formulario.departamento, "tu departamento"),
            provincia = Validacion.seleccion(formulario.provincia, "tu provincia"),
            distrito = Validacion.seleccion(formulario.distrito, "tu distrito"),
            direccion = Validacion.direccion(formulario.direccion),
            grupoSanguineo = Validacion.grupo(formulario.grupoSanguineo),
            tipo = Validacion.tipo(formulario.tipo),
        )
        errores = e
        if (e.hayAlguno) {
            intentosFallidos++
            return
        }
        envio = EstadoEnvio.Guardando
        val f = formulario
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    CongresoDb.obtener(getApplication()).registros().insertar(
                        Registro(
                            nombres = f.nombres.trim(),
                            apellidos = f.apellidos.trim(),
                            departamento = f.departamento,
                            provincia = f.provincia,
                            distrito = f.distrito,
                            direccion = f.direccion.trim(),
                            grupoSanguineo = f.grupoSanguineo,
                            tipo = f.tipo,
                        ),
                    )
                }
            }.onSuccess { id ->
                envio = EstadoEnvio.Confirmado(
                    folio = id,
                    registro = Registro(
                        id = id,
                        nombres = f.nombres.trim(),
                        apellidos = f.apellidos.trim(),
                        departamento = f.departamento,
                        provincia = f.provincia,
                        distrito = f.distrito,
                        direccion = f.direccion.trim(),
                        grupoSanguineo = f.grupoSanguineo,
                        tipo = f.tipo,
                    ),
                )
            }.onFailure {
                envio = EstadoEnvio.Fallo("No se pudo guardar. Revisa tu espacio e inténtalo de nuevo.")
            }
        }
    }

    fun reintentar() {
        envio = EstadoEnvio.Listo
    }

    fun registrarOtro() {
        formulario = RegistroUi()
        errores = ErroresUi()
        envio = EstadoEnvio.Listo
        intentosFallidos = 0
    }

    private fun revalidarSiHayErrores(validar: () -> Unit) {
        if (errores.hayAlguno) validar()
    }

    private fun validarTextos() {
        errores = errores.copy(
            nombres = Validacion.nombres(formulario.nombres),
            apellidos = Validacion.apellidos(formulario.apellidos),
            direccion = Validacion.direccion(formulario.direccion),
        )
    }

    private fun validarUbigeo() {
        errores = errores.copy(
            departamento = Validacion.seleccion(formulario.departamento, "tu departamento"),
            provincia = Validacion.seleccion(formulario.provincia, "tu provincia"),
            distrito = Validacion.seleccion(formulario.distrito, "tu distrito"),
        )
    }

    private fun validarListas() {
        errores = errores.copy(
            grupoSanguineo = Validacion.grupo(formulario.grupoSanguineo),
            tipo = Validacion.tipo(formulario.tipo),
        )
    }
}
