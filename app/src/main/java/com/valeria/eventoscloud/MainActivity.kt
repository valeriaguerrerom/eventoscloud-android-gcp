package com.valeria.eventoscloud

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.valeria.eventoscloud.data.Evento
import com.valeria.eventoscloud.data.TipoEvento
import com.valeria.eventoscloud.ui.EstadoUi
import com.valeria.eventoscloud.ui.EventosViewModel
import java.text.SimpleDateFormat
import java.util.Locale

private val Azul = Color(0xFF0B2A4A)
private val Verde = Color(0xFF2E7D32)
private val Ambar = Color(0xFFB26A00)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Azul, secondary = Color(0xFF2F6FBF))) {
                Surface(Modifier.fillMaxSize()) { AppEventos() }
            }
        }
    }
}

@Composable
fun AppEventos(vm: EventosViewModel = viewModel()) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let { snackbar.showSnackbar(it); vm.limpiarMensaje() }
    }
    if (estado.sesionIniciada) PantallaEventos(estado, vm, snackbar) else PantallaLogin(estado, vm, snackbar)
}

@Composable
fun PantallaLogin(estado: EstadoUi, vm: EventosViewModel, snackbar: SnackbarHostState) {
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(28.dp).testTag("pantalla_login"),
            verticalArrangement = Arrangement.Center,
        ) {
            Text("EventosCloud", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Azul)
            Text("Registro de eventos sincronizado con Google Cloud", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(28.dp))
            OutlinedTextField(
                value = correo, onValueChange = { correo = it }, label = { Text("Correo") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth().testTag("campo_correo"),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = clave, onValueChange = { clave = it }, label = { Text("Contraseña") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth().testTag("campo_clave"),
            )
            Spacer(Modifier.height(20.dp))
            if (estado.cargando) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            } else {
                Button(onClick = { vm.entrar(correo, clave, crear = false) }, modifier = Modifier.fillMaxWidth().testTag("boton_entrar")) {
                    Text("Iniciar sesión")
                }
                OutlinedButton(onClick = { vm.entrar(correo, clave, crear = true) }, modifier = Modifier.fillMaxWidth().testTag("boton_crear_cuenta")) {
                    Text("Crear cuenta")
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Autenticación con Firebase Authentication. Los datos se guardan en Cloud Firestore.",
                style = MaterialTheme.typography.bodySmall, color = Color.Gray,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaEventos(estado: EstadoUi, vm: EventosViewModel, snackbar: SnackbarHostState) {
    var tipo by rememberSaveable { mutableStateOf(TipoEvento.INCIDENTE) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var sede by rememberSaveable { mutableStateOf("Sede Pasto") }
    var critico by rememberSaveable { mutableStateOf(false) }
    val pendientes = estado.eventos.count { it.pendiente }
    val foco = LocalFocusManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Column { Text("EventosCloud"); Text(estado.correo, style = MaterialTheme.typography.bodySmall) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Azul, titleContentColor = Color.White, actionIconContentColor = Color.White),
                actions = { IconButton(onClick = vm::salir) { Icon(Icons.Filled.Logout, contentDescription = "Cerrar sesión") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag("pantalla_eventos"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = if (estado.sinConexion) Color(0xFFFFF4D6) else Color(0xFFE8F3EA))) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (estado.sinConexion) Icons.Filled.CloudOff else Icons.Filled.CloudDone, null,
                            tint = if (estado.sinConexion) Ambar else Verde,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (estado.sinConexion) "Sin conexión" else "Conectado a Cloud Firestore", fontWeight = FontWeight.Bold)
                            Text("$pendientes pendiente(s) de sincronizar", style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("contador_pendientes"))
                        }
                        Text("Modo sin conexión", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.width(6.dp))
                        Switch(checked = estado.sinConexion, onCheckedChange = vm::cambiarModoSinConexion, modifier = Modifier.testTag("switch_sin_conexion"))
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(14.dp)) {
                        Text("Registrar evento", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TipoEvento.entries.forEach { t ->
                                FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t.etiqueta) }, modifier = Modifier.testTag("tipo_${t.clave}"))
                            }
                        }
                        OutlinedTextField(titulo, { titulo = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("campo_titulo"))
                        OutlinedTextField(descripcion, { descripcion = it }, label = { Text("Descripción") }, minLines = 2, modifier = Modifier.fillMaxWidth().testTag("campo_descripcion"))
                        OutlinedTextField(sede, { sede = it }, label = { Text("Sede") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("campo_sede"))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = critico, onCheckedChange = { critico = it }, modifier = Modifier.testTag("check_critico"))
                            Text("Prioridad crítica")
                        }
                        Button(
                            onClick = {
                                if (vm.registrar(tipo, titulo, descripcion, sede, critico)) { titulo = ""; descripcion = ""; critico = false; foco.clearFocus() }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("boton_guardar"),
                        ) { Text("Guardar evento") }
                    }
                }
            }
            item { Text("Mis eventos (${estado.eventos.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(estado.eventos, key = { it.id }) { TarjetaEvento(it) }
        }
    }
}

private val formatoFecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "CO"))

@Composable
fun TarjetaEvento(e: Evento) {
    Card(Modifier.fillMaxWidth().testTag("evento_${e.titulo}")) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(e.titulo, fontWeight = FontWeight.Bold)
                Text("${e.tipo.etiqueta} · ${e.sede} · ${formatoFecha.format(e.creadoEnDispositivo)}", style = MaterialTheme.typography.bodySmall)
                if (e.descripcion.isNotBlank()) Text(e.descripcion, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                if (e.critico) Text("Crítico", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    if (e.pendiente) Icons.Filled.CloudUpload else Icons.Filled.CloudDone, null,
                    tint = if (e.pendiente) Ambar else Verde, modifier = Modifier.size(22.dp),
                )
                Text(
                    if (e.pendiente) "Pendiente" else "Sincronizado",
                    style = MaterialTheme.typography.labelSmall, color = if (e.pendiente) Ambar else Verde,
                )
            }
        }
    }
}
