package com.whiteruby.customboot

import android.os.Bundle
import android.os.Build
import android.net.Uri
import android.widget.ImageView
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
import androidx.compose.ui.viewinterop.AndroidView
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

internal val Brand = Color(0xFFB9A5F5)
internal val Lavender = Color(0xFFB9A5F5)
internal val LavenderSoft = Color(0xFFD7CBFF)
internal val Mint = Color(0xFFA9DCCB)
internal val Orange = Color(0xFFFFB18C)
internal val CanvasLight = Color(0xFFF6F3FA)
internal val CanvasDark = Color(0xFF000000)
internal val SurfaceDark = Color(0xFF100D16)
internal val LocalReduceMotion = staticCompositionLocalOf { false }

internal enum class Tab(val title: String) { HOME("Início"), CREATE("Criar"), PROJECTS("Projetos"), SETTINGS("Ajustes"), PROFILE("Perfil") }
internal enum class Step { EMPTY, ANALYZING, READY, GENERATING, DONE, ERROR }
internal enum class AuthPage { LOGIN, SIGNUP, FORGOT, SENT }

internal class ExamplePost(val id: Int, val title: String, val art: Int, val seconds: Int, val fps: Int, val resolution: String, val order: Int) {
    var vote by mutableIntStateOf(0)
    var saved by mutableStateOf(false)
    val frames get() = seconds * fps
    val folders get() = (frames + 51) / 52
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
    val progress = remember { Animatable(0f) }
    var generated by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<ExamplePost?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val posts = remember {
        mutableStateListOf(
            ExamplePost(1, "Anel orbital", 0, 4, 30, "1080 × 2400", 1),
            ExamplePost(2, "Ondas verdes", 1, 6, 24, "1080 × 2400", 2),
            ExamplePost(3, "Bloco pulsante", 2, 3, 30, "720 × 1600", 3)
        )
    }
    val systemContext = androidx.compose.ui.platform.LocalContext.current
    val scheme = if (dark) darkColorScheme(
        primary = Lavender, onPrimary = Color(0xFF211631),
        primaryContainer = Color(0xFF302343), onPrimaryContainer = LavenderSoft,
        secondary = LavenderSoft, onSecondary = Color(0xFF241A35),
        secondaryContainer = Color(0xFF2B2139), onSecondaryContainer = Color(0xFFE5DCFF),
        tertiary = Mint, onTertiary = Color(0xFF10251E),
        background = Color(0xFF000000), onBackground = Color(0xFFF4EFFB),
        surface = SurfaceDark, onSurface = Color(0xFFF4EFFB),
        surfaceVariant = Color(0xFF211A2B), onSurfaceVariant = Color(0xFFC2B7D2),
        outline = Color(0xFF594D68), outlineVariant = Color(0xFF342A40),
        error = Color(0xFFFFB4AB)
    ) else lightColorScheme(
        primary = Color(0xFF7155A8), onPrimary = Color.White,
        primaryContainer = Color(0xFFECE3FF), onPrimaryContainer = Color(0xFF2A174A),
        secondary = Color(0xFF685783), onSecondary = Color.White,
        secondaryContainer = Color(0xFFECE4F7), onSecondaryContainer = Color(0xFF251A35),
        tertiary = Color(0xFF397B68), onTertiary = Color.White,
        background = CanvasLight, onBackground = Color(0xFF211B29),
        surface = Color(0xFFFFFBFF), onSurface = Color(0xFF211B29),
        surfaceVariant = Color(0xFFEFE9F5), onSurfaceVariant = Color(0xFF62596D),
        outline = Color(0xFF81768C), outlineVariant = Color(0xFFD9D0E2)
    )
    MaterialTheme(colorScheme = scheme) {
      CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(message) {
            message?.let { snackbar.showSnackbar(it, duration = SnackbarDuration.Short); message = null }
        }
        LaunchedEffect(step) {
            if (step == Step.ANALYZING) { delay(900); step = Step.READY }
            if (step == Step.GENERATING) {
                progress.snapTo(0f)
                progress.animateTo(1f, animationSpec = tween(1950, easing = LinearEasing))
                step = Step.DONE
                generated = true
            }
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
                containerColor = MaterialTheme.colorScheme.background,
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
                                if (account?.avatarUri?.isNotBlank() == true && account?.avatarIsVideo == false) {
                                    AndroidView(factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setImageURI(Uri.parse(account!!.avatarUri)) } },
                                        update = { view -> account?.avatarUri?.let { view.setImageURI(Uri.parse(it)) } },
                                        modifier = Modifier.size(34.dp).clip(CircleShape))
                                } else Icon(if (account?.avatarIsVideo == true) Icons.Rounded.Videocam else Icons.Rounded.AccountCircle,
                                    contentDescription = "Abrir perfil")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        Tab.entries.forEach { destination ->
                            val icon = when (destination) {
                                Tab.HOME -> Icons.Rounded.Home
                                Tab.CREATE -> Icons.Rounded.Add
                                Tab.PROJECTS -> Icons.Rounded.Folder
                                Tab.SETTINGS -> Icons.Rounded.Settings
                                Tab.PROFILE -> Icons.Rounded.Person
                            }
                            NavigationBarItem(tab == destination, { tab = destination }, icon = { Icon(icon, destination.title) }, label = { Text(destination.title) })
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
                        Tab.HOME -> HomeScreen(posts, sortTop, { sortTop = it }, { details = it }, { message = it }, { tab = Tab.CREATE })
                        Tab.CREATE -> CreateScreen(step, progress.value, { step = Step.ANALYZING }, { step = Step.GENERATING }, { step = Step.EMPTY; generated = false }, { step = Step.ERROR }, { message = it })
                        Tab.PROJECTS -> ProjectsScreen(posts, generated, { details = it }, { tab = Tab.HOME }, { message = it })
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
                        PostDetails(post) { details = null }
                    }
                }
            }
        }
      }
    }
}

