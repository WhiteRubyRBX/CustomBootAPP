package com.whiteruby.customboot

import android.os.Bundle
import android.os.Build
import android.net.Uri
import android.widget.VideoView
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@Composable
internal fun CreateScreen(step: Step, progress: Float, completedFrames: Int, totalFrames: Int, generationStage: String,
    fileName: String?, selectedUri: Uri?, mediaInfo: MediaInfo?, outputFileName: String?, errorMessage: String?,
    shizukuStatus: String, shizukuRoot: Boolean, connectShizuku: () -> Unit,
    themeFiles: List<String>, themeLoading: Boolean, themeError: String?, themeDiagnostics: String, themeInstalling: Boolean,
    openThemePicker: () -> Unit, installTheme: (String) -> Unit,
    pick: () -> Unit, generate: () -> Unit, cancel: () -> Unit, reset: () -> Unit,
    share: () -> Unit, toast: (String) -> Unit) {
    var showThemePicker by remember { mutableStateOf(false) }
    var selectedThemeFile by remember { mutableStateOf<String?>(null) }
    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { if (!themeInstalling) { showThemePicker = false; selectedThemeFile = null } },
            title = { Text(if (selectedThemeFile == null) "Escolher boot animation" else "Confirmar substituição") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selectedThemeFile == null) {
                        Text("Arquivos encontrados na pasta do Theme Manager:")
                        when {
                            themeLoading -> CircularProgressIndicator()
                            themeError != null -> Text(themeError, color = MaterialTheme.colorScheme.error)
                            !shizukuRoot -> Text("Conecte o Shizuku iniciado com root e autorize o CustomBoot para verificar a pasta do Theme Manager.")
                            themeFiles.isEmpty() -> Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Nenhum .mrc foi encontrado nesta pasta.", fontWeight = FontWeight.Bold)
                                Text("Para o CustomBoot localizar uma animação original, primeiro instale e aplique um tema oficial pela Loja de Temas da Xiaomi que inclua boot animation.")
                                Text("1. Abra Temas da Xiaomi e procure um tema com animação de inicialização.")
                                Text("2. Baixe e aplique o tema. Se houver a opção Personalizar tema, selecione Animação de inicialização.")
                                Text("3. Volte ao CustomBoot e toque em Atualizar lista.")
                                Text("Exemplos relatados: Saturn, Cyberpunk 2077, Decent Blue, Azyteck - LineUi e Orreng. A disponibilidade pode variar por região, versão do catálogo e compatibilidade.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                Text("Pasta verificada:", fontWeight = FontWeight.SemiBold)
                                Text("/storage/emulated/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation/",
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            else -> LazyColumn(Modifier.heightIn(max = 320.dp)) {
                                items(themeFiles) { name ->
                                    TextButton(onClick = { selectedThemeFile = name }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Rounded.Animation, null)
                                        Spacer(Modifier.width(10.dp))
                                        Text(name, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                                        Icon(Icons.Rounded.ChevronRight, null)
                                    }
                                }
                            }
                        }
                    } else {
                        Text("O arquivo personalizado será gravado com este nome:")
                        Text(selectedThemeFile!!, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("O original será copiado para /storage/emulated/0/CustomBoot/Backups antes da substituição.")
                        if (themeInstalling) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text("Criando backup e substituindo…")
                        }
                        themeError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                    if (themeDiagnostics.isNotBlank()) {
                        HorizontalDivider()
                        Text("Diagnóstico da pasta", fontWeight = FontWeight.SemiBold)
                        Text(
                            themeDiagnostics,
                            modifier = Modifier.heightIn(max = 120.dp).verticalScroll(rememberScrollState()),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                if (selectedThemeFile == null) {
                    TextButton(onClick = openThemePicker, enabled = !themeLoading) { Text("Atualizar lista") }
                } else {
                    TextButton(onClick = {
                        installTheme(selectedThemeFile!!)
                        showThemePicker = false
                        selectedThemeFile = null
                    }, enabled = !themeInstalling) { Text("Fazer backup e substituir") }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (selectedThemeFile != null) selectedThemeFile = null else showThemePicker = false
                }, enabled = !themeInstalling) { Text(if (selectedThemeFile != null) "Voltar" else "Cancelar") }
            }
        )
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Escolher", "Gerar", "Aplicar").forEachIndexed { index, label ->
                    val active = index <= when (step) {
                        Step.EMPTY, Step.ANALYZING, Step.ERROR -> 0
                        Step.READY, Step.GENERATING -> 1
                        Step.DONE -> 2
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
                        Text(label, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        item {
            when (step) {
                Step.EMPTY -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.width(216.dp).height(420.dp).clip(RoundedCornerShape(28.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp))
                            .clickable(onClick = pick).padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp))
                            Text("Escolher vídeo ou GIF", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Step.ANALYZING -> StatePanel("Analisando mídia…", "", true)
                Step.READY -> GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), contentPadding = 16.dp) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(fileName ?: "Mídia selecionada", fontWeight = FontWeight.Bold)
                        if (selectedUri != null && fileName?.substringAfterLast('.', "")?.lowercase() != "gif") {
                            AndroidView(
                                factory = { context -> VideoView(context).apply {
                                    setVideoURI(selectedUri)
                                    setOnPreparedListener { player -> player.isLooping = true; start() }
                                } },
                                update = { view ->
                                    if (view.tag != selectedUri.toString()) {
                                        view.tag = selectedUri.toString()
                                        view.setVideoURI(selectedUri)
                                        view.setOnPreparedListener { player -> player.isLooping = true; view.start() }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black)
                            )
                        }
                        mediaInfo?.let { info ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Metric("Duração", "%.2f s".format(info.durationMs / 1000.0))
                                Metric("FPS", "%.2f → %d".format(info.sourceFps, info.outputFps))
                                Metric("Resolução", "${info.width} × ${info.height}")
                            }
                            
                        }
                        Button(onClick = generate, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(99.dp), enabled = mediaInfo != null) { Text("Gerar arquivo .mrc") }
                        OutlinedButton(onClick = pick, Modifier.fillMaxWidth()) { Text("Trocar arquivo") }
                    }
                }
                Step.GENERATING -> GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), contentPadding = 20.dp) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(generationStage, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("${(progress * 100).toInt()}%", fontSize = 42.sp,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                        Text("$completedFrames de $totalFrames quadros", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = cancel, Modifier.fillMaxWidth()) { Text("Cancelar") }
                    }
                }
                Step.DONE -> GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), contentPadding = 20.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MotionSuccessMark()
                        Text("Arquivo criado e validado", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text(outputFileName ?: "Arquivo .mrc", fontWeight = FontWeight.SemiBold)
                        
                        Button(onClick = share, Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Share, null); Spacer(Modifier.width(8.dp)); Text("Compartilhar .mrc")
                        }
                        Button(onClick = {
                            showThemePicker = true
                            selectedThemeFile = null
                            openThemePicker()
                        }, Modifier.fillMaxWidth(), enabled = !themeInstalling) {
                            Icon(Icons.Rounded.Security, null); Spacer(Modifier.width(8.dp))
                            Text(if (shizukuRoot) "Substituir boot animation" else "Conectar e escolher animação")
                        }
                        Text(shizukuStatus, color = if (shizukuRoot) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                        if (!shizukuRoot) {
                            Text("É necessário iniciar o Shizuku com root para listar e substituir arquivos protegidos.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Backup automático: /storage/emulated/0/CustomBoot/Backups",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = reset) { Text("Criar outra") }
                    }
                }
                Step.ERROR -> StatePanel("Não foi possível processar a mídia",
                    errorMessage ?: "O arquivo não pôde ser analisado ou convertido. Escolha outro arquivo e tente novamente.", false, pick)
            }
        }

    }
}


@Composable
internal fun MotionLoader() {
    CircularProgressIndicator(color = Brand, strokeWidth = 3.dp)
}

@Composable
internal fun MotionSuccessMark() {
    Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF278D55), modifier = Modifier.size(56.dp))
}

@Composable
internal fun StatePanel(title: String, description: String, loading: Boolean, retry: (() -> Unit)? = null) {
    GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), contentPadding = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (loading) MotionLoader()
            Text(title, fontWeight = FontWeight.Bold)
            if (retry != null && description.isNotBlank()) {
                Text(description, color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center)
            }
            retry?.let { Button(onClick = it, Modifier.fillMaxWidth()) { Text("Escolher outro arquivo") } }
        }
    }
}

