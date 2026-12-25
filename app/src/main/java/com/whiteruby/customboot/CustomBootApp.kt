package com.whiteruby.customboot

import com.whiteruby.customboot.data.TermsAcceptanceStore
import com.whiteruby.customboot.ui.theme.CustomBootTheme

import com.whiteruby.customboot.model.ExamplePost
import com.whiteruby.customboot.model.ExampleCategory
import com.whiteruby.customboot.model.Step
import com.whiteruby.customboot.model.Tab
import com.whiteruby.customboot.ui.theme.LocalReduceMotion

import android.os.Bundle
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.net.Uri
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import rikka.shizuku.Shizuku
import com.whiteruby.customboot.shizuku.ThemeInstallerClient
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomBootApp(
    introWasSeen: Boolean, blackIntroWasSeen: Boolean, themeInitial: String, motionInitial: Boolean,
    saveIntro: () -> Unit, saveBlackIntro: () -> Unit, saveTheme: (String) -> Unit, saveMotion: (Boolean) -> Unit,
    termsStore: TermsAcceptanceStore,
    workflow: MediaWorkflowViewModel
) {
    var theme by remember { mutableStateOf(themeInitial) }
    val dark = theme == "dark" || (theme == "system" && androidx.compose.foundation.isSystemInDarkTheme())
    var reduceMotion by remember { mutableStateOf(motionInitial) }
    var showInitialBlack by remember { mutableStateOf(!blackIntroWasSeen) }
    var intro by remember { mutableStateOf(!introWasSeen) }
    LaunchedEffect(showInitialBlack) {
        if (showInitialBlack) {
            delay(6_000L)
            saveBlackIntro()
            showInitialBlack = false
        }
    }
    var showTerms by remember { mutableStateOf(!termsStore.hasAcceptedTerms()) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    val step = workflow.step
    val selectedFileName = workflow.selectedFileName
    val mediaInfo = workflow.mediaInfo
    val mediaError = workflow.mediaError
    val generatedFile = workflow.generatedFile
    val generationProgress = workflow.progress
    val completedFrames = workflow.completedFrames
    val totalFrames = workflow.totalFrames
    val generationStage = workflow.generationStage
    var details by remember { mutableStateOf<ExamplePost?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var showBackupChoice by remember { mutableStateOf(false) }
    var backupDialogFile by remember { mutableStateOf<File?>(null) }
    var handledBackupFile by remember { mutableStateOf<String?>(null) }
    var selectedMrcFile by remember { mutableStateOf<File?>(null) }
    val displayStep = if (selectedMrcFile?.isFile == true) Step.DONE else step
    val systemContext = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val themeInstaller = remember(systemContext) { ThemeInstallerClient(systemContext) }
    var themeFiles by remember { mutableStateOf<List<String>>(emptyList()) }
    var themeLoading by remember { mutableStateOf(false) }
    var themeError by remember { mutableStateOf<String?>(null) }
    var themeDiagnostics by remember { mutableStateOf("") }
    var themeInstalling by remember { mutableStateOf(false) }
    var themeInstallSuccess by remember { mutableStateOf(false) }
    var shizukuStatus by remember { mutableStateOf("Desconectado") }
    var shizukuUid by remember { mutableIntStateOf(-1) }
    val shizukuBinderListener = remember {
        Shizuku.OnBinderReceivedListener { shizukuStatus = "Shizuku disponível. Autorize o acesso." }
    }
    val shizukuDeadListener = remember {
        Shizuku.OnBinderDeadListener {
            shizukuUid = -1
            shizukuStatus = "Conexão perdida"
        }
    }
    val loadThemeFiles: () -> Unit = {
        themeLoading = true
        themeError = null
        coroutineScope.launch(Dispatchers.IO) {
            val diagnosticsResult = try {
                Result.success(themeInstaller.getBootAnimationDiagnostics())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
            val filesResult = try {
                Result.success(themeInstaller.listBootAnimations())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
            withContext(Dispatchers.Main) {
                themeLoading = false
                themeDiagnostics = diagnosticsResult.getOrNull().orEmpty()
                filesResult.onSuccess { files ->
                    themeFiles = files
                    themeError = null
                }.onFailure {
                    themeError = it.message ?: "Não foi possível listar os arquivos .mrc."
                    themeDiagnostics = listOf(themeError.orEmpty(), themeDiagnostics)
                        .filter { it.isNotBlank() }.joinToString("\n\n")
                }
            }
        }
    }
    val bindThemeInstaller: () -> Unit = {
        themeInstaller.bind(
            onConnected = { loadThemeFiles() },
            onDisconnected = { themeError = "A conexão privilegiada foi perdida." }
        )
    }
    val shizukuPermissionListener = remember {
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == 7318) {
                if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    runCatching { Shizuku.getUid() }.onSuccess { uid ->
                        shizukuUid = uid
                        shizukuStatus = when (uid) {
                            0 -> {
                                bindThemeInstaller()
                                "Conectado via root"
                            }
                            2000 -> {
                                bindThemeInstaller()
                                "Conectado via ADB (shell)"
                            }
                            else -> "UID Shizuku não suportado: $uid"
                        }
                    }.onFailure { shizukuStatus = "Não foi possível verificar o nível de acesso" }
                } else shizukuStatus = "Permissão do Shizuku negada"
            }
        }
    }
    DisposableEffect(Unit) {
        Shizuku.addBinderReceivedListenerSticky(shizukuBinderListener)
        Shizuku.addBinderDeadListener(shizukuDeadListener)
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        onDispose {
            themeInstaller.unbind()
            Shizuku.removeBinderReceivedListener(shizukuBinderListener)
            Shizuku.removeBinderDeadListener(shizukuDeadListener)
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        }
    }
    val connectShizuku: () -> Unit = {
        try {
            if (!Shizuku.pingBinder()) {
                shizukuStatus = "Inicie o serviço no app Shizuku"
                systemContext.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")?.let(systemContext::startActivity)
            } else if (Shizuku.isPreV11()) {
                shizukuStatus = "Atualize o serviço Shizuku"
            } else if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                val uid = Shizuku.getUid()
                shizukuUid = uid
                shizukuStatus = when (uid) {
                    0 -> {
                        bindThemeInstaller()
                        "Conectado via root"
                    }
                    2000 -> {
                        bindThemeInstaller()
                        "Conectado via ADB (shell)"
                    }
                    else -> "UID Shizuku não suportado: $uid"
                }
            } else {
                Shizuku.requestPermission(7318)
                shizukuStatus = "Aguardando autorização"
            }
        } catch (error: Exception) {
            shizukuStatus = error.message ?: "Falha ao conectar ao Shizuku"
        }
    }
    val installThemeAnimation: (String) -> Unit = { targetName ->
        val source = selectedMrcFile?.takeIf { it.isFile } ?: generatedFile
        if (source == null) {
            themeError = "Gere um arquivo .mrc antes de substituir."
        } else {
            themeInstalling = true
            themeInstallSuccess = false
            coroutineScope.launch(Dispatchers.IO) {
                val result = try {
                    Result.success(
                        run {
                            require(source.isFile && source.length() > 0L) {
                                "O arquivo .mrc gerado não existe mais no armazenamento do app."
                            }
                            val transferDirectory = systemContext.getExternalFilesDir("shizuku-transfer")
                                ?: error("O Android não disponibilizou o armazenamento externo do app.")
                            check(transferDirectory.exists() || transferDirectory.mkdirs()) {
                                "Não foi possível criar a pasta temporária para o Shizuku."
                            }
                            val sharedSource = File(
                                transferDirectory,
                                "mrc-${UUID.randomUUID()}.mrc"
                            )
                            source.copyTo(sharedSource, overwrite = false)
                            check(sharedSource.isFile && sharedSource.length() == source.length()) {
                                "A cópia temporária do .mrc ficou incompleta."
                            }
                            val backupEnabled = systemContext
                                .getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
                                .getString("mrc_backup_mode", "ask") == "auto"
                            try {
                                themeInstaller.replaceBootAnimation(
                                    targetName,
                                    sharedSource.absolutePath,
                                    backupEnabled
                                )
                            } finally {
                                sharedSource.delete()
                            }
                        }
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Result.failure(error)
                }
                withContext(Dispatchers.Main) {
                    themeInstalling = false
                    result.onSuccess { backup ->
                        themeError = null
                        themeInstallSuccess = true
                        message = if (backup.isNotBlank()) {
                            "Boot animation substituída. Backup salvo em: $backup"
                        } else {
                            "Boot animation substituída. Backup permanente desativado."
                        }
                    }.onFailure { error ->
                        themeInstallSuccess = false
                        themeError = error.message ?: "Falha ao substituir a animação."
                    }
                }
            }
        }
    }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { systemContext.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = systemContext.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                ?: uri.lastPathSegment ?: "Mídia selecionada"
            workflow.selectMedia(systemContext.applicationContext, uri, name)
        }
    }
    val shareGeneratedFile: () -> Unit = {
        (selectedMrcFile?.takeIf { it.isFile } ?: generatedFile)?.let { file ->
            coroutineScope.launch {
                message = "Criando uma cópia .mrc para compartilhar…"
                try {
                    val contentUri = MrcShareExporter.createShareCopy(
                        systemContext.applicationContext, file
                    )
                    val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "application/octet-stream"
                        putExtra(android.content.Intent.EXTRA_STREAM, contentUri)
                        clipData = android.content.ClipData.newUri(
                            systemContext.contentResolver, file.name, contentUri
                        )
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    systemContext.startActivity(
                        android.content.Intent.createChooser(sendIntent, "Compartilhar arquivo .mrc")
                    )
                    message = "Cópia .mrc criada em Download/CustomBoot."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    message = "Falha ao criar a cópia .mrc: ${error.message ?: error.javaClass.simpleName}"
                }
            }
        }
    }
    val pickMedia: () -> Unit = { mediaPicker.launch(arrayOf("video/*", "image/gif")) }
    val resetMedia: () -> Unit = {
        workflow.reset()
    }
    val generateMrc: () -> Unit = {
        selectedMrcFile = null
        workflow.generate(systemContext.applicationContext) { message = it }
    }
    val posts = remember {
        mutableStateListOf(
            ExamplePost(1, "Protogen", R.raw.example_01, "example_01.mp4", 1),
            ExamplePost(2, "Shark", R.raw.example_02, "example_02.mp4", 2),
            ExamplePost(3, "Dragon >:3", R.raw.example_03, "example_03.mp4", 3),
            ExamplePost(4, "Silly", R.raw.example_04, "example_04.mp4", 4),
            ExamplePost(5, "Dance:3", R.raw.example_05, "example_05.mp4", 5),
            ExamplePost(6, "Sexy ;^;", R.raw.example_06, "example_06.mp4", 6),
            ExamplePost(7, "Sus", R.raw.example_07, "example_07.mp4", 7),
            ExamplePost(8, "Pelos", R.raw.example_08, "example_08.mp4", 8),
            ExamplePost(9, "Move Your Body", R.raw.example_09, "example_09.mp4", 9),
            ExamplePost(10, "Clássico 01", R.raw.classic_01, "classic_01.mp4", 1, ExampleCategory.CLASSIC),
            ExamplePost(11, "Clássico 02", R.raw.classic_02, "classic_02.mp4", 2, ExampleCategory.CLASSIC),
            ExamplePost(12, "Clássico 03", R.raw.classic_03, "classic_03.mp4", 3, ExampleCategory.CLASSIC),
            ExamplePost(14, "Clássico 05", R.raw.classic_05, "classic_05.mp4", 5, ExampleCategory.CLASSIC),
            ExamplePost(13, "Game 01", R.raw.game_01, "game_01.mp4", 1, ExampleCategory.GAME),
            ExamplePost(15, "Game 02", R.raw.game_02, "game_02.mp4", 2, ExampleCategory.GAME)
        )
    }
    LaunchedEffect(step, generatedFile) {
        val file = generatedFile
        if (step == Step.DONE && file != null && handledBackupFile != file.absolutePath) {
            handledBackupFile = file.absolutePath
            backupDialogFile = file
            val preferences = systemContext.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
            when (preferences.getString("mrc_backup_mode", "ask")) {
                "auto" -> {
                    MrcShareExporter.createShareCopy(systemContext.applicationContext, file)
                    message = "Backup automático salvo em Download/CustomBoot."
                }
                "off" -> Unit
                else -> showBackupChoice = true
            }
        }
    }
    val playback = remember { VideoPlaybackRegistry(systemContext.applicationContext, posts) }
    DisposableEffect(playback, systemContext) {
        val activity = systemContext.findComponentActivity()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> playback?.setForeground(true)
                Lifecycle.Event.ON_STOP -> playback?.setForeground(false)
                else -> Unit
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose {
            activity?.lifecycle?.removeObserver(observer)
            playback?.release()
        }
    }
    CustomBootTheme(dark = dark) {
      val systemBarsView = LocalView.current
      SideEffect {
          val window = systemContext.findComponentActivity()?.window
          if (window != null) {
              val controller = WindowCompat.getInsetsController(window, systemBarsView)
              controller.isAppearanceLightStatusBars = !dark
              controller.isAppearanceLightNavigationBars = !dark
          }
      }
      CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        if (workflow.awaitingOptimization) {
            val frameSizeLabel = android.text.format.Formatter.formatShortFileSize(
                systemContext, workflow.extractedFramesSize
            )
            AlertDialog(
                onDismissRequest = {
                    workflow.finishGeneration(systemContext.applicationContext, false) { message = it }
                },
                title = { Text("Frames criados") },
                text = {
                    Text(
                        if (mediaInfo?.isMp4 == true) {
                            "Os frames foram extraídos e ocupam $frameSizeLabel. Deseja otimizar as imagens JPEG antes de montar o arquivo .mrc? A otimização buscará uma redução de até 80%, mas o resultado depende do conteúdo. A resolução e a quantidade de quadros serão mantidas."
                        } else {
                            "Os frames foram extraídos e ocupam $frameSizeLabel. Deseja continuar sem otimização adicional? Para este formato, a prioridade é preservar a transparência e a qualidade original."
                        }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        workflow.finishGeneration(systemContext.applicationContext, true) { message = it }
                    }) { Text(if (mediaInfo?.isMp4 == true) "Sim, otimizar" else "Continuar") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        workflow.finishGeneration(systemContext.applicationContext, false) { message = it }
                    }) { Text("Não") }
                }
            )
        }
        if (showBackupChoice) {
            AlertDialog(
                onDismissRequest = { showBackupChoice = false },
                title = { Text("Backup do arquivo .mrc") },
                text = { Text("Como você prefere guardar uma cópia dos próximos arquivos criados?") },
                confirmButton = {
                    TextButton(onClick = {
                        val file = backupDialogFile
                        coroutineScope.launch(Dispatchers.IO) {
                            if (file != null && file.isFile) {
                                MrcShareExporter.createShareCopy(systemContext.applicationContext, file)
                            }
                            systemContext.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
                                .edit().putString("mrc_backup_mode", "auto").apply()
                            withContext(Dispatchers.Main) { message = "Backup automático ativado."; showBackupChoice = false }
                        }
                    }) { Text("Backup automático") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            systemContext.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
                                .edit().putString("mrc_backup_mode", "off").apply()
                            showBackupChoice = false
                            message = "Backup desativado."
                        }) { Text("Desativar") }
                        TextButton(onClick = {
                            systemContext.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
                                .edit().putString("mrc_backup_mode", "ask").apply()
                            showBackupChoice = false
                            message = "O aplicativo perguntará sobre backup nas próximas conversões."
                        }) { Text("Perguntar sempre") }
                    }
                }
            )
        }
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(message) {
            message?.let { snackbar.showSnackbar(it, duration = SnackbarDuration.Short); message = null }
        }
        when {
            showInitialBlack -> Box(Modifier.fillMaxSize().background(Color.Black))
            intro -> IntroVideoScreen(
                onFinish = { intro = false; saveIntro() }
            )
            showTerms -> TermsScreen(termsStore) { showTerms = false }
            else -> {
                AppShell(
                    tab = tab,
                    showChrome = details == null,
                    snackbarHostState = snackbar,
                    onTabSelected = { tab = it }
                ) { padding ->
                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
                    contentKey = { it },
                    transitionSpec = {
                        if (reduceMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            val forward = targetState.ordinal > initialState.ordinal
                            val enterOffset = if (forward) 26 else -26
                            val exitOffset = -enterOffset
                            (fadeIn(tween(210, easing = LinearOutSlowInEasing)) +
                                slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { enterOffset }) togetherWith
                                (fadeOut(tween(150, easing = FastOutLinearInEasing)) +
                                    slideOutHorizontally(tween(230, easing = FastOutLinearInEasing)) { exitOffset })
                        }
                    },
                    label = "tab-motion"
                ) { selected ->
                    AnimatedContent(
                        targetState = details,
                        transitionSpec = {
                            if (reduceMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (fadeIn(tween(180)) + slideInVertically(
                                    spring(dampingRatio = 0.82f, stiffness = 420f)
                                ) { it / 14 }) togetherWith
                                    (fadeOut(tween(130)) + slideOutVertically(tween(150)) { -it / 18 })
                            }
                        },
                        label = "post-detail-transition"
                    ) { selectedDetails ->
                    if (selectedDetails != null) {
                        playback?.let { registry ->
                            PostDetails(selectedDetails, registry, { details = null }) {
                                val uri = Uri.parse("android.resource://${systemContext.packageName}/${selectedDetails.videoRes}")
                                selectedMrcFile = null
                                workflow.selectMedia(systemContext.applicationContext, uri, selectedDetails.title)
                                details = null
                                tab = Tab.CREATE
                                message = "Exemplo selecionado. Gere o .mrc para depois aplicar pelo Shizuku."
                            }
                        }
                    } else when (selected) {
                        Tab.HOME -> playback?.let { playerRegistry ->
                            HomeScreen(posts, { details = it }, { message = it },
                                playerRegistry, active = tab == Tab.HOME && details == null,
                                onCreate = { tab = Tab.CREATE })
                        }
                        Tab.CREATE -> playback?.let {
                            CreateScreen(displayStep, generationProgress, completedFrames, totalFrames, generationStage, selectedFileName, workflow.selectedUri, mediaInfo,
                                (selectedMrcFile ?: generatedFile)?.name, mediaError, shizukuStatus, shizukuUid == 0 || shizukuUid == 2000, connectShizuku,
                                themeFiles, themeLoading, themeError, themeDiagnostics, themeInstalling, themeInstallSuccess,
                                { themeInstallSuccess = false; if (shizukuUid == 0 || shizukuUid == 2000) bindThemeInstaller() else connectShizuku() },
                                installThemeAnimation, pickMedia, generateMrc, workflow::cancelGeneration,
                                resetMedia, shareGeneratedFile, { message = it })
                        }
                        Tab.PROJECTS -> playback?.let { registry -> ProjectsScreen(posts, generatedFile?.name, { details = it }, { tab = Tab.HOME }, { message = it }, registry, active = tab == Tab.PROJECTS && details == null) { file ->
                            selectedMrcFile = file
                            tab = Tab.CREATE
                            message = "Arquivo selecionado. Conecte o Shizuku e escolha onde aplicar."
                        } }
                        Tab.SETTINGS -> SettingsScreen(theme, reduceMotion,
                            { value -> theme = value; saveTheme(value) },
                            { value -> reduceMotion = value; saveMotion(value) },
                            { intro = true })
                    }
                    }
                }
            }
            }
        }
      }
    }
}


private fun Context.findComponentActivity(): ComponentActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return current as? ComponentActivity
}
