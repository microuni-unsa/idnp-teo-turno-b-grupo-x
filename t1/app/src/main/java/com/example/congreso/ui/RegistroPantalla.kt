package com.example.congreso.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.congreso.data.Registro
import com.example.congreso.ui.theme.EstadoCompleto
import com.example.congreso.ui.theme.EstadoParcial
import com.example.congreso.ui.theme.EstadoVacio
import com.example.congreso.ui.theme.FolioStyle

private const val TOTAL_CAMPOS = 8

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
                onValor = vm::cambiarNombres,
                onSiguiente = { foco.moveFocus(FocusDirection.Down) },
            )
            CampoTexto(
                etiqueta = "Apellidos",
                valor = vm.formulario.apellidos,
                error = vm.errores.apellidos,
                enabled = !guardando,
                siguiente = true,
                onValor = vm::cambiarApellidos,
                onSiguiente = { foco.moveFocus(FocusDirection.Down) },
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
                onElegir = vm::elegirDepartamento,
            )
            CampoLista(
                etiqueta = "Provincia",
                valor = vm.formulario.provincia,
                opciones = vm.provinciasDisponibles,
                error = vm.errores.provincia,
                enabled = !guardando && vm.formulario.departamento.isNotBlank(),
                marcador = "Selecciona…",
                conBusqueda = true,
                onElegir = vm::elegirProvincia,
            )
            CampoLista(
                etiqueta = "Distrito",
                valor = vm.formulario.distrito,
                opciones = vm.distritosDisponibles,
                error = vm.errores.distrito,
                enabled = !guardando && vm.formulario.provincia.isNotBlank(),
                marcador = "Selecciona…",
                conBusqueda = true,
                onElegir = vm::elegirDistrito,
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
                onValor = vm::cambiarDireccion,
                onSiguiente = { foco.clearFocus() },
            )
            CampoLista(
                etiqueta = "Grupo sanguíneo",
                valor = vm.formulario.grupoSanguineo,
                opciones = vm.grupos,
                error = vm.errores.grupoSanguineo,
                enabled = !guardando,
                marcador = "Selecciona…",
                conBusqueda = false,
                onElegir = vm::elegirGrupo,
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
                onElegir = vm::elegirTipo,
            )
            vm.errores.tipo?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        Surface(color = Color.Transparent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                val listo = vm.camposCompletos == TOTAL_CAMPOS
                Button(
                    onClick = vm::registrar,
                    enabled = !guardando,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = if (!listo) ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) else ButtonDefaults.buttonColors(),
                ) {
                    if (guardando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Guardando…")
                    } else {
                        Text("Registrar asistencia")
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaProgreso(completos: Int) {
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
                Text(
                    text = "$completos de $TOTAL_CAMPOS",
                    style = FolioStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { completos / TOTAL_CAMPOS.toFloat() },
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
                color = MaterialTheme.colorScheme.primary,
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
    val punto = when {
        completos == total -> EstadoCompleto
        completos == 0 -> EstadoVacio
        else -> EstadoParcial
    }
    Row(
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(punto),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$completos/$total",
            style = FolioStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CampoTexto(
    etiqueta: String,
    valor: String,
    error: String?,
    enabled: Boolean,
    siguiente: Boolean,
    onValor: (String) -> Unit,
    onSiguiente: () -> Unit,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValor,
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        enabled = enabled,
        singleLine = true,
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
            .padding(bottom = 8.dp),
    )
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
    onElegir: (String) -> Unit,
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
    ExposedDropdownMenuBox(
        expanded = abierto && enabled,
        onExpandedChange = { if (enabled) abierto = it },
        modifier = Modifier.padding(bottom = 8.dp),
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
            supportingText = error?.let { { Text(it) } },
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            trailingIcon = {
                if (conBusqueda && (consulta.isNotEmpty() || valor.isNotBlank())) {
                    IconButton(
                        onClick = {
                            consulta = ""
                            onElegir("")
                        }
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Limpiar selección")
                    }
                } else {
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
    onElegir: (String) -> Unit,
) {
    val borde = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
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
