package com.whiteruby.customboot

import com.whiteruby.customboot.model.Step
import com.whiteruby.customboot.ui.theme.LocalReduceMotion

import android.os.Bundle
import android.os.Build
import android.net.Uri
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@Composable
internal fun CreateScreen(step: Step, progress: Float, completedFrames: Int, totalFrames: Int, generationStage: String,
    fileName: String?, selectedUri: Uri?, mediaInfo: MediaInfo?, outputFileName: String?, errorMessage: String?,
    shizukuStatus: String, shizukuAccess: Boolean, connectShizuku: () -> Unit,
    themeFiles: List<String>, themeLoading: Boolean, themeError: String?, themeDiagnostics: String, themeInstalling: Boolean, themeInstallSuccess: Boolean,
    openThemePicker: () -> Unit, installTheme: (String) -> Unit,
    pick: () -> Unit, generate: () -> Unit, cancel: () -> Unit, reset: () -> Unit,
    share: () -> Unit, toast: (String) -> Unit) {
    var showThemePicker by rememberSaveable { mutableStateOf(false) }
    var selectedThemeFile by rememberSaveable { mutableStateOf<String?>(null) }
    val dashedOutlineColor = MaterialTheme.colorScheme.outline
    var themeSearch by rememberSaveable { mutableStateOf("") }
    val reduceMotion = LocalReduceMotion.current
    val filteredThemeFiles = remember(themeFiles, themeSearch) {
        themeFiles.filter { it.contains(themeSearch, ignoreCase = true) }
    }
    if (showThemePicker) {
        Dialog(
            onDismissRequest = {
                if (!themeInstalling) {
                    showThemePicker = false
                    selectedThemeFile = null
                    themeSearch = ""
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(0.dp)
            ) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                    Row(
                        Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            if (selectedThemeFile != null) selectedThemeFile = null
                            else if (!themeInstalling) showThemePicker = false
                        }, enabled = !themeInstalling) {
                            Icon(if (selectedThemeFile != null) Icons.Rounded.ArrowBack else Icons.Rounded.Close,
                                contentDescription = if (selectedThemeFile != null) "Voltar" else "Fechar")
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (selectedThemeFile == null) "Explorador de arquivos" else "Confirmar substituição",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("Theme Manager", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selectedThemeFile == null) {
                            IconButton(onClick = openThemePicker, enabled = !themeLoading) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Atualizar pasta")
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.FolderOpen, null, tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("bootanimation", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (selectedThemeFile == null) {
                        OutlinedTextField(
                            value = themeSearch,
                            onValueChange = { themeSearch = it },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            singleLine = true,
                            placeholder = { Text("Pesquisar arquivo .mrc") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (themeSearch.isNotEmpty()) IconButton(onClick = { themeSearch = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpar pesquisa")
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        when {
                            themeLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CircularProgressIndicator()
                                    Text("Lendo a pasta do Theme Manager…",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            themeError != null -> Column(
                                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.FolderOff, null, modifier = Modifier.size(42.dp),
                                    tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.height(12.dp))
                                Text("Não foi possível acessar a pasta", fontWeight = FontWeight.SemiBold)
                                Text(themeError, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = openThemePicker) { Text("Tentar novamente") }
                            }
                            !shizukuAccess -> Column(
                                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(42.dp),
                                    tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(12.dp))
                                Text("Acesso protegido", fontWeight = FontWeight.SemiBold)
                                Text("Ative e autorize o Shizuku para acessar a pasta.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center)
                                Button(onClick = connectShizuku) { Text("Conectar Shizuku") }
                            }
                            themeFiles.isEmpty() -> Column(
                                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(12.dp))
                                Text("Esta pasta está vazia", fontWeight = FontWeight.SemiBold)
                                Text("Aplique primeiro um tema Xiaomi que inclua uma animação de inicialização. Depois atualize a pasta.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = openThemePicker) { Text("Atualizar pasta") }
                            }
                            filteredThemeFiles.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center) {
                                Text("Nenhum arquivo corresponde à pesquisa.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            else -> LazyColumn(
                                Modifier.weight(1f).fillMaxWidth().rubberBandOverscroll(),
                                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp)
                            ) {
                                items(filteredThemeFiles, key = { it }) { name ->
                                    val selected = selectedThemeFile == name
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer
                                                else MaterialTheme.colorScheme.background)
                                            .clickable { selectedThemeFile = name }
                                            .padding(horizontal = 12.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.InsertDriveFile, null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(name, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1)
                                        }
                                        RadioButton(selected = selected, onClick = { selectedThemeFile = name })
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))
                                }
                            }
                        }
                        if (themeDiagnostics.isNotBlank()) {
                            var showDiagnostics by rememberSaveable { mutableStateOf(false) }
                            Column {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                TextButton(onClick = { showDiagnostics = !showDiagnostics },
                                    modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.Terminal, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (showDiagnostics) "Ocultar diagnóstico" else "Diagnóstico de acesso")
                                    Spacer(Modifier.weight(1f))
                                    Icon(if (showDiagnostics) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                                }
                                if (showDiagnostics) Text(
                                    themeDiagnostics,
                                    Modifier.fillMaxWidth().heightIn(max = 120.dp)
                                        .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Surface(
                                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${filteredThemeFiles.size} arquivo(s)",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = openThemePicker,
                                    enabled = !themeLoading,
                                    modifier = Modifier.height(48.dp),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(Icons.Rounded.Refresh, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Atualizar")
                                }
                            }
                        }
                    } else {
                        Column(
                            Modifier.weight(1f).fillMaxWidth()
                                .rubberBandOverscroll().verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                Modifier.size(76.dp).clip(RoundedCornerShape(22.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Animation, null, modifier = Modifier.size(36.dp),
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                            Text("Confirmar substituição", style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold)
                            Text("O arquivo abaixo será substituído pela sua animação personalizada.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center)
                            Surface(
                                Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(18.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp, MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("ARQUIVO DE DESTINO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.InsertDriveFile, null,
                                            tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(10.dp))
                                        Text(selectedThemeFile!!,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold)
                                    }
                                    Text("Pasta: Theme Manager / bootanimation",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(
                                Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Backup, null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(10.dp))
                                        Text("Backup automático", fontWeight = FontWeight.SemiBold)
                                    }
                                    Text("/storage/emulated/0/CustomBoot/Backups",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("O arquivo original será copiado para o backup antes da substituição. Se algo der errado, ele continuará preservado.",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (themeInstalling) {
                                CircularProgressIndicator()
                                Text("Criando backup e substituindo o arquivo…",
                                    textAlign = TextAlign.Center)
                            } else if (themeInstallSuccess) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(42.dp))
                                Text("Substituição concluída", fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary)
                            }
                            themeError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center)
                            }

                            Spacer(Modifier.height(4.dp))
                            if (themeInstallSuccess) {
                                Button(
                                    onClick = {
                                        showThemePicker = false
                                        selectedThemeFile = null
                                        themeSearch = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().height(54.dp),
                                    shape = RoundedCornerShape(50)
                                ) { Text("Concluir") }
                            } else {
                                OutlinedButton(
                                    onClick = { selectedThemeFile = null },
                                    enabled = !themeInstalling,
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(50)
                                ) { Text("Voltar") }
                                Button(
                                    onClick = { installTheme(selectedThemeFile!!) },
                                    enabled = !themeInstalling,
                                    modifier = Modifier.fillMaxWidth().height(54.dp),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Substituir arquivo")
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize().rubberBandOverscroll(), contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Escolher", "Gerar", "Aplicar").forEachIndexed { index, label ->
                    val active = index <= when (step) {
                        Step.EMPTY, Step.ANALYZING, Step.ERROR -> 0
                        Step.READY, Step.GENERATING -> 1
                        Step.DONE -> 2
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val segmentColor by animateColorAsState(
                            targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.82f, stiffness = 520f),
                            label = "create-step-color-$index"
                        )
                        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp))
                            .background(segmentColor))
                        Text(label, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        item {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reduceMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(180)) + slideInVertically(
                            spring(dampingRatio = 0.82f, stiffness = 480f)
                        ) { it / 16 }) togetherWith
                            (fadeOut(tween(120)) + slideOutVertically(tween(140)) { -it / 20 })
                    }
                },
                label = "create-step-transition"
            ) { currentStep ->
            when (currentStep) {
                Step.EMPTY -> {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            onClick = pick,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp, MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 30.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    Modifier.size(76.dp).clip(RoundedCornerShape(24.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Text(
                                    "Escolha a mídia da sua animação",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    "Selecione um vídeo ou GIF. Vamos analisar duração, resolução e FPS antes de gerar o arquivo.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = pick,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Selecionar vídeo ou GIF")
                                }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    MediaRuleChip("Até 15 s")
                                    Spacer(Modifier.width(8.dp))
                                    MediaRuleChip("MP4 ou GIF")
                                }
                            }
                        }
                        CreatePanel {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Security, null,
                                    tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(Modifier.width(10.dp))
                                Text("Seu arquivo original fica preservado.",
                                    fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                "A instalação cria um backup da boot animation escolhida antes de substituí-la.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                Step.ANALYZING -> StatePanel("Analisando mídia…", "", true)
                Step.READY -> CreatePanel {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(fileName ?: "Mídia selecionada", fontWeight = FontWeight.Bold)
                        SourceMediaPreview(
                            selectedUri, fileName,
                            Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(16.dp))
                        )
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
                Step.GENERATING -> CreatePanel {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(generationStage, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        if (selectedUri != null) {
                            SourceMediaPreview(
                                selectedUri, fileName,
                                Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(16.dp))
                            )
                        }
                        Text("${(progress * 100).toInt()}%", fontSize = 42.sp,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                        Text("$completedFrames de $totalFrames quadros", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = cancel, Modifier.fillMaxWidth()) { Text("Cancelar") }
                    }
                }
                Step.DONE -> CreatePanel {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MotionSuccessMark()
                        Box(
                            Modifier.width(216.dp).height(340.dp).clip(RoundedCornerShape(28.dp))
                                .background(Color.Black)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp))
                                .padding(6.dp).clip(RoundedCornerShape(23.dp))
                        ) {
                            SourceMediaPreview(
                                selectedUri, fileName,
                                Modifier.fillMaxSize().clip(RoundedCornerShape(23.dp))
                            )
                            Box(
                                Modifier.align(Alignment.TopCenter).padding(top = 5.dp)
                                    .width(42.dp).height(6.dp).clip(RoundedCornerShape(99.dp))
                                    .background(Color(0xFF292020))
                            )
                        }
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
                            Text(if (shizukuAccess) "Substituir boot animation" else "Conectar e escolher animação")
                        }
                        Text(shizukuStatus, color = if (shizukuAccess) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                        if (!shizukuAccess) {
                            Text("O Shizuku precisa estar ativo e autorizado. O modo ADB (shell) é suficiente quando o sistema permite acesso à pasta.",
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
}


@Composable
private fun CreatePanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun MediaRuleChip(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = CircleShape
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun SourceMediaPreview(uri: Uri?, fileName: String?, modifier: Modifier = Modifier) {
    if (uri == null) {
        Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Movie, null, tint = Color.White.copy(alpha = .7f), modifier = Modifier.size(36.dp))
        }
        return
    }
    if (fileName?.substringAfterLast('.', "")?.equals("gif", ignoreCase = true) == true) {
        Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Gif, null, tint = Color.White, modifier = Modifier.size(34.dp))
                Text("Prévia GIF", color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
        return
    }
    AndroidView(
        factory = { context ->
            VideoView(context).apply {
                tag = uri.toString()
                setVideoURI(uri)
                setOnPreparedListener { player -> player.isLooping = true; start() }
            }
        },
        update = { view ->
            if (view.tag != uri.toString()) {
                view.tag = uri.toString()
                view.setVideoURI(uri)
                view.setOnPreparedListener { player -> player.isLooping = true; view.start() }
            }
        },
        modifier = modifier.background(Color.Black)
    )
}

@Composable
internal fun MotionLoader() {
    if (LocalReduceMotion.current) {
        Icon(Icons.Rounded.HourglassEmpty, contentDescription = null,
            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
    } else {
        val composition by rememberLottieComposition(
            LottieCompositionSpec.RawRes(R.raw.boot_loader)
        )
        LottieAnimation(
            composition = composition,
            iterations = LottieConstants.IterateForever,
            modifier = Modifier.size(68.dp)
        )
    }
}

@Composable
internal fun MotionSuccessMark() {
    if (LocalReduceMotion.current) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(56.dp))
    } else {
        val composition by rememberLottieComposition(
            LottieCompositionSpec.RawRes(R.raw.boot_success)
        )
        LottieAnimation(
            composition = composition,
            iterations = 1,
            modifier = Modifier.size(68.dp)
        )
    }
}

@Composable
internal fun StatePanel(title: String, description: String, loading: Boolean, retry: (() -> Unit)? = null) {
    CreatePanel {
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

