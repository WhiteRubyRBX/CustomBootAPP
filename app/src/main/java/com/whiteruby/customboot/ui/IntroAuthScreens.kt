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
internal fun IntroScreen(reduceMotion: Boolean, onFinish: () -> Unit) {
    val titles = listOf("Sua inicialização. Sua identidade.", "Escolha sua mídia", "Cada quadro no seu lugar", "Exporte com controle")
    val descriptions = listOf(
        "Dê uma nova personalidade à inicialização do seu Xiaomi com suas próprias animações.",
        "Use um vídeo ou GIF curto. Confira duração, resolução e taxa de quadros antes de continuar.",
        "O CustomBoot organiza os quadros em uma estrutura .mrc, respeitando os limites do formato.",
        "Revise o arquivo antes de usar. A instalação direta depende da compatibilidade e das permissões do aparelho."
    )
    val pager = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    var direction by remember { mutableIntStateOf(1) }
    val page = pager.currentPage
    LaunchedEffect(pager) {
        var previous = pager.currentPage
        snapshotFlow { pager.currentPage }.collect { current ->
            direction = if (current >= previous) 1 else -1
            previous = current
        }
    }
    Box(Modifier.fillMaxSize().background(
        Brush.radialGradient(
            colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = .18f), MaterialTheme.colorScheme.background),
            radius = 1050f
        )
    )) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .82f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .7f))
                ) {
                    Row(Modifier.padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("CUSTOMBOOT", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onFinish) { Text("Pular") }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), userScrollEnabled = true) { current ->
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    IntroReveal(visible = current == page, index = 0, direction = direction, reduceMotion = reduceMotion) {
                        Surface(
                            modifier = Modifier.size(width = 304.dp, height = 270.dp),
                            shape = RoundedCornerShape(34.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = .76f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .65f)),
                            tonalElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(Modifier.size(218.dp).background(
                                    Brush.radialGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .30f), Color.Transparent)),
                                    CircleShape
                                ))
                                IntroArt(current)
                            }
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    IntroReveal(visible = current == page, index = 1, direction = direction, reduceMotion = reduceMotion) {
                        Text(titles[current], fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.widthIn(max = 330.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    IntroReveal(visible = current == page, index = 2, direction = direction, reduceMotion = reduceMotion) {
                        Text(descriptions[current], color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 15.sp, lineHeight = 23.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 320.dp))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(4) { index ->
                    val width by animateDpAsState(if (page == index) 26.dp else 7.dp,
                        animationSpec = if (reduceMotion) snap() else spring(), label = "intro-indicator")
                    Box(Modifier.width(width).height(7.dp).clip(CircleShape)
                        .background(if (page == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (page == 3) onFinish()
                    else {
                        direction = 1
                        scope.launch {
                            if (reduceMotion) pager.scrollToPage(page + 1)
                            else pager.animateScrollToPage(page + 1, animationSpec = tween(520, easing = CubicBezierEasing(.22f, 1f, .36f, 1f)))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(if (page == 3) "Começar a explorar" else "Continuar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun IntroReveal(
    visible: Boolean,
    index: Int,
    direction: Int,
    reduceMotion: Boolean,
    content: @Composable () -> Unit
) {
    val alpha = remember { Animatable(0f) }
    val offsetX = remember { Animatable(48f) }
    val scale = remember { Animatable(.96f) }
    LaunchedEffect(visible, direction, reduceMotion) {
        if (!visible) {
            alpha.snapTo(0f)
            offsetX.snapTo(48f * direction)
            scale.snapTo(.96f)
        } else if (reduceMotion) {
            alpha.snapTo(1f)
            offsetX.snapTo(0f)
            scale.snapTo(1f)
        } else {
            alpha.snapTo(0f)
            offsetX.snapTo(48f * direction)
            scale.snapTo(.96f)
            delay(index * 70L)
            coroutineScope {
                launch { alpha.animateTo(1f, tween(520, easing = CubicBezierEasing(.22f, 1f, .36f, 1f))) }
                launch { offsetX.animateTo(0f, tween(520, easing = CubicBezierEasing(.22f, 1f, .36f, 1f))) }
                launch { scale.animateTo(1f, tween(520, easing = CubicBezierEasing(.22f, 1f, .36f, 1f))) }
            }
        }
    }
    Box(Modifier.graphicsLayer {
        this.alpha = alpha.value
        translationX = offsetX.value
        scaleX = scale.value
        scaleY = scale.value
    }) { content() }
}
@Composable
internal fun IntroArt(page: Int) {
    if (page == 0) {
        Image(painterResource(R.drawable.mascote_normal), "Mascote do CustomBoot", Modifier.size(width = 190.dp, height = 180.dp))
        return
    }
    Box(Modifier.size(width = 280.dp, height = 230.dp), contentAlignment = Alignment.Center) {
        when (page) {
            1 -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("MP4", "GIF").forEachIndexed { index, label ->
                    Column(
                        Modifier.size(width = 88.dp, height = 112.dp).shadow(12.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Movie, null, tint = Brand, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(label, fontWeight = FontWeight.Bold)
                    }
                }
            }
            2 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(4) { col -> Box(Modifier.size(44.dp, 66.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = if ((row + col) % 3 == 0) .95f else .28f))) }
                } }
            }
            else -> Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(128.dp))
        }
    }
}

@Composable
internal fun AuthScreen(page: AuthPage, changePage: (AuthPage) -> Unit, onEnter: (Boolean) -> Unit) {
    val reduced = LocalReduceMotion.current
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var passwordFocused by remember { mutableStateOf(false) }
    LaunchedEffect(busy) { if (busy) { delay(850); busy = false; onEnter(false) } }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .68f),
        MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background
    )))) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuthReveal(page, 0, reduced) {
                Surface(shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = .78f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))) {
                    Row(Modifier.padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {

                        Text("CUSTOMBOOT", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
                    }
                }
            }
            AuthReveal(page, 1, reduced) { Mascot(wow = passwordFocused || busy) }
            Spacer(Modifier.height(8.dp))
            AuthReveal(page, 2, reduced) {
                AnimatedContent(targetState = page, transitionSpec = {
                    if (reduced) EnterTransition.None togetherWith ExitTransition.None
                    else (fadeIn(tween(180)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 7 }) togetherWith
                        (fadeOut(tween(120)) + slideOutVertically(tween(180)) { -it / 9 })
                }, label = "auth-heading") { target ->
                    Text(when (target) {
                        AuthPage.LOGIN -> "Que bom te ver!"
                        AuthPage.SIGNUP -> "Sua próxima criação começa aqui."
                        AuthPage.FORGOT -> "Vamos recuperar o acesso."
                        AuthPage.SENT -> "Confira o seu e-mail"
                    }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, lineHeight = 31.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            AuthReveal(page, 3, reduced) {
                Text(when (page) {
                    AuthPage.LOGIN -> "Entre para guardar seus projetos e continuar de onde parou."
                    AuthPage.SIGNUP -> "Crie sua conta para manter suas animações organizadas."
                    AuthPage.FORGOT -> "Informe o endereço associado à sua conta."
                    AuthPage.SENT -> "Se houver uma conta com esse endereço, as instruções aparecerão em instantes. (Demonstração: nada foi enviado.)"
                }, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.widthIn(max = 330.dp))
            }
            Spacer(Modifier.height(22.dp))
            AuthReveal(page, 4, reduced) {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = .96f), tonalElevation = 3.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .58f))) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (page == AuthPage.SIGNUP) OutlinedTextField(name, { name = it; error = "" },
                            Modifier.fillMaxWidth(), label = { Text("Nome ou apelido") }, singleLine = true,
                            shape = RoundedCornerShape(16.dp))
                        if (page != AuthPage.SENT) OutlinedTextField(email, { email = it; error = "" },
                            Modifier.fillMaxWidth(), label = { Text("E-mail") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(16.dp), leadingIcon = { Icon(Icons.Rounded.MailOutline, null) })
                        if (page == AuthPage.LOGIN || page == AuthPage.SIGNUP) OutlinedTextField(
                            password, { password = it; error = "" },
                            Modifier.fillMaxWidth().onFocusChanged { passwordFocused = it.isFocused },
                            label = { Text(if (page == AuthPage.SIGNUP) "Senha (mínimo 8 caracteres)" else "Senha") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                            trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) {
                                Text(if (showPassword) "Ocultar" else "Mostrar")
                            } }, shape = RoundedCornerShape(16.dp))
                        if (page == AuthPage.LOGIN) TextButton(onClick = { changePage(AuthPage.FORGOT) },
                            Modifier.align(Alignment.End)) { Text("Esqueci a senha") }
                        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall)
                        Button(onClick = {
                            error = when {
                                page == AuthPage.SENT -> ""
                                page == AuthPage.SIGNUP && name.isBlank() -> "Informe um nome ou apelido."
                                page != AuthPage.SENT && !email.matches(Regex("^\\S+@\\S+\\.\\S+$")) -> "Digite um e-mail válido."
                                page == AuthPage.LOGIN && password.isBlank() -> "Digite a senha."
                                page == AuthPage.SIGNUP && password.length < 8 -> "A senha precisa de pelo menos 8 caracteres."
                                else -> ""
                            }
                            if (error.isEmpty()) when (page) {
                                AuthPage.FORGOT -> changePage(AuthPage.SENT)
                                AuthPage.SENT -> changePage(AuthPage.LOGIN)
                                else -> busy = true
                            }
                        }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(17.dp)) {
                            if (busy) CircularProgressIndicator(Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            else {
                                Text(when (page) {
                                    AuthPage.LOGIN -> "Entrar"
                                    AuthPage.SIGNUP -> "Criar conta"
                                    AuthPage.FORGOT -> "Enviar instruções"
                                    AuthPage.SENT -> "Voltar ao login"
                                }, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (page == AuthPage.LOGIN || page == AuthPage.SIGNUP) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                HorizontalDivider(Modifier.weight(1f))
                                Text("  ou  ", color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium)
                                HorizontalDivider(Modifier.weight(1f))
                            }
                            OutlinedButton(onClick = { busy = true }, Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(17.dp)) {
                                Text("G", color = Color(0xFF4285F4), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(9.dp))
                                Text("Continuar com Google", fontWeight = FontWeight.SemiBold)
                            }
                            Text("Protótipo: não use uma senha real.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            AuthReveal(page, 5, reduced) {
                if (page == AuthPage.LOGIN) TextButton(onClick = { changePage(AuthPage.SIGNUP) }) {
                    Text("Ainda não tem conta? Criar agora")
                } else if (page == AuthPage.SIGNUP) TextButton(onClick = { changePage(AuthPage.LOGIN) }) {
                    Text("Já tenho conta")
                } else if (page == AuthPage.FORGOT) TextButton(onClick = { changePage(AuthPage.LOGIN) }) {
                    Text("Voltar ao login")
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
internal fun AuthReveal(page: AuthPage, index: Int, reduced: Boolean, content: @Composable () -> Unit) {
    var shown by remember(page) { mutableStateOf(false) }
    LaunchedEffect(page, reduced, index) {
        shown = false
        if (reduced) shown = true else { delay(index * 62L); shown = true }
    }
    val alpha by animateFloatAsState(if (shown || reduced) 1f else 0f,
        animationSpec = if (reduced) snap() else tween(360, easing = LinearOutSlowInEasing),
        label = "auth-reveal-alpha-$index")
    val offset by animateDpAsState(if (shown || reduced) 0.dp else 15.dp,
        animationSpec = if (reduced) snap() else tween(420, easing = FastOutSlowInEasing),
        label = "auth-reveal-offset-$index")
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.graphicsLayer {
        this.alpha = alpha
        translationY = with(density) { offset.toPx() }
    }) { content() }
}

@Composable
internal fun Mascot(wow: Boolean = false) {
    val reduced = LocalReduceMotion.current
    val floatTransition = rememberInfiniteTransition(label = "mascot-float")
    val floatY by floatTransition.animateFloat(
        initialValue = 0f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = CubicBezierEasing(.42f, 0f, .58f, 1f)),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot-float-y"
    )
    val normalAlpha by animateFloatAsState(
        targetValue = if (wow) 0f else 1f,
        animationSpec = if (reduced) snap() else tween(160, easing = LinearOutSlowInEasing),
        label = "mascot-normal-alpha"
    )
    val surprisedAlpha by animateFloatAsState(
        targetValue = if (wow) 1f else 0f,
        animationSpec = if (reduced) snap() else tween(160, easing = LinearOutSlowInEasing),
        label = "mascot-surprised-alpha"
    )
    val normalScale by animateFloatAsState(
        targetValue = if (wow) .8f else 1f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = .68f, stiffness = 500f),
        label = "mascot-normal-scale"
    )
    val surprisedScale by animateFloatAsState(
        targetValue = if (wow) 1f else .8f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = .68f, stiffness = 500f),
        label = "mascot-surprised-scale"
    )
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(
        Modifier.size(width = 176.dp, height = 164.dp)
            .graphicsLayer {
                translationY = if (reduced) 0f else with(density) { floatY.dp.toPx() }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Image(
            painter = painterResource(R.drawable.mascote_normal),
            contentDescription = "Mascote do CustomBoot",
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = normalAlpha
                scaleX = normalScale
                scaleY = normalScale
                transformOrigin = TransformOrigin(.5f, 1f)
            }
        )
        Image(
            painter = painterResource(R.drawable.mascote_olhao),
            contentDescription = if (wow) "Mascote com os olhos arregalados" else null,
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = surprisedAlpha
                scaleX = surprisedScale
                scaleY = surprisedScale
                transformOrigin = TransformOrigin(.5f, 1f)
            }
        )
    }
}

