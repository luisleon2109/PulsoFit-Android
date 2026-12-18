package com.pulsofit.app.ui.settings

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsofit.app.PulsoFitApp
import com.pulsofit.app.data.Ajustes
import com.pulsofit.app.ui.common.Tarjeta
import com.pulsofit.app.ui.common.TituloSeccion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = (app as PulsoFitApp).repo

    val ajustes: StateFlow<Ajustes> =
        repo.prefs.ajustes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Ajustes())

    fun guardarPerfil(altura: Int, peso: Float, meta: Int) {
        viewModelScope.launch { repo.prefs.guardarPerfil(altura, peso, meta) }
    }

    fun setTema(v: Boolean) { viewModelScope.launch { repo.prefs.setTemaOscuro(v) } }
    fun setVibracion(v: Boolean) { viewModelScope.launch { repo.prefs.setVibracion(v) } }
    fun setSonido(v: Boolean) { viewModelScope.launch { repo.prefs.setSonido(v) } }

    fun exportar(uri: Uri, resultado: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = try {
                val json = repo.exportarJson()
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: error("No se pudo abrir el archivo")
                }
                true
            } catch (_: Exception) {
                false
            }
            resultado(ok)
        }
    }

    fun reiniciar(alTerminar: () -> Unit) {
        viewModelScope.launch {
            repo.reiniciarDatos()
            alTerminar()
        }
    }
}

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel()) {
    val a by vm.ajustes.collectAsStateWithLifecycle()
    val ctx = LocalContext.current

    var altura by remember(a.alturaCm) { mutableStateOf(a.alturaCm.toString()) }
    var peso by remember(a.pesoKg) { mutableStateOf("%.1f".format(a.pesoKg).replace(',', '.')) }
    var meta by remember(a.metaAguaMl) { mutableStateOf(a.metaAguaMl.toString()) }
    var confirmarReinicio by remember { mutableStateOf(false) }

    val lanzadorExportar = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            vm.exportar(uri) { ok ->
                Toast.makeText(ctx, if (ok) "Respaldo guardado" else "No se pudo guardar el respaldo", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Ajustes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Tarjeta(Modifier.fillMaxWidth()) {
            TituloSeccion("Perfil local")
            OutlinedTextField(
                altura, { altura = it.filter(Char::isDigit).take(3) },
                label = { Text("Altura (cm)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                peso, { peso = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                label = { Text("Peso actual (kg)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                meta, { meta = it.filter(Char::isDigit).take(5) },
                label = { Text("Meta diaria de agua (ml)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val h = altura.toIntOrNull()?.takeIf { it in 80..250 }
                    val p = peso.replace(',', '.').toFloatOrNull()?.takeIf { it in 20f..400f }
                    val m = meta.toIntOrNull()?.takeIf { it in 500..10000 }
                    if (h == null || p == null || m == null) {
                        Toast.makeText(ctx, "Revisa los valores (altura 80–250, peso 20–400, agua 500–10000)", Toast.LENGTH_LONG).show()
                    } else {
                        vm.guardarPerfil(h, p, m)
                        Toast.makeText(ctx, "Perfil guardado", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar perfil") }
        }

        Tarjeta(Modifier.fillMaxWidth()) {
            TituloSeccion("Apariencia y temporizador")
            FilaSwitch("Tema oscuro", a.temaOscuro, vm::setTema)
            FilaSwitch("Vibración del temporizador", a.vibracion, vm::setVibracion)
            FilaSwitch("Sonido del temporizador", a.sonido, vm::setSonido)
        }

        Tarjeta(Modifier.fillMaxWidth()) {
            TituloSeccion("Datos")
            Text(
                "Todo se guarda solo en tu dispositivo. La app no usa internet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = { lanzadorExportar.launch("pulsofit_respaldo.json") }, modifier = Modifier.fillMaxWidth()) {
                Text("Exportar respaldo JSON")
            }
            OutlinedButton(
                onClick = { confirmarReinicio = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Reiniciar datos", color = MaterialTheme.colorScheme.error) }
        }
    }

    if (confirmarReinicio) {
        AlertDialog(
            onDismissRequest = { confirmarReinicio = false },
            title = { Text("Reiniciar datos") },
            text = { Text("Se borrarán sesiones, agua, peso y rutinas personalizadas, y se restaurarán los ejercicios y rutinas iniciales. No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarReinicio = false
                    vm.reiniciar { Toast.makeText(ctx, "Datos reiniciados", Toast.LENGTH_SHORT).show() }
                }) { Text("Reiniciar") }
            },
            dismissButton = { TextButton(onClick = { confirmarReinicio = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FilaSwitch(titulo: String, valor: Boolean, cambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, modifier = Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = cambio)
    }
}
