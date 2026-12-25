package com.whiteruby.customboot

import com.whiteruby.customboot.model.ExamplePost

import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@Composable
internal fun ProjectsScreen(
    posts: SnapshotStateList<ExamplePost>,
    generatedFileName: String?,
    details: (ExamplePost) -> Unit,
    home: () -> Unit,
    toast: (String) -> Unit,
    playback: VideoPlaybackRegistry,
    active: Boolean
) {
    val saved = posts.filter { it.saved }
    LazyColumn(
        Modifier.fillMaxSize().rubberBandOverscroll(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Sua biblioteca", style = MaterialTheme.typography.headlineSmall)
            }
        }
        if (generatedFileName != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .22f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(48.dp).clip(RoundedCornerShape(15.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = .7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Movie, null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Último arquivo gerado", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .75f))
                            Text(generatedFileName, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 2)
                        }
                        Icon(Icons.Rounded.CheckCircle, null,
                            tint = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Animações salvas", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                    Text(saved.size.toString(),
                        Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold)
                }
            }
        }
        if (saved.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painterResource(R.drawable.mascote_sem_fundo),
                            "Mascote do CustomBoot",
                            Modifier.size(width = 104.dp, height = 96.dp)
                        )
                        Text("Sua biblioteca está vazia",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold)
                        Text(
                            "Salve as animações de que gostar no Início. Elas aparecem aqui para você encontrar depois.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = home, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Explorar animações")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        } else {
            items(saved, key = { it.id }) { post ->
                PostCard(post, details, toast, playback, active)
            }
        }
    }
}

@Composable
internal fun SettingsScreen(
    theme: String,
    reduceMotion: Boolean,
    changeTheme: (String) -> Unit,
    changeMotion: (Boolean) -> Unit,
    showIntro: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("app_preferences", android.content.Context.MODE_PRIVATE) }
    var backupMode by remember { mutableStateOf(prefs.getString("mrc_backup_mode", "ask") ?: "ask") }
    var developerMode by remember { mutableStateOf(prefs.getBoolean("developer_mode", false)) }
    var maxDuration by remember { mutableStateOf(ConversionSettingsStore.load(context).maxDurationSeconds.toString()) }
    var maxFps by remember { mutableStateOf(ConversionSettingsStore.load(context).maxFps.toString()) }
    var framesPerFolder by remember { mutableStateOf(ConversionSettingsStore.load(context).framesPerFolder.toString()) }
    var settingsError by remember { mutableStateOf<String?>(null) }
    LazyColumn(
        Modifier.fillMaxSize().rubberBandOverscroll(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsGroup("APARÊNCIA", Icons.Rounded.Palette) {
                Text("Tema do aplicativo", fontWeight = FontWeight.SemiBold)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("system" to "Sistema", "light" to "Claro", "dark" to "Escuro")
                        .forEachIndexed { index, (value, label) ->
                            SegmentedButton(
                                selected = theme == value,
                                onClick = { changeTheme(value) },
                                shape = SegmentedButtonDefaults.itemShape(index, 3),
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Reduzir movimento", fontWeight = FontWeight.SemiBold)
                    }
                    Switch(checked = reduceMotion, onCheckedChange = changeMotion)
                }
            }
        }
        item {
            SettingsGroup("AJUDA", Icons.Rounded.HelpOutline) {
                SettingsActionRow(
                    title = "Ver introdução",
                    icon = Icons.Rounded.Slideshow,
                    onClick = showIntro
                )
            }
        }
        item {
            SettingsGroup("REGRAS DE CONVERSÃO", Icons.Rounded.Tune) {
                Text("Backup dos arquivos .mrc", fontWeight = FontWeight.SemiBold)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("auto" to "Automático", "off" to "Desativado", "ask" to "Perguntar")
                        .forEachIndexed { index, item ->
                            SegmentedButton(
                                selected = backupMode == item.first,
                                onClick = {
                                    backupMode = item.first
                                    prefs.edit().putString("mrc_backup_mode", item.first).apply()
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, 3),
                                label = { Text(item.second, maxLines = 1) }
                            )
                        }
                }
                Text("O backup é uma cópia local do arquivo .mrc gerado.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Modo desenvolvedor", fontWeight = FontWeight.SemiBold)
                        Text("Permite alterar os limites usados na conversão.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = developerMode, onCheckedChange = {
                        developerMode = it
                        prefs.edit().putBoolean("developer_mode", it).apply()
                    })
                }
                if (developerMode) {
                    OutlinedTextField(maxDuration, { maxDuration = it.filter(Char::isDigit).take(2) },
                        label = { Text("Duração máxima (segundos)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(maxFps, { maxFps = it.filter(Char::isDigit).take(2) },
                        label = { Text("Limite de FPS") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(framesPerFolder, { framesPerFolder = it.filter(Char::isDigit).take(2) },
                        label = { Text("Quadros por pasta (máx. 52)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth())
                    settingsError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = {
                        val duration = maxDuration.toIntOrNull()
                        val fps = maxFps.toIntOrNull()
                        val frames = framesPerFolder.toIntOrNull()
                        if (duration == null || duration !in 1..60 || fps == null || fps !in 1..60 || frames == null || frames !in 1..52) {
                            settingsError = "Use duração de 1–60 s, FPS de 1–60 e até 52 quadros por pasta."
                        } else {
                            val current = ConversionSettingsStore.load(context)
                            ConversionSettingsStore.save(context, current.copy(
                                maxDurationSeconds = duration!!,
                                maxFps = fps!!,
                                framesPerFolder = frames!!
                            ))
                            settingsError = "Configurações aplicadas às próximas análises."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Salvar configurações") }
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
            }
            Icon(Icons.Rounded.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun SettingsGroup(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(9.dp))
                Text(title, color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                    letterSpacing = .8.sp)
            }
            content()
        }
    }
}

@Composable
internal fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f))
}

@Composable
internal fun Metric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        Text(value, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
    }
}
