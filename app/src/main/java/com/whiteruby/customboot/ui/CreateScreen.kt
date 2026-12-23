package com.whiteruby.customboot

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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@Composable
internal fun CreateScreen(step: Step, progress: Float, completedFrames: Int, totalFrames: Int,
    fileName: String?, mediaInfo: MediaInfo?, outputFileName: String?, errorMessage: String?,
    pick: () -> Unit, generate: () -> Unit, cancel: () -> Unit, reset: () -> Unit,
    share: () -> Unit, toast: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Criar animação", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Transforme um vídeo ou GIF em uma boot animation .mrc.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("Escolher", "Gerar", "Aplicar").forEachIndexed { index, label ->
                    val active = index <= when (step) {
                        Step.EMPTY, Step.ANALYZING, Step.ERROR -> 0
                        Step.READY, Step.GENERATING -> 1
                        Step.DONE -> 2
                    }
                    Surface(Modifier.weight(1f), shape = RoundedCornerShape(13.dp),
                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
                        Text(label, Modifier.padding(vertical = 10.dp), textAlign = TextAlign.Center,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        item {
            when (step) {
                Step.EMPTY -> GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), contentPadding = 24.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Icon(Icons.Rounded.Movie, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(14.dp).size(34.dp))
                        }
                        Text("Escolha sua mídia", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text("Vídeo ou GIF · até 15 segundos", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = pick, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp)) {
                            Icon(Icons.Rounded.FileOpen, null); Spacer(Modifier.width(8.dp)); Text("Selecionar mídia", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Step.ANALYZING -> StatePanel("Analisando mídia…", "Lendo duração, resolução, quadros e taxa de quadros reais.", true)
                Step.READY -> GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), contentPadding = 16.dp) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(fileName ?: "Mídia selecionada", fontWeight = FontWeight.Bold)
                        mediaInfo?.let { info ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Metric("Duração", "%.2f s".format(info.durationMs / 1000.0))
                                Metric("FPS", "%.2f → %d".format(info.sourceFps, info.outputFps))
                                Metric("Resolução", "${info.width} × ${info.height}")
                            }
                            Text("${info.frameCount} quadros em ${info.folderCount} pastas partN", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = generate, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp), enabled = mediaInfo != null) { Text("Gerar arquivo .mrc") }
                        OutlinedButton(onClick = pick, Modifier.fillMaxWidth()) { Text("Trocar arquivo") }
                    }
                }
                Step.GENERATING -> GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), contentPadding = 20.dp) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Gerando quadros", fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                        Text("$completedFrames de $totalFrames quadros", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = cancel, Modifier.fillMaxWidth()) { Text("Cancelar") }
                    }
                }
                Step.DONE -> GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), contentPadding = 20.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MotionSuccessMark()
                        Text("Arquivo gerado e validado", color = Color(0xFF278D55), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text(outputFileName ?: "Arquivo .mrc", fontWeight = FontWeight.SemiBold)
                        Text("O pacote foi criado no armazenamento privado do aplicativo e passou pela validação ZIP e da estrutura.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Button(onClick = share, Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Share, null); Spacer(Modifier.width(8.dp)); Text("Compartilhar .mrc")
                        }
                        OutlinedButton(onClick = { toast("A aplicação direta ainda não foi validada neste dispositivo. Exporte o arquivo para aplicá-lo manualmente.") },
                            Modifier.fillMaxWidth()) { Text("Como aplicar") }
                        TextButton(onClick = reset) { Text("Criar outra") }
                    }
                }
                Step.ERROR -> StatePanel("Não foi possível processar a mídia",
                    errorMessage ?: "O arquivo não pôde ser analisado ou convertido. Escolha outro arquivo e tente novamente.", false, pick)
            }
        }
        item {
            SettingsGroup("Regras do arquivo") {
                DetailLine("Duração máxima", "15 s")
                DetailLine("FPS de saída", "Até 30, sem aumentar quadros")
                DetailLine("Imagens por pasta", "Até 52")
                Text("O arquivo só é marcado como concluído depois de validar desc.txt, as pastas e a quantidade de quadros.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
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
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            retry?.let { Button(onClick = it, Modifier.fillMaxWidth()) { Text("Escolher outro arquivo") } }
        }
    }
}

