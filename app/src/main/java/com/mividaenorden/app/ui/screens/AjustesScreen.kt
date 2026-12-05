package com.mividaenorden.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mividaenorden.app.data.AppData
import com.mividaenorden.app.ui.components.AppCard
import com.mividaenorden.app.ui.theme.LocalAppPalette

@Composable
fun AjustesScreen(
    data: AppData,
    onUpdateUsername: (String) -> Unit,
    onUpdateAppStyle: (String) -> Unit,
    onUpdateAccentColor: (String) -> Unit,
    onUpdateDefaultWorkoutMinutes: (Int) -> Unit,
    onToggleSmartDayLock: (Boolean) -> Unit,
    onResetWeeklyRoutine: () -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean
) {
    val p = LocalAppPalette.current
    val context = LocalContext.current

    var showProfileDialog by remember { mutableStateOf(false) }
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showPreferencesDialog by remember { mutableStateOf(false) }
    var showDataDialog by remember { mutableStateOf(false) }
    var showRoutineDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Ajustes",
                color = p.textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Profile block
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(p.accent, Color(0xFF3B82F6))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = data.settings.username,
                    color = p.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = p.accentSoft,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showProfileDialog = true }
                ) {
                    Text(
                        text = "Editar perfil",
                        color = p.accentBright,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Estilo de la app
        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                SettingsRowItem(
                    icon = Icons.Rounded.Smartphone,
                    title = "Estilo de la app",
                    trailingText = data.settings.appStyle,
                    onClick = {
                        val next = if (data.settings.appStyle == "Clásico") "Compacto" else "Clásico"
                        onUpdateAppStyle(next)
                    }
                )
            }
        }

        // Main grouped settings card
        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                SettingsRowItem(
                    icon = Icons.Rounded.Palette,
                    title = "Apariencia",
                    onClick = { showAppearanceDialog = true }
                )
                HorizontalDivider(color = p.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.Tune,
                    title = "Preferencias",
                    trailingText = "${data.settings.defaultWorkoutMinutes} min",
                    onClick = { showPreferencesDialog = true }
                )
                HorizontalDivider(color = p.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.FitnessCenter,
                    title = "Mi rutina semanal",
                    onClick = { showRoutineDialog = true }
                )
                HorizontalDivider(color = p.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.Storage,
                    title = "Datos",
                    onClick = { showDataDialog = true }
                )
                HorizontalDivider(color = p.border, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.FavoriteBorder,
                    title = "Apoyo",
                    onClick = {
                        Toast.makeText(
                            context,
                            "¡Gracias por entrenar con constancia!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }

        // Acerca de esta app
        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                SettingsRowItem(
                    icon = Icons.Rounded.Info,
                    title = "Acerca de esta app",
                    onClick = { showAboutDialog = true }
                )
            }
        }
    }

    if (showProfileDialog) {
        var nameInput by remember { mutableStateOf(data.settings.username) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = p.card,
            title = { Text("Editar perfil", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Tu nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateUsername(nameInput)
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent)
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showAppearanceDialog) {
        val accents = listOf(
            "crimson_black" to ("Negro & Rojo Intenso" to Color(0xFFEF233C)),
            "purple" to ("Morado Clásico" to Color(0xFF7C3AED)),
            "blue" to ("Azul" to Color(0xFF2563EB)),
            "emerald" to ("Esmeralda" to Color(0xFF10B981)),
            "rose" to ("Carmesí" to Color(0xFFE11D48)),
            "amber" to ("Ámbar" to Color(0xFFD97706))
        )
        AlertDialog(
            onDismissRequest = { showAppearanceDialog = false },
            containerColor = p.card,
            title = { Text("Apariencia", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Color principal de la app", color = p.textSecondary, fontSize = 13.sp)
                    accents.forEach { (key, info) ->
                        val active = data.settings.accentColorKey == key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) p.accentSoft else p.cardElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onUpdateAccentColor(key) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(info.second)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(info.first, color = p.textPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppearanceDialog = false }) { Text("Listo") }
            }
        )
    }

    if (showPreferencesDialog) {
        AlertDialog(
            onDismissRequest = { showPreferencesDialog = false },
            containerColor = p.card,
            title = { Text("Preferencias", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Duración por defecto al iniciar tu sesión de ejercicio:",
                        color = p.textSecondary,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 45, 60, 90).forEach { mins ->
                            val active = data.settings.defaultWorkoutMinutes == mins
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) p.accent else p.cardElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUpdateDefaultWorkoutMinutes(mins) }
                            ) {
                                Text(
                                    text = "${mins}m",
                                    color = if (active) Color.White else p.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = p.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bloqueo inteligente por día",
                                color = p.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Solo permite marcar el ejercicio que toca hoy",
                                color = p.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = data.settings.smartDayLockEnabled,
                            onCheckedChange = onToggleSmartDayLock,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = p.accent
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPreferencesDialog = false }) { Text("Cerrar") }
            }
        )
    }

    if (showRoutineDialog) {
        AlertDialog(
            onDismissRequest = { showRoutineDialog = false },
            containerColor = p.card,
            title = { Text("Tu rutina semanal", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Lunes: Tríceps (1 hora)", color = p.textPrimary, fontSize = 14.sp)
                    Text("• Martes: Pecho (1 hora)", color = p.textPrimary, fontSize = 14.sp)
                    Text("• Miércoles: Bíceps (1 hora)", color = p.textPrimary, fontSize = 14.sp)
                    Text("• Jueves: Pecho (1 hora)", color = p.textPrimary, fontSize = 14.sp)
                    Text("• Viernes: Tríceps (1 hora)", color = p.textPrimary, fontSize = 14.sp)
                    Text("• Sábado: Pierna (1 hora)", color = p.textPrimary, fontSize = 14.sp)
                    Text("• Domingo: Descanso", color = p.textSecondary, fontSize = 14.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetWeeklyRoutine()
                        showRoutineDialog = false
                        Toast.makeText(context, "Rutina semanal restaurada", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent)
                ) { Text("Restaurar rutina") }
            },
            dismissButton = {
                TextButton(onClick = { showRoutineDialog = false }) { Text("Cerrar") }
            }
        )
    }

    if (showDataDialog) {
        var importText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDataDialog = false },
            containerColor = p.card,
            title = { Text("Respaldo de datos", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val json = onExportJson()
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("MiVidaEnOrden", json))
                            Toast.makeText(context, "Respaldo JSON copiado al portapapeles", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Copiar respaldo JSON") }
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        label = { Text("Pegar JSON para importar") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ok = onImportJson(importText)
                        Toast.makeText(
                            context,
                            if (ok) "Datos importados" else "JSON inválido",
                            Toast.LENGTH_SHORT
                        ).show()
                        if (ok) showDataDialog = false
                    },
                    enabled = importText.isNotBlank()
                ) { Text("Importar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDataDialog = false }) { Text("Cerrar") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = p.card,
            title = { Text("Mi Vida en Orden", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Versión 1.0.0\n\nApp personalizada para organizar tu rutina semanal de ejercicios (1 hora al día), tareas, calendario y estadísticas de progreso.",
                    color = p.textSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Entendido") }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    val p = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.cardElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = p.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = p.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                color = p.textSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = p.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}
