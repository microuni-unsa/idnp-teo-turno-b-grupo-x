package com.example.congreso.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.congreso.data.Registro
import com.example.congreso.ui.theme.EstadoCompleto
import com.example.congreso.ui.theme.EstadoParcial
import com.example.congreso.ui.theme.EstadoVacio
import com.example.congreso.ui.theme.FolioStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TOTAL_CAMPOS = 8

/** Segundos que un check de campo permanece visible antes de desvanecerse. */
private const val CHECK_VISIBLE_MS = 1800L

/** Clave única de error por campo para detectar nuevos errores tras pulsar Registrar. */
private fun claveError(vararg errores: String?): Int = errores.filterNotNull().hashCode()

@Composable
fun RegistroPantalla(vm: RegistroViewModel = viewModel()) {
    val snackbar = remember { SnackbarHostState() }
    val fallo = (vm.envio as? EstadoEnvio.Fallo)?.mensaje
    LaunchedEffect(fallo) {
        if (fallo != null) {
            snackbar.showSnackbar(fallo)
            vm.reintentar()
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        when (val estado = vm.envio) {
            is EstadoEnvio.Confirmado ->
                ConfirmacionTalón(
                    folio = estado.folio,
                    registro = estado.registro,
                    onRegistrarOtro = vm::registrarOtro,
                    modifier = Modifier.padding(padding),
                )
            else ->
                FormularioRegistro(
                    vm = vm,
                    guardando = estado == EstadoEnvio.Guardando,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun FormularioRegistro(
    vm: RegistroViewModel,
    guardando: Boolean,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val foco = LocalFocusManager.current
    val alcance = rememberCoroutineScope()

    // Solicitudes de scroll por campo: tras un intento fallido, el primer campo
    // con error se trae a la vista.
    val vistaNombres = remember { BringIntoViewRequester() }
    val vistaApellidos = remember { BringIntoViewRequester() }
    val vistaDepartamento = remember { BringIntoViewRequester() }
    val vistaProvincia = remember { BringIntoViewRequester() }
    val vistaDistrito = remember { BringIntoViewRequester() }
    val vistaDireccion = remember { BringIntoViewRequester() }
    val vistaGrupo = remember { BringIntoViewRequester() }
    val vistaTipo = remember { BringIntoViewRequester() }

    LaunchedEffect(vm.intentosFallidos) {
        if (vm.intentosFallidos == 0) return@LaunchedEffect
        val e = vm.errores
        val primero = listOf(
            e.nombres to vistaNombres,
            e.apellidos to vistaApellidos,
            e.departamento to vistaDepartamento,
            e.provincia to vistaProvincia,
            e.distrito to vistaDistrito,
            e.direccion to vistaDireccion,
            e.grupoSanguineo to vistaGrupo,
            e.tipo to vistaTipo,
        ).firstOrNull { it.first != null }?.second
        primero?.bringIntoView()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Registro", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "CONGRESO",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            TarjetaProgreso(completos = vm.camposCompletos)
            Spacer(Modifier.height(12.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp),
        ) {
            EncabezadoSeccion(
                titulo = "Datos personales",
                completos = listOf(vm.formulario.nombres, vm.formulario.apellidos).count { it.isNotBlank() },
                total = 2,
            )
            CampoTexto(
                etiqueta = "Nombres",
                valor = vm.formulario.nombres,
                error = vm.errores.nombres,
                enabled = !guardando,
                siguiente = true,
                vista = vistaNombres,
                onValor = vm::cambiarNombres,
                onSiguiente = {
                    foco.moveFocus(FocusDirection.Down)
                    alcance.launch { vistaApellidos.bringIntoView() }
                },
            )
            CampoTexto(
                etiqueta = "Apellidos",
                valor = vm.formulario.apellidos,
                error = vm.errores.apellidos,
                enabled = !guardando,
                siguiente = true,
                vista = vistaApellidos,
                onValor = vm::cambiarApellidos,
                onSiguiente = {
                    foco.moveFocus(FocusDirection.Down)
                    alcance.launch { vistaDepartamento.bringIntoView() }
                },
            )

            EncabezadoSeccion(
                titulo = "Ubigeo",
                completos = listOf(vm.formulario.departamento, vm.formulario.provincia, vm.formulario.distrito)
                    .count { it.isNotBlank() },
                total = 3,
            )
            CampoLista(
                etiqueta = "Departamento",
                valor = vm.formulario.departamento,
                opciones = vm.catalogo.map { it.nombre },
                error = vm.errores.departamento,
                enabled = !guardando && vm.catalogo.isNotEmpty(),
                marcador = if (vm.catalogo.isEmpty()) "Cargando ubigeo…" else "Selecciona…",
                conBusqueda = true,
                vista = vistaDepartamento,
                onElegir = vm::elegirDepartamento,
                onElegido = { alcance.launch { vistaProvincia.bringIntoView() } },
            )
            CampoLista(
                etiqueta = "Provincia",
                valor = vm.formulario.provincia,
                opciones = vm.provinciasDisponibles,
                error = vm.errores.provincia,
                enabled = !guardando && vm.formulario.departamento.isNotBlank(),
                marcador = "Selecciona…",
                conBusqueda = true,
                vista = vistaProvincia,
                onElegir = vm::elegirProvincia,
                onElegido = { alcance.launch { vistaDistrito.bringIntoView() } },
            )
            CampoLista(
                etiqueta = "Distrito",
                valor = vm.formulario.distrito,
                opciones = vm.distritosDisponibles,
                error = vm.errores.distrito,
                enabled = !guardando && vm.formulario.provincia.isNotBlank(),
                marcador = "Selecciona…",
                conBusqueda = true,
                vista = vistaDistrito,
                onElegir = vm::elegirDistrito,
                onElegido = { alcance.launch { vistaDireccion.bringIntoView() } },
            )

            EncabezadoSeccion(
                titulo = "Asistencia",
                completos = listOf(vm.formulario.direccion, vm.formulario.grupoSanguineo, vm.formulario.tipo)
                    .count { it.isNotBlank() },
                total = 3,
            )
            CampoTexto(
                etiqueta = "Dirección",
                valor = vm.formulario.direccion,
                error = vm.errores.direccion,
                enabled = !guardando,
                siguiente = false,
                vista = vistaDireccion,
                onValor = vm::cambiarDireccion,
                onSiguiente = {
                    foco.clearFocus()
                    alcance.launch { vistaGrupo.bringIntoView() }
                },
            )
            CampoLista(
                etiqueta = "Grupo sanguíneo",
                valor = vm.formulario.grupoSanguineo,
                opciones = vm.grupos,
                error = vm.errores.grupoSanguineo,
                enabled = !guardando,
                marcador = "Selecciona…",
                conBusqueda = false,
                vista = vistaGrupo,
                onElegir = vm::elegirGrupo,
                onElegido = { alcance.launch { vistaTipo.bringIntoView() } },
            )
            Text(
                text = "Tipo de asistente",
                style = MaterialTheme.typography.labelLarge,
                color = if (vm.errores.tipo != null) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            SelectorTipo(
                opciones = vm.tipos,
                elegido = vm.formulario.tipo,
                enabled = !guardando,
                error = vm.errores.tipo != null,
                claveError = claveError(vm.errores.tipo),
                vista = vistaTipo,
                onElegir = vm::elegirTipo,
            )
            MensajeError(
                texto = vm.errores.tipo,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
        Surface(color = Color.Transparent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                BotonRegistrar(
                    listo = vm.camposCompletos == TOTAL_CAMPOS,
                    guardando = guardando,
                    onClick = vm::registrar,
                )
            }
        }
    }
}

@Composable
private fun TarjetaProgreso(completos: Int) {
    // Muelle físico: la barra rebasa ligeramente antes de asentarse.
    val avance by animateFloatAsState(
        targetValue = completos / TOTAL_CAMPOS.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "avance",
    )
    val colorBarra by animateColorAsState(
        targetValue = when (completos) {
            TOTAL_CAMPOS -> EstadoCompleto
            0 -> MaterialTheme.colorScheme.primary
            else -> EstadoParcial
        },
        label = "colorBarra",
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Has completado", style = MaterialTheme.typography.bodyMedium)
                // Contador rodante: el dígito entra desde abajo al cambiar.
                AnimatedContent(
                    targetState = completos,
                    transitionSpec = {
                        slideInVertically { it } + fadeIn() togetherWith
                            slideOutVertically { -it } + fadeOut()
                    },
                    label = "contador",
                ) { n ->
                    Text(
                        text = "$n de $TOTAL_CAMPOS",
                        style = FolioStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { avance },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .semantics {
                        progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(
                            current = completos.toFloat(),
                            range = 0f..TOTAL_CAMPOS.toFloat(),
                            steps = TOTAL_CAMPOS - 1,
                        )
                        contentDescription = "Progreso de llenado: $completos de $TOTAL_CAMPOS campos"
                    },
                color = colorBarra,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

@Composable
private fun LineaPerforada() {
    val color = MaterialTheme.colorScheme.outline
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp),
    ) {
        drawLine(
            color = color,
            start = Offset(0f, 1.dp.toPx() / 2),
            end = Offset(size.width, 1.dp.toPx() / 2),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f)),
        )
    }
}

@Composable
private fun EncabezadoSeccion(titulo: String, completos: Int, total: Int) {
    val completa = completos == total
    val punto by animateColorAsState(
        targetValue = when {
            completa -> EstadoCompleto
            completos == 0 -> EstadoVacio
            else -> EstadoParcial
        },
        label = "puntoSeccion",
    )
    val diametro by animateDpAsState(
        targetValue = if (completa) 18.dp else 10.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "insigniaSeccion",
    )
    Row(
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Check que aparece con fade al completar la sección; el tamaño anima el contenedor.
        val checkAlfa by animateFloatAsState(
            targetValue = if (completa) 1f else 0f,
            label = "checkSeccion",
        )
        Box(
            modifier = Modifier
                .size(diametro)
                .clip(CircleShape)
                .background(punto),
            contentAlignment = Alignment.Center,
        ) {
            if (checkAlfa > 0f) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Sección completa",
                    tint = Color.White,
                    modifier = Modifier
                        .size(12.dp)
                        .alpha(checkAlfa),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        AnimatedContent(
            targetState = completos,
            transitionSpec = {
                slideInVertically { it } + fadeIn() togetherWith
                    slideOutVertically { -it } + fadeOut()
            },
            label = "fraccionSeccion",
        ) { n ->
            Text(
                text = "$n/$total",
                style = FolioStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Campo de texto con: sacudida al aparecer un error, check dibujado que se
 * desvanece al validar, y auto-scroll al recibir foco.
 */
@Composable
private fun CampoTexto(
    etiqueta: String,
    valor: String,
    error: String?,
    enabled: Boolean,
    siguiente: Boolean,
    vista: BringIntoViewRequester,
    onValor: (String) -> Unit,
    onSiguiente: () -> Unit,
) {
    val alcance = rememberCoroutineScope()
    val sacudida = remember { Animatable(0f) }
    val clave = claveError(error)
    LaunchedEffect(clave) {
        if (error != null) {
            sacudida.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 420
                    0f at 0
                    -14f at 60
                    12f at 130
                    -9f at 200
                    6f at 270
                    -3f at 340
                    0f at 420
                },
            )
        }
    }
    Box(
        modifier = Modifier
            .bringIntoViewRequester(vista)
            .offset { IntOffset(sacudida.value.toInt(), 0) },
    ) {
        OutlinedTextField(
            value = valor,
            onValueChange = onValor,
            label = { Text(etiqueta) },
            isError = error != null,
            supportingText = error?.let { { MensajeError(it) } },
            enabled = enabled,
            singleLine = true,
            trailingIcon = {
                CheckCampo(visible = valor.isNotBlank() && error == null)
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                keyboardType = KeyboardType.Text,
                imeAction = if (siguiente) ImeAction.Next else ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onNext = { onSiguiente() },
                onDone = { onSiguiente() },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .onFocusChanged {
                    if (it.isFocused) alcance.launch { vista.bringIntoView() }
                },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoLista(
    etiqueta: String,
    valor: String,
    opciones: List<String>,
    error: String?,
    enabled: Boolean,
    marcador: String,
    conBusqueda: Boolean,
    vista: BringIntoViewRequester,
    onElegir: (String) -> Unit,
    onElegido: () -> Unit,
) {
    var abierto by remember(valor, opciones) { mutableStateOf(false) }
    var consulta by remember(abierto, valor) { mutableStateOf(valor) }
    val filtradas by remember(opciones, consulta) {
        derivedStateOf {
            val q = consulta.trim()
            if (!conBusqueda || q.isEmpty() || q == valor) opciones
            else opciones.filter { it.contains(q, ignoreCase = true) }
        }
    }
    val sacudida = remember { Animatable(0f) }
    val clave = claveError(error)
    LaunchedEffect(clave) {
        if (error != null) {
            sacudida.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 420
                    0f at 0
                    -14f at 60
                    12f at 130
                    -9f at 200
                    6f at 270
                    -3f at 340
                    0f at 420
                },
            )
        }
    }
    ExposedDropdownMenuBox(
        expanded = abierto && enabled,
        onExpandedChange = { if (enabled) abierto = it },
        modifier = Modifier
            .padding(bottom = 8.dp)
            .bringIntoViewRequester(vista)
            .offset { IntOffset(sacudida.value.toInt(), 0) },
    ) {
        OutlinedTextField(
            value = if (conBusqueda) consulta else valor.ifBlank { marcador },
            onValueChange = {
                if (!conBusqueda) return@OutlinedTextField
                consulta = it
                abierto = true
            },
            readOnly = !conBusqueda,
            label = { Text(etiqueta) },
            placeholder = if (conBusqueda && valor.isBlank()) {
                { Text("Buscar…") }
            } else null,
            isError = error != null,
            supportingText = error?.let { { MensajeError(it) } },
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            trailingIcon = {
                when {
                    conBusqueda && (consulta.isNotEmpty() || valor.isNotBlank()) ->
                        IconButton(
                            onClick = {
                                consulta = ""
                                onElegir("")
                            }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Limpiar selección")
                        }
                    valor.isNotBlank() && error == null ->
                        CheckCampo(visible = true)
                    else ->
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto && enabled)
                }
            },
            colors = if (valor.isBlank()) ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                unfocusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) else ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(
                    if (conBusqueda) ExposedDropdownMenuAnchorType.PrimaryEditable
                    else ExposedDropdownMenuAnchorType.PrimaryNotEditable
                )
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = abierto && enabled,
            onDismissRequest = { abierto = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            if (filtradas.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            "Sin resultados para “$consulta”.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {},
                    enabled = false,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            } else {
                filtradas.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion) },
                        onClick = {
                            abierto = false
                            onElegir(opcion)
                            onElegido()
                        },
                        trailingIcon = if (opcion == valor) {
                            { Icon(Icons.Filled.Check, contentDescription = "Seleccionado") }
                        } else null,
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorTipo(
    opciones: List<String>,
    elegido: String,
    enabled: Boolean,
    error: Boolean,
    claveError: Int,
    vista: BringIntoViewRequester,
    onElegir: (String) -> Unit,
) {
    val sacudida = remember { Animatable(0f) }
    LaunchedEffect(claveError) {
        if (error) {
            sacudida.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 420
                    0f at 0
                    -14f at 60
                    12f at 130
                    -9f at 200
                    6f at 270
                    -3f at 340
                    0f at 420
                },
            )
        }
    }
    val borde = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(vista)
            .offset { IntOffset(sacudida.value.toInt(), 0) },
    ) {
        opciones.forEachIndexed { i, opcion ->
            SegmentedButton(
                selected = opcion == elegido,
                onClick = { onElegir(opcion) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index = i, count = opciones.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                    activeBorderColor = MaterialTheme.colorScheme.primary,
                    inactiveBorderColor = borde,
                ),
                icon = {},
                label = {
                    Text(
                        text = opcion,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

/**
 * Mensaje de error que se despliega con expansión vertical; aparece y
 * desaparece sin saltos de layout.
 */
@Composable
private fun MensajeError(texto: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = texto != null,
        enter = expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        ) + fadeIn(),
        exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(120)),
        label = "mensajeError",
    ) {
        Text(
            text = texto.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = modifier,
        )
    }
}

/**
 * Check que se dibuja trazo a trazo al validar el campo y se desvanece tras
 * [CHECK_VISIBLE_MS]. Decorativo: el mensaje de error lleva la información.
 */
@Composable
private fun CheckCampo(visible: Boolean) {
    var mostrado by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            mostrado = true
            delay(CHECK_VISIBLE_MS)
            mostrado = false
        } else {
            mostrado = false
        }
    }
    AnimatedVisibility(
        visible = mostrado,
        enter = fadeIn(animationSpec = tween(150)),
        exit = fadeOut(animationSpec = tween(300)),
        label = "checkCampo",
    ) {
        TrazoCheck()
    }
}

@Composable
private fun TrazoCheck() {
    val avance by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 380, easing = LinearEasing),
        label = "trazoCheck",
    )
    val color = EstadoCompleto
    Canvas(Modifier.size(24.dp)) {
        val marca = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.55f)
            lineTo(size.width * 0.44f, size.height * 0.74f)
            lineTo(size.width * 0.78f, size.height * 0.28f)
        }
        val medida = PathMeasure()
        medida.setPath(marca, false)
        val visible = Path()
        medida.getSegment(0f, medida.length * avance, visible, true)
        drawPath(
            path = visible,
            color = color,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

/**
 * Botón de envío con color animado (gris→primario), elevación que crece al
 * estar listo y contenido con crossfade entre estados.
 */
@Composable
private fun BotonRegistrar(listo: Boolean, guardando: Boolean, onClick: () -> Unit) {
    val contenedor by animateColorAsState(
        targetValue = if (listo) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        label = "botonContenedor",
    )
    val contenido by animateColorAsState(
        targetValue = if (listo) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "botonContenido",
    )
    val elevacion by animateDpAsState(
        targetValue = if (listo && !guardando) 4.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "botonElevacion",
    )
    Button(
        onClick = onClick,
        enabled = !guardando,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = elevacion),
        colors = ButtonDefaults.buttonColors(
            containerColor = contenedor,
            contentColor = contenido,
            disabledContainerColor = contenedor,
            disabledContentColor = contenido,
        ),
    ) {
        AnimatedContent(
            targetState = guardando,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "botonEstado",
        ) { ocupado ->
            if (ocupado) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Guardando…")
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedVisibility(visible = listo, label = "botonCheck") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                    Text("Registrar asistencia")
                }
            }
        }
    }
}

@Composable
private fun ConfirmacionTalón(
    folio: Long,
    registro: Registro,
    onRegistrarOtro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Bienvenido al congreso",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "Tu inscripción quedó registrada",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Talón de inscripción", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Nº ${folio.toString().padStart(4, '0')}",
                        style = FolioStyle,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                LineaPerforada()
                Spacer(Modifier.height(12.dp))
                FilaTalon("Nombre", "${registro.nombres} ${registro.apellidos}")
                FilaTalon("Ubigeo", "${registro.distrito}, ${registro.provincia} · ${registro.departamento}")
                FilaTalon("Dirección", registro.direccion)
                FilaTalon("Grupo sanguíneo", registro.grupoSanguineo)
                Spacer(Modifier.height(8.dp))
                SuggestionChip(
                    onClick = {},
                    label = { Text(registro.tipo) },
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                )
                Spacer(Modifier.height(4.dp))
                LineaPerforada()
                Text(
                    text = "Muestra este talón en el ingreso.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        OutlinedButton(
            onClick = onRegistrarOtro,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.primary,
            ),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        ) {
            Text("Registrar otro asistente")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FilaTalon(etiqueta: String, valor: String) {
    Column(Modifier.padding(bottom = 10.dp)) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = valor, style = MaterialTheme.typography.bodyLarge)
    }
}
