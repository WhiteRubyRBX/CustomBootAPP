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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@Composable
internal fun CreateScreen(step: Step, progress: Float, pick: () -> Unit, generate: () -> Unit, reset: () -> Unit, showError: () -> Unit, toast: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Criar animação", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Prepare sua próxima boot animation.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("Escolher", "Gerar", "Aplicar").forEachIndexed { index, label ->
                    val active = index <= when (step) { Step.EMPTY, Step.ANALYZING, Step.ERROR -> 0; Step.READY, Step.GENERATING -> 1; Step.DONE -> 2 }
                    Surface(Modifier.weight(1f), shape = RoundedCornerShape(13.dp), color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary.copy(alpha = .35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = .35f))) {
                        Text(label, Modifier.padding(vertical = 10.dp), textAlign = TextAlign.Center, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        item {
            when (step) {
                Step.EMPTY -> Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Icon(Icons.Rounded.Movie, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(14.dp).size(34.dp))
                        }
                        Text("Escolha sua mídia", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text("Vídeo ou GIF · até 15 segundos", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = pick, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp)) { Icon(Icons.Rounded.FileOpen, null); Spacer(Modifier.width(8.dp)); Text("Selecionar mídia", fontWeight = FontWeight.Bold) }
                        TextButton(onClick = showError) { Text("Visualizar estado de erro") }
                    }
                }
                Step.ANALYZING -> StatePanel("Analisando mídia…", "Verificando duração, resolução e taxa de quadros.", true)
                Step.READY -> Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("video_exemplo.mp4", fontWeight = FontWeight.Bold)
                        Preview(0, Modifier.fillMaxWidth().height(180.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Metric("Duração", "5,00 s"); Metric("FPS", "60 → 30"); Metric("Resolução", "1080 × 2400")
                        }
                        Text("150 quadros em 3 pastas partN", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = generate, Modifier.fillMaxWidth().height(52.dp)) { Text("Gerar arquivo .mrc") }
                        OutlinedButton(onClick = reset, Modifier.fillMaxWidth()) { Text("Trocar arquivo") }
                    }
                }
                Step.GENERATING -> Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Gerando quadros", fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                        Text((progress * 150).toInt().toString() + " de 150 quadros (simulação)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = reset, Modifier.fillMaxWidth()) { Text("Cancelar") }
                    }
                }
                Step.DONE -> Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MotionSuccessMark()
                        Text("Demonstração concluída", color = Color(0xFF278D55), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text("CustomBoot-exemplo.mrc", fontWeight = FontWeight.SemiBold)
                        Text("Arquivo fictício. Nada foi criado ou validado.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        OutlinedButton(onClick = { toast("Compartilhamento será ligado à geração real posteriormente.") }, Modifier.fillMaxWidth()) { Text("Compartilhar .mrc") }
                        OutlinedButton(onClick = {}, Modifier.fillMaxWidth(), enabled = false) { Text("Aplicar boot animation") }
                        TextButton(onClick = reset) { Text("Criar outra") }
                    }
                }
                Step.ERROR -> StatePanel("Vídeo longo demais", "O vídeo tem 22 s. Corte para até 15 s e tente de novo.", false, reset)
            }
        }
        item {
            SettingsGroup("Regras do arquivo") {
                DetailLine("Duração máxima", "15 s")
                DetailLine("FPS de saída", "Até 30")
                DetailLine("Imagens por pasta", "Até 52")
                Text("Seleção, análise e geração são demonstrações visuais. Nenhum .mrc é criado ou instalado.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}


@Composable
internal fun MotionLoader() {
    val reduced = LocalReduceMotion.current
    if (reduced) CircularProgressIndicator(color = Brand, strokeWidth = 3.dp)
    else {
        val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.boot_loader))
        LottieAnimation(composition = composition, iterations = LottieConstants.IterateForever,
            modifier = Modifier.size(68.dp), contentScale = ContentScale.Fit)
    }
}

@Composable
internal fun MotionSuccessMark() {
    val reduced = LocalReduceMotion.current
    if (reduced) Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF278D55), modifier = Modifier.size(56.dp))
    else {
        val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.boot_success))
        LottieAnimation(composition = composition, iterations = 1,
            modifier = Modifier.size(72.dp), contentScale = ContentScale.Fit)
    }
}

@Composable
internal fun StatePanel(title: String, description: String, loading: Boolean, retry: (() -> Unit)? = null) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (loading) MotionLoader()
            Text(title, fontWeight = FontWeight.Bold)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            retry?.let { Button(onClick = it, Modifier.fillMaxWidth()) { Text("Escolher outro arquivo") } }
        }
    }
}

