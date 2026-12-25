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
import androidx.compose.ui.graphics.asImageBitmap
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
import kotlinx.coroutines.withContext


@Composable
internal fun ProjectsScreen(
    posts: SnapshotStateList<ExamplePost>,
    generatedFileName: String?,
    details: (ExamplePost) -> Unit,
    home: () -> Unit,
    toast: (String) -> Unit,
    playback: VideoPlaybackRegistry,
    active: Boolean,
    onApplyMrc: (java.io.File) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var libraryFiles by remember { mutableStateOf<List<java.io.File>>(emptyList()) }
    var importing by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    val refreshLibrary: () -> Unit = {
        libraryFiles = java.io.File(context.filesDir, "generated")
            .listFiles { file -> file.isFile && file.extension.equals("mrc", true) }
            ?.sortedByDescending { it.lastModified() }.orEmpty().toList()
    }
    val importPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importing = true
                importError = null
                var importedDestination: java.io.File? = null
                try {
                    val directory = java.io.File(context.filesDir, "generated").apply { mkdirs() }
                    val displayName = context.contentResolver.query(
                        uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
                    )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                        ?: "arquivo-importado.mrc"
                    val safeName = displayName.substringAfterLast('/').substringBeforeLast('.', displayName)
                        .replace(Regex("[^A-Za-z0-9._-]"), "_").take(48).ifBlank { "Importado" }
                    val destination = java.io.File(directory, "Imported-$safeName-${System.currentTimeMillis()}.mrc")
                    importedDestination = destination
                    withContext(kotlinx.coroutines.Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            destination.outputStream().buffered().use { output -> input.copyTo(output) }
                        } ?: error("Não foi possível abrir o arquivo selecionado.")
                        require(destination.length() in 1..(512L * 1024L * 1024L)) {
                            "O arquivo está vazio ou excede o limite de 512 MB."
                        }
                        java.util.zip.ZipFile(destination).use { zip ->
                            val desc = zip.getEntry("desc.txt") ?: error("Este arquivo não contém desc.txt.")
                            require(desc.size in 1..4096) { "O desc.txt é inválido." }
                            val lines = zip.getInputStream(desc).bufferedReader().use { it.readLines() }
                            require(lines.size >= 2 && lines.first().matches(Regex("\\d+ \\d+ \\d+"))) {
                                "O cabeçalho do desc.txt não corresponde ao formato MRC."
                            }
                            require(lines.drop(1).any { it.matches(Regex("c \\d+ \\d+ part\\d+")) }) {
                                "Nenhuma pasta partN válida foi encontrada."
                            }
                            require(findFirstMrcFrame(zip) != null) {
                                "O primeiro quadro da pasta part0 não foi encontrado. O arquivo precisa conter um quadro inicial, como 1_00000.jpg, 1_00000.png ou 00000.png."
                            }
                        }
                    }
                    refreshLibrary()
                    toast("Arquivo .mrc importado para Sua biblioteca.")
                } catch (error: Exception) {
                    importedDestination?.delete()
                    importError = error.message ?: "Não foi possível importar este .mrc."
                } finally {
                    importing = false
                }
            }
        }
    }
    LaunchedEffect(generatedFileName) { refreshLibrary() }
    val saved = posts.filter { it.saved }
    LazyColumn(
        Modifier.fillMaxSize().rubberBandOverscroll(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sua biblioteca", style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { importPicker.launch(arrayOf("application/octet-stream", "application/zip", "*/*")) },
                    enabled = !importing) {
                    Icon(Icons.Rounded.FileOpen, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (importing) "Importando…" else "Importar .mrc")
                }
            }
            importError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        if (libraryFiles.isNotEmpty()) {
            item {
                Text("Arquivos .mrc", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
            }
            items(libraryFiles, key = { it.absolutePath }) { file ->
                MrcLibraryCard(file, onApplyMrc)
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Animações salvas", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                    Text(saved.size.toString(), Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(painterResource(R.drawable.mascote_sem_fundo), "Mascote do CustomBoot",
                            Modifier.size(width = 104.dp, height = 96.dp))
                        Text("Nenhuma animação salva", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold)
                        Text("Salve as animações de inspiração para encontrá-las aqui.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        OutlinedButton(onClick = home, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Explorar animações")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        } else {
            items(saved, key = { it.id }) { post -> PostCard(post, details, toast, playback, active) }
        }
    }
}

private fun findFirstMrcFrame(zip: java.util.zip.ZipFile): java.util.zip.ZipEntry? {
    // Xiaomi MRC costuma usar 1_00000, enquanto bootanimation.zip padrão
    // também pode usar 00000. Aceita extensões comuns sem exigir um único padrão.
    val firstFrameNames = setOf("1_00000", "00000")
    return zip.entries().asSequence().firstOrNull { entry ->
        if (entry.isDirectory || !entry.name.startsWith("part0/")) return@firstOrNull false
        val fileName = entry.name.substringAfterLast('/')
        val baseName = fileName.substringBeforeLast('.', missingDelimiterValue = "")
        val extension = fileName.substringAfterLast('.', "").lowercase()
        baseName in firstFrameNames && extension in setOf("png", "jpg", "jpeg", "webp", "bmp")
    }
}

@Composable
private fun MrcLibraryCard(file: java.io.File, onApply: (java.io.File) -> Unit) {
    var cover by remember(file.absolutePath) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(file.absolutePath, file.lastModified()) {
        cover = withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                java.util.zip.ZipFile(file).use { zip ->
                    val entry = findFirstMrcFrame(zip) ?: return@use null
                    val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }
                    zip.getInputStream(entry).use { android.graphics.BitmapFactory.decodeStream(it, null, options) }
                }
            }.getOrNull()
        }
    }
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (cover != null) {
                Image(cover!!.asImageBitmap(), contentDescription = "Prévia de ${file.name}",
                    modifier = Modifier.size(width = 76.dp, height = 104.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop)
            } else {
                Box(Modifier.size(width = 76.dp, height = 104.dp).clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Movie, null, modifier = Modifier.size(30.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(file.nameWithoutExtension, fontWeight = FontWeight.Bold, maxLines = 2)
                if (file.name.startsWith("Imported-", true)) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
                        Text("Importado", Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                } else {
                    Text("Criado neste dispositivo", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(android.text.format.Formatter.formatFileSize(LocalContext.current, file.length()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { onApply(file) }, modifier = Modifier.heightIn(min = 38.dp)) {
                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Aplicar")
                }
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
                Text("Backup de segurança", fontWeight = FontWeight.SemiBold)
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
                Text("Controla as cópias permanentes do .mrc gerado e da animação original ao substituir. Em “Desativado”, nenhuma cópia permanente é criada.", style = MaterialTheme.typography.bodySmall,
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
