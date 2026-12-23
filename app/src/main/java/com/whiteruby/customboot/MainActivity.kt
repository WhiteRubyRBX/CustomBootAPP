package com.whiteruby.customboot

import android.os.Bundle
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.net.Uri
import android.widget.ImageView
import androidx.activity.ComponentActivity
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal val Brand = Color(0xFF5865F2)
internal val Lavender = Brand
internal val LavenderSoft = Color(0xFFBFC5FF)
internal val Mint = Color(0xFF5EE0C0)
internal val Orange = Color(0xFFFF8A5B)
internal val CanvasLight = Color(0xFFF5F6F8)
internal val CanvasDark = Color(0xFF0F1013)
internal val SurfaceDark = Color(0xFF191B20)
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
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("customboot-ui", MODE_PRIVATE)
        setContent {
            CustomBootApp(
                introWasSeen = prefs.getBoolean("intro_seen", false),
                themeInitial = prefs.getString("theme", "system") ?: "system",
                motionInitial = prefs.getBoolean("reduce_motion", false),
                saveIntro = { prefs.edit().putBoolean("intro_seen", true).apply() },
                saveTheme = { prefs.edit().putString("theme", it).apply() },
                saveMotion = { prefs.edit().putBoolean("reduce_motion", it).apply() },
                accountStore = LocalAccountStore(applicationContext)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomBootApp(
    introWasSeen: Boolean, themeInitial: String, motionInitial: Boolean,
    saveIntro: () -> Unit, saveTheme: (String) -> Unit, saveMotion: (Boolean) -> Unit,
    accountStore: LocalAccountStore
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
    var step by remember { mutableStateOf(Step.EMPTY) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var mediaInfo by remember { mutableStateOf<MediaInfo?>(null) }
    var mediaError by remember { mutableStateOf<String?>(null) }
    var generatedFile by remember { mutableStateOf<File?>(null) }
    var generationProgress by remember { mutableFloatStateOf(0f) }
    var details by remember { mutableStateOf<ExamplePost?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val systemContext = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { systemContext.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            selectedUri = uri
            selectedFileName = systemContext.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                ?: uri.lastPathSegment ?: "Mídia selecionada"
            mediaInfo = null; mediaError = null; generatedFile = null; step = Step.ANALYZING
            coroutineScope.launch {
                runCatching { withContext(Dispatchers.IO) { MediaAnalyzer.analyze(systemContext, uri) } }
                    .onSuccess { info -> mediaInfo = info; step = Step.READY; message = "Mídia analisada e pronta para conversão." }
                    .onFailure { error -> mediaError = error.message ?: "Não foi possível analisar esta mídia."; step = Step.ERROR }
            }
        }
    }
    val shareGeneratedFile: () -> Unit = {
        generatedFile?.let { file ->
            val contentUri = androidx.core.content.FileProvider.getUriForFile(systemContext, "${systemContext.packageName}.provider", file)
            val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "application/zip"; putExtra(android.content.Intent.EXTRA_STREAM, contentUri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            systemContext.startActivity(android.content.Intent.createChooser(sendIntent, "Exportar boot animation"))
        }
    }
    val pickMedia: () -> Unit = { mediaPicker.launch(arrayOf("video/*", "image/gif")) }
    val resetMedia: () -> Unit = {
        selectedUri = null; selectedFileName = null; mediaInfo = null; mediaError = null
        generatedFile = null; generationProgress = 0f; step = Step.EMPTY
    }
    val generateMrc: () -> Unit = {
        val uri = selectedUri; val info = mediaInfo
        if (uri != null && info != null && step == Step.READY) {
            step = Step.GENERATING; generationProgress = 0f; mediaError = null
            coroutineScope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val outputDirectory = File(systemContext.filesDir, "generated").apply { mkdirs() }
                        MrcGenerator.generate(systemContext, uri, systemContext.cacheDir, outputDirectory, info) { fraction ->
                            generationProgress = fraction.coerceIn(0f, 1f)
                        }
                    }
                }.onSuccess { file -> generatedFile = file; generationProgress = 1f; step = Step.DONE; message = "Arquivo .mrc gerado e validado." }
                    .onFailure { error -> mediaError = error.message ?: "Falha ao gerar o arquivo .mrc."; step = Step.ERROR }
            }
        }
    }
    val posts = remember {
        mutableStateListOf(
            ExamplePost(1, "Exemplo local 01", R.raw.example_01, "example_01.mp4", 1),
            ExamplePost(2, "Exemplo local 02", R.raw.example_02, "example_02.mp4", 2),
            ExamplePost(3, "Exemplo local 03", R.raw.example_03, "example_03.mp4", 3),
            ExamplePost(4, "Exemplo local 04", R.raw.example_04, "example_04.mp4", 4),
            ExamplePost(5, "Exemplo local 05", R.raw.example_05, "example_05.mp4", 5),
            ExamplePost(6, "Exemplo local 06", R.raw.example_06, "example_06.mp4", 6),
            ExamplePost(7, "Exemplo local 07", R.raw.example_07, "example_07.mp4", 7),
            ExamplePost(8, "Exemplo local 08", R.raw.example_08, "example_08.mp4", 8),
            ExamplePost(9, "Exemplo local 09", R.raw.example_09, "example_09.mp4", 9)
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
        primary = Color(0xFF8D96FF), onPrimary = Color(0xFF10111A),
        primaryContainer = Color(0xFF282C52), onPrimaryContainer = Color(0xFFDDE0FF),
        secondary = Mint, onSecondary = Color(0xFF10251E),
        secondaryContainer = Color(0xFF203B35), onSecondaryContainer = Color(0xFFC8F6E8),
        tertiary = Color(0xFFFFA47D), onTertiary = Color(0xFF2A160D),
        background = CanvasDark, onBackground = Color(0xFFECEEF2),
        surface = SurfaceDark, onSurface = Color(0xFFECEEF2),
        surfaceVariant = Color(0xFF24262D), onSurfaceVariant = Color(0xFFA3A9B4),
        outline = Color(0xFF686D78), outlineVariant = Color(0xFF343740),
        error = Color(0xFFFFB4AB)
    ) else lightColorScheme(
        primary = Brand, onPrimary = Color.White,
        primaryContainer = Color(0xFFECEEFE), onPrimaryContainer = Color(0xFF2F3AB2),
        secondary = Color(0xFF137A67), onSecondary = Color.White,
        secondaryContainer = Color(0xFFDDF5EE), onSecondaryContainer = Color(0xFF123B33),
        tertiary = Orange, onTertiary = Color(0xFF351A0D),
        background = CanvasLight, onBackground = Color(0xFF17191D),
        surface = Color.White, onSurface = Color(0xFF17191D),
        surfaceVariant = Color(0xFFECEEF2), onSurfaceVariant = Color(0xFF626873),
        outline = Color(0xFF858B96), outlineVariant = Color(0xFFE1E4EA)
    )
    MaterialTheme(colorScheme = scheme) {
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
                modifier = Modifier.fillMaxSize().background(
                    Brush.radialGradient(
                        colors = listOf(Brand.copy(alpha = .105f), MaterialTheme.colorScheme.background),
                        radius = 1250f
                    )
                ),
                containerColor = MaterialTheme.colorScheme.background.copy(alpha = .965f),
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    TopAppBar(
                        title = { Column {
                            Text(if (tab == Tab.HOME) "CustomBoot" else when (tab) {
                                Tab.CREATE -> "Criar animação"
                                Tab.PROJECTS -> "Projetos"
                                Tab.SETTINGS -> "Ajustes"
                                Tab.PROFILE -> "Perfil"
                                else -> "CustomBoot"
                            }, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        } },
                        actions = {
                            IconButton(onClick = { tab = Tab.PROFILE }) {
                                if (account?.avatarUri?.isNotBlank() == true) {
                                    AvatarMedia(account!!.avatarUri, account!!.avatarIsVideo, Modifier.size(34.dp).clip(CircleShape))
                                } else Icon(Icons.Rounded.AccountCircle, contentDescription = "Abrir perfil")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background.copy(alpha = .78f),
                            scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = .92f)
                        )
                    )
                },
                bottomBar = {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                            .shadow(18.dp, RoundedCornerShape(28.dp)),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = .88f),
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(Color.White.copy(alpha = .55f), Brand.copy(alpha = .22f), Mint.copy(alpha = .18f))
                            )
                        ),
                        tonalElevation = 0.dp
                    ) {
                    NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
                        Tab.entries.forEach { destination ->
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
                                icon = { Icon(icon, destination.title) },
                                label = { Text(destination.title) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = Brand.copy(alpha = .15f),
                                    selectedIconColor = Brand,
                                    selectedTextColor = Brand
                                )
                            )
                        }
                    }
                    }
                }
            ) { padding ->
                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.fillMaxSize().padding(padding),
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
                    when (selected) {
                        Tab.HOME -> playback?.let { playerRegistry ->
                            HomeScreen(posts, sortTop, { sortTop = it }, { details = it }, { message = it },
                                { tab = Tab.CREATE }, playerRegistry, active = tab == Tab.HOME && details == null)
                        }
                        Tab.CREATE -> playback?.let {
                            CreateScreen(step, generationProgress, selectedFileName, mediaInfo, generatedFile?.name, mediaError,
                                pickMedia, generateMrc, resetMedia, shareGeneratedFile, { message = it })
                        }
                        Tab.PROJECTS -> playback?.let { registry -> ProjectsScreen(posts, generatedFile?.name, { details = it }, { tab = Tab.HOME }, { message = it }, registry, active = tab == Tab.PROJECTS && details == null) }
                        Tab.SETTINGS -> SettingsScreen(theme, reduceMotion, false, account != null,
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
                details?.let { post ->
                    ModalBottomSheet(onDismissRequest = { details = null }) {
                        playback?.let { PostDetails(post, it) { details = null } }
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
