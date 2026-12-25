package com.whiteruby.customboot

import com.whiteruby.customboot.ui.theme.LocalReduceMotion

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
    val titles = listOf(
        "Sua inicialização, do seu jeito",
        "Escolha o vídeo. O app cuida do resto.",
        "Pronto para usar no celular"
    )
    val descriptions = listOf(
        "Crie uma animação de inicialização com a sua cara para MIUI e HyperOS.",
        "Selecione um vídeo ou GIF e transforme em um arquivo .mrc. O limite padrão é 15 segundos; mídias mais longas podem exigir ajustes no Modo desenvolvedor.",
        "Para aplicar a animação, use o Shizuku e tenha um tema com boot animation instalado. Você também pode salvar o .mrc para usar depois."
    )
    val pager = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val page = pager.currentPage

    Column(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onFinish) { Text("Pular") }
        }
        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { current ->
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    when (current) {
                        0 -> MascotImage(
                            R.drawable.mascote_sem_fundo,
                            "Mascote do CustomBoot",
                            Modifier.size(width = 230.dp, height = 230.dp)
                        )
                        1 -> Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Icon(
                                        Icons.Rounded.VideoFile, null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.Rounded.GifBox, null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ArrowDownward, null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.FolderZip, null)
                                        Spacer(Modifier.width(9.dp))
                                        Text(".mrc", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        else -> Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PhonelinkSetup, null,
                                    modifier = Modifier.size(66.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text("Shizuku", fontWeight = FontWeight.Bold)
                                Text(
                                    "MIUI  •  HyperOS",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        titles[current],
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 32.sp,
                            lineHeight = 37.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        descriptions[current],
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(3) { index ->
                Box(
                    Modifier.weight(1f).height(3.dp).clip(CircleShape)
                        .background(
                            if (page == index) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                if (page == 2) onFinish()
                else scope.launch {
                    if (reduceMotion) pager.scrollToPage(page + 1)
                    else pager.animateScrollToPage(
                        page + 1,
                        animationSpec = tween(
                            420,
                            easing = CubicBezierEasing(.22f, 1f, .36f, 1f)
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(99.dp)
        ) {
            Text(
                if (page == 2) "Começar" else "Continuar",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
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
    when (page) {
        0 -> Surface(
            Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Storefront, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Loja de Temas Xiaomi", fontWeight = FontWeight.Bold)
                }
                Text("1. Abra o app Temas oficial da Xiaomi.")
                Text("2. Procure um tema com boot animation, baixe e aplique.")
                Text("3. Volte ao CustomBoot e abra a aba Criar para localizar o arquivo .mrc.")
                HorizontalDivider()
                Text("Exemplos conhecidos", fontWeight = FontWeight.SemiBold)
                Text("Saturn · Cyberpunk 2077 · Decent Blue · Azyteck - LineUi · Orreng",
                    color = MaterialTheme.colorScheme.primary)
                Text("Os nomes são referências, não garantia de disponibilidade. O catálogo pode variar por região, versão do sistema e atualizações da loja.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        1 -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            MascotImage(R.drawable.mascote_sem_fundo, "Mascote do CustomBoot",
                Modifier.size(width = 210.dp, height = 200.dp))
            HorizontalDivider(Modifier.width(220.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        2 -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(10) {
                    Box(Modifier.weight(1f).height(112.dp).clip(RoundedCornerShape(5.dp))
                        .background(Color.Black)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0 s", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                Text("15 s", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
        3 -> Surface(
            Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("boot.mrc", "  desc.txt", "  part0/   52 imagens",
                    "  part1/   52 imagens", "  part2/   até 52").forEach { line ->
                    Text(line, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = if (line.startsWith("boot")) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        else -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            listOf(false, true).forEach { isNew ->
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(112.dp).height(224.dp).clip(RoundedCornerShape(22.dp))
                        .background(Color.Black)
                        .border(if (isNew) 2.dp else 1.dp,
                            if (isNew) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center) {
                        if (isNew) Box(Modifier.size(30.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary))
                        else Text("—", color = Color.White.copy(alpha = .6f))
                    }
                    Text(if (isNew) "A sua animação" else "Original guardada",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!isNew) Spacer(Modifier.width(18.dp))
            }
        }
    }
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
    val normalAlpha by animateFloatAsState(if (wow) 0f else 1f,
        animationSpec = if (reduced) snap() else tween(160), label = "mascot-normal-alpha")
    val surprisedAlpha by animateFloatAsState(if (wow) 1f else 0f,
        animationSpec = if (reduced) snap() else tween(160), label = "mascot-surprised-alpha")
    val normalScale by animateFloatAsState(if (wow) .8f else 1f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = .68f, stiffness = 500f), label = "mascot-normal-scale")
    val surprisedScale by animateFloatAsState(if (wow) 1f else .8f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = .68f, stiffness = 500f), label = "mascot-surprised-scale")
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.size(width = 176.dp, height = 164.dp).graphicsLayer {
        translationY = if (reduced) 0f else with(density) { floatY.dp.toPx() }
    }, contentAlignment = Alignment.BottomCenter) {
        
        MascotImage(R.drawable.mascote_sem_fundo, "Mascote do CustomBoot",
            Modifier.fillMaxSize().graphicsLayer {
                alpha = normalAlpha; scaleX = normalScale; scaleY = normalScale
                transformOrigin = TransformOrigin(.5f, 1f)
            })
        MascotImage(R.drawable.mascote_olhao, if (wow) "Mascote com os olhos arregalados" else null,
            Modifier.fillMaxSize().graphicsLayer {
                alpha = surprisedAlpha; scaleX = surprisedScale; scaleY = surprisedScale
                transformOrigin = TransformOrigin(.5f, 1f)
            })
    }
}
