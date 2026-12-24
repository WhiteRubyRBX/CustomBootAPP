package com.whiteruby.customboot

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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal val Brand = Color(0xFFFF7A33)
internal val Lavender = Brand
internal val LavenderSoft = Color(0xFFFF9C66)
internal val Mint = Color(0xFF90D7A2)
internal val Orange = Color(0xFFFF7A33)
internal val CanvasLight = Color(0xFFF7F4F3)
internal val CanvasDark = Color(0xFF151011)
internal val SurfaceDark = Color(0xFF201819)
internal val LocalReduceMotion = staticCompositionLocalOf { false }

internal enum class Tab(val title: String) { HOME("Início"), CREATE("Criar"), PROJECTS("Projetos"), SETTINGS("Ajustes"), PROFILE("Perfil") }
internal enum class Step { EMPTY, ANALYZING, READY, GENERATING, DONE, ERROR }
internal enum class AuthPage { LOGIN, SIGNUP, FORGOT, SENT }

internal class ExamplePost(
    val id: Int,
    val title: String,
    val videoRes: Int,
    val fileName: String,
    val order: Int
) {
    var vote by mutableIntStateOf(0)
    var saved by mutableStateOf(false)
    var mediaInfo by mutableStateOf<MediaInfo?>(null)
    var mediaInfoError by mutableStateOf(false)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val prefs = getSharedPreferences("customboot-ui", MODE_PRIVATE)
        val workflow = ViewModelProvider(this)[MediaWorkflowViewModel::class.java]
        setContent {
            CustomBootApp(
                introWasSeen = prefs.getBoolean("intro_seen", false),
                themeInitial = prefs.getString("theme", "dark") ?: "dark",
                motionInitial = prefs.getBoolean("reduce_motion", false),
                saveIntro = { prefs.edit().putBoolean("intro_seen", true).apply() },
                saveTheme = { prefs.edit().putString("theme", it).apply() },
                saveMotion = { prefs.edit().putBoolean("reduce_motion", it).apply() },
                accountStore = LocalAccountStore(applicationContext),
                workflow = workflow
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomBootApp(
    introWasSeen: Boolean, themeInitial: String, motionInitial: Boolean,
    saveIntro: () -> Unit, saveTheme: (String) -> Unit, saveMotion: (Boolean) -> Unit,
    accountStore: LocalAccountStore,
    workflow: MediaWorkflowViewModel
) {
    var theme by remember { mutableStateOf(themeInitial) }
    val dark = theme == "dark" || (theme == "system" && androidx.compose.foundation.isSystemInDarkTheme())
    var reduceMotion by remember { mutableStateOf(motionInitial) }
    var intro by remember { mutableStateOf(!introWasSeen) }
    var firstIntro by remember { mutableStateOf(!introWasSeen) }
    var auth by remember { mutableStateOf(accountStore.current() == null) }
    var authPage by remember { mutableStateOf(AuthPage.LOGIN) }
    var account by remember { mutableStateOf(accountStore.current()) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    var sortTop by remember { mutableStateOf(false) }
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
            val diagnosticsResult = runCatching { themeInstaller.getBootAnimationDiagnostics() }
            val filesResult = runCatching { themeInstaller.listBootAnimations() }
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
        } catch (error: Throwable) {
            shizukuStatus = error.message ?: "Falha ao conectar ao Shizuku"
        }
    }
    val installThemeAnimation: (String) -> Unit = { targetName ->
        val source = generatedFile
        if (source == null) {
            themeError = "Gere um arquivo .mrc antes de substituir."
        } else {
            themeInstalling = true
            themeInstallSuccess = false
            coroutineScope.launch(Dispatchers.IO) {
                val result = runCatching {
                    require(source.isFile && source.length() > 0L) {
                        "O arquivo .mrc gerado não existe mais no armazenamento do app."
                    }
                    val transferDirectory = systemContext.getExternalFilesDir("shizuku-transfer")
                        ?: error("O Android não disponibilizou o armazenamento externo do app.")
                    check(transferDirectory.exists() || transferDirectory.mkdirs()) {
                        "Não foi possível criar a pasta temporária para o Shizuku."
                    }
                    val sharedSource = File(transferDirectory, source.name)
                    source.copyTo(sharedSource, overwrite = true)
                    check(sharedSource.isFile && sharedSource.length() == source.length()) {
                        "A cópia temporária do .mrc ficou incompleta."
                    }
                    try {
                        themeInstaller.replaceBootAnimation(targetName, sharedSource.absolutePath)
                    } finally {
                        sharedSource.delete()
                    }
                }
                withContext(Dispatchers.Main) {
                    themeInstalling = false
                    result.onSuccess { backup ->
                        themeError = null
                        themeInstallSuccess = true
                        message = "Boot animation substituída. Backup salvo em: $backup"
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
        generatedFile?.let { file ->
            coroutineScope.launch {
                message = "Criando uma cópia .mrc para compartilhar…"
                runCatching {
                    MrcShareExporter.createShareCopy(systemContext.applicationContext, file)
                }.onSuccess { contentUri ->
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
                }.onFailure { error ->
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
        workflow.generate(systemContext.applicationContext) { message = it }
    }
    val posts = remember {
        mutableStateListOf(
            ExamplePost(1, "Anel orbital", R.raw.example_01, "example_01.mp4", 1),
            ExamplePost(2, "Ondas verdes", R.raw.example_02, "example_02.mp4", 2),
            ExamplePost(3, "Bloco pulsante", R.raw.example_03, "example_03.mp4", 3)
        )
    }
    val playback = remember(account?.username) {
        account?.let { VideoPlaybackRegistry(systemContext.applicationContext, posts) }
    }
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
    val scheme = if (dark) darkColorScheme(
        primary = Color(0xFFFF7A33), onPrimary = Color(0xFF220C00),
        primaryContainer = Color(0xFF4B2414), onPrimaryContainer = Color(0xFFFFD6C0),
        secondary = Color(0xFFFF9C66), onSecondary = Color(0xFF220C00),
        secondaryContainer = Color(0xFF2C2223), onSecondaryContainer = Color(0xFFF5EDE8),
        tertiary = Color(0xFF90D7A2), onTertiary = Color(0xFF102417),
        background = Color(0xFF151011), onBackground = Color(0xFFF5EDE8),
        surface = Color(0xFF201819), onSurface = Color(0xFFF5EDE8),
        surfaceVariant = Color(0xFF2C2223), onSurfaceVariant = Color(0xFFBBABA8),
        outline = Color(0xFF4C3C3E), outlineVariant = Color(0xFF322728),
        error = Color(0xFFFF8DA1)
    ) else lightColorScheme(
        primary = Color(0xFFA93D08), onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE0CF), onPrimaryContainer = Color(0xFF5C1F00),
        secondary = Color(0xFFA93D08), onSecondary = Color.White,
        secondaryContainer = Color(0xFFEFE9E7), onSecondaryContainer = Color(0xFF5C1F00),
        tertiary = Color(0xFF176B3A), onTertiary = Color.White,
        background = Color(0xFFF7F4F3), onBackground = Color(0xFF211719),
        surface = Color.White, onSurface = Color(0xFF211719),
        surfaceVariant = Color(0xFFEFE9E7), onSurfaceVariant = Color(0xFF6C5C5E),
        outline = Color(0xFFCDBFBD), outlineVariant = Color(0xFFE5DCDA),
        error = Color(0xFFB3123A)
    )
    val baseTypography = Typography()
    val fredoka = FontFamily(Font(R.font.fredoka, FontWeight.Normal))
    val appTypography = baseTypography.copy(
        displayLarge = baseTypography.displayLarge.copy(fontFamily = fredoka),
        displayMedium = baseTypography.displayMedium.copy(fontFamily = fredoka),
        displaySmall = baseTypography.displaySmall.copy(fontFamily = fredoka),
        headlineLarge = baseTypography.headlineLarge.copy(fontFamily = fredoka),
        headlineMedium = baseTypography.headlineMedium.copy(fontFamily = fredoka),
        headlineSmall = baseTypography.headlineSmall.copy(fontFamily = fredoka),
        titleLarge = baseTypography.titleLarge.copy(fontFamily = fredoka),
        titleMedium = baseTypography.titleMedium.copy(fontFamily = fredoka)
    )
    MaterialTheme(colorScheme = scheme, typography = appTypography) {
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
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(message) {
            message?.let { snackbar.showSnackbar(it, duration = SnackbarDuration.Short); message = null }
        }
        when {
            intro -> IntroScreen(reduceMotion) {
                intro = false; saveIntro(); if (firstIntro) { auth = true; firstIntro = false }
            }
            auth -> LocalAuthScreen(accountStore) { signedAccount ->
                account = signedAccount; auth = false; message = "Bem-vindo, " + signedAccount.displayName + "."
            }
            else -> {
                Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    if (details == null) {
                        TopAppBar(
                            title = { Text(if (tab == Tab.HOME) "CustomBoot" else when (tab) {
                                Tab.CREATE -> "Criar animação"
                                Tab.PROJECTS -> "Projetos"
                                Tab.SETTINGS -> "Ajustes"
                                Tab.PROFILE -> "Perfil"
                                else -> "CustomBoot"
                            }, fontSize = 24.sp, fontWeight = FontWeight.Bold) },
                            actions = {
                                IconButton(onClick = { tab = Tab.PROFILE }, modifier = Modifier.semantics { contentDescription = "Abrir perfil" }) {
                                    if (account?.avatarUri?.isNotBlank() == true) {
                                        AvatarMedia(account!!.avatarUri, account!!.avatarIsVideo, Modifier.size(32.dp).clip(CircleShape))
                                    } else Icon(Icons.Rounded.AccountCircle, contentDescription = "Abrir perfil")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                scrolledContainerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                },
                bottomBar = {
                    if (details == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        Tab.entries.filter { it != Tab.PROFILE }.forEach { destination ->
                            val icon = when (destination) {
                                Tab.HOME -> Icons.Rounded.Home
                                Tab.CREATE -> Icons.Rounded.Add
                                Tab.PROJECTS -> Icons.Rounded.Folder
                                Tab.SETTINGS -> Icons.Rounded.Settings
                                Tab.PROFILE -> Icons.Rounded.Person
                            }
                            NavigationBarItem(
                                selected = tab == destination,
                                onClick = { tab = destination },
                                icon = {
                                    val iconScale by animateFloatAsState(
                                        targetValue = if (tab == destination) 1.08f else 1f,
                                        animationSpec = if (reduceMotion) snap() else spring(
                                            dampingRatio = 0.62f,
                                            stiffness = 520f
                                        ),
                                        label = "navigation-icon-${destination.name}"
                                    )
                                    Icon(
                                        icon,
                                        destination.title,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                    )
                                },
                                label = { Text(destination.title) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                    }
                }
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
                        playback?.let { registry -> PostDetails(selectedDetails, registry) { details = null } }
                    } else when (selected) {
                        Tab.HOME -> playback?.let { playerRegistry ->
                            HomeScreen(posts, sortTop, { sortTop = it }, { details = it }, { message = it },
                                playerRegistry, active = tab == Tab.HOME && details == null)
                        }
                        Tab.CREATE -> playback?.let {
                            CreateScreen(step, generationProgress, completedFrames, totalFrames, generationStage, selectedFileName, workflow.selectedUri, mediaInfo,
                                generatedFile?.name, mediaError, shizukuStatus, shizukuUid == 0 || shizukuUid == 2000, connectShizuku,
                                themeFiles, themeLoading, themeError, themeDiagnostics, themeInstalling, themeInstallSuccess,
                                { themeInstallSuccess = false; if (shizukuUid == 0 || shizukuUid == 2000) bindThemeInstaller() else connectShizuku() },
                                installThemeAnimation, pickMedia, generateMrc, workflow::cancelGeneration,
                                resetMedia, shareGeneratedFile, { message = it })
                        }
                        Tab.PROJECTS -> playback?.let { registry -> ProjectsScreen(posts, generatedFile?.name, { details = it }, { tab = Tab.HOME }, { message = it }, registry, active = tab == Tab.PROJECTS && details == null) }
                        Tab.SETTINGS -> SettingsScreen(theme, reduceMotion, account?.username == "visitante", account != null && account?.username != "visitante",
                            { value -> theme = value; saveTheme(value) },
                            { value -> reduceMotion = value; saveMotion(value) },
                            { intro = true }, { tab = Tab.PROFILE })
                        Tab.PROFILE -> account?.let { current ->
                            ProfileScreen(current, accountStore, { account = it }) {
                                accountStore.logout(); account = null; authPage = AuthPage.LOGIN; auth = true; tab = Tab.HOME
                            }
                        } ?: run { auth = true; tab = Tab.HOME }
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
