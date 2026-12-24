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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@Composable
internal fun ProjectsScreen(posts: SnapshotStateList<ExamplePost>, generatedFileName: String?, details: (ExamplePost) -> Unit, home: () -> Unit, toast: (String) -> Unit, playback: VideoPlaybackRegistry, active: Boolean) {
    val saved = posts.filter { it.saved }
    LazyColumn(Modifier.fillMaxSize().rubberBandOverscroll(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (generatedFileName != null) item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp)) {
                Text(generatedFileName, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (saved.isEmpty() && generatedFileName == null) item {
            Column(Modifier.fillMaxWidth().padding(top = 76.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(R.drawable.mascote_sem_fundo), "Mascote do CustomBoot",
                    Modifier.size(width = 120.dp, height = 112.dp))
                Text("Nenhuma animação salva", fontWeight = FontWeight.Bold)
                
                OutlinedButton(onClick = home) { Text("Ver início") }
            }
        }
        items(saved, key = { it.id }) { PostCard(it, details, toast, playback, active) }
    }
}

@Composable
internal fun SettingsScreen(theme: String, reduceMotion: Boolean, guest: Boolean, signedIn: Boolean,
    changeTheme: (String) -> Unit, changeMotion: (Boolean) -> Unit, showIntro: () -> Unit, account: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().rubberBandOverscroll(), contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SettingsGroup("Aparência") {
                Text("Tema", fontWeight = FontWeight.SemiBold)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("system" to "Sistema", "light" to "Claro", "dark" to "Escuro")
                        .forEachIndexed { index, (value, label) ->
                            SegmentedButton(
                                selected = theme == value,
                                onClick = { changeTheme(value) },
                                shape = SegmentedButtonDefaults.itemShape(index, 3),
                                label = { Text(label) }
                            )
                        }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Reduzir movimento", fontWeight = FontWeight.SemiBold)
                        
                    }
                    Switch(reduceMotion, changeMotion)
                }
            }
        }
        item {
            SettingsGroup("Conta") {
                OutlinedButton(onClick = account, Modifier.fillMaxWidth()) { Text(if (guest || signedIn) "Sair da conta" else "Entrar na conta") }
            }
        }
        item { SettingsGroup("Ajuda") { OutlinedButton(onClick = showIntro, Modifier.fillMaxWidth()) { Text("Ver a introdução de novo") } } }
        item {
            SettingsGroup("Regras do arquivo") {
                DetailLine("Duração máxima", "15 s")
                DetailLine("FPS de saída", "Até 30")
                DetailLine("Imagens por pasta", "Até 52")
                DetailLine("Instalação", "Backup automático")
            }
        }
    }
}

@Composable
internal fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Column(Modifier.fillMaxWidth(), content = content)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
