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
internal fun HomeScreen(posts: SnapshotStateList<ExamplePost>, sortTop: Boolean, onSort: (Boolean) -> Unit, onDetails: (ExamplePost) -> Unit, toast: (String) -> Unit, onCreate: () -> Unit) {
    val sorted = if (sortTop) posts.sortedWith(compareByDescending<ExamplePost> { it.vote }.thenBy { it.order }) else posts.sortedBy { it.order }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Hero(onCreate) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!sortTop, { onSort(false) }, label = { Text("Recentes") })
                FilterChip(sortTop, { onSort(true) }, label = { Text("Mais votadas") })
            }
        }
        items(sorted, key = { it.id }) { PostCard(it, onDetails, toast) }
        item { Text("Exemplos locais. Feed, votos e publicações não usam servidor nesta versão.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall) }
    }
}

@Composable
internal fun Hero(onCreate: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF241A35), Color(0xFF574276), Color(0xFF8069A9))))
    ) {
        Box(Modifier.align(Alignment.TopEnd).size(190.dp).offset(x = 48.dp, y = (-58).dp)
            .clip(CircleShape).background(Color.White.copy(alpha = .06f)))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text("BOOT ANIMATION STUDIO", color = Color(0xFFE0D5FA), style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.25.sp)
                Text("Sua inicialização, do seu jeito.", color = Color.White, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
                Text("Transforme sua mídia em uma identidade visual.", color = Color.White.copy(alpha = .78f),
                    style = MaterialTheme.typography.bodySmall, lineHeight = 18.sp)
                Surface(onClick = onCreate, color = Color(0xFFE7DEFF), contentColor = Color(0xFF2C2041), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Criar animação", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            Box(
                Modifier.padding(start = 12.dp, end = 3.dp).width(82.dp).height(144.dp)
                    .graphicsLayer { rotationZ = -8f }.shadow(16.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp)).background(Color(0xFF100C18)),
                contentAlignment = Alignment.Center
            ) {
                Orb(Modifier.size(42.dp))
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 9.dp).width(28.dp).height(3.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = .42f)))
            }
        }
    }
}

@Composable
internal fun PostCard(post: ExamplePost, details: (ExamplePost) -> Unit, toast: (String) -> Unit) {
    Surface(Modifier.fillMaxWidth().shadow(7.dp, RoundedCornerShape(20.dp)), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Exemplo local", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Preview(post.art, Modifier.fillMaxWidth().height(174.dp).clickable { details(post) })
            Text(post.seconds.toString() + " s · " + post.fps + " FPS · " + post.resolution, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { post.vote = if (post.vote == 1) 0 else 1 }) { Icon(Icons.Rounded.ThumbUp, null, tint = if (post.vote == 1) Brand else MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text(post.vote.toString(), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { post.vote = if (post.vote == -1) 0 else -1 }) { Icon(Icons.Rounded.ThumbDown, null, tint = if (post.vote == -1) Brand else MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                FilledTonalButton(onClick = { details(post) }, contentPadding = PaddingValues(horizontal = 10.dp)) { Icon(Icons.Rounded.Info, null, Modifier.size(17.dp)); Spacer(Modifier.width(4.dp)); Text("Detalhes") }
                FilledTonalButton(onClick = { post.saved = !post.saved; toast(if (post.saved) "Salvo em Projetos" else "Removido de Projetos") }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                    Icon(if (post.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, null, Modifier.size(17.dp)); Spacer(Modifier.width(4.dp)); Text(if (post.saved) "Salvo" else "Salvar")
                }
            }
        }
    }
}

@Composable
internal fun Preview(style: Int, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF08090C)), contentAlignment = Alignment.Center) {
        Box(Modifier.width(96.dp).height(156.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF11131A)), contentAlignment = Alignment.Center) {
            when (style) { 0 -> Orb(Modifier.size(46.dp)); 1 -> Waves(); else -> Pulse() }
        }
    }
}

@Composable
internal fun Orb(modifier: Modifier = Modifier) {
    val reduced = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "orb")
    val animatedAngle by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "angle")
    val angle = if (reduced) 270f else animatedAngle
    Canvas(modifier) {
        drawArc(Color(0xFF382B4D), 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx()))
        drawArc(Lavender, angle, 86f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
internal fun Waves() {
    val reduced = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "waves")
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(7) { index ->
            val scale by transition.animateFloat(.35f, 1f, infiniteRepeatable(tween(700, delayMillis = index * 75), RepeatMode.Reverse), label = "wave-" + index)
            Box(Modifier.width(6.dp).height(48.dp).scale(1f, if (reduced) 1f else scale).clip(CircleShape).background(Mint))
        }
    }
}

@Composable
internal fun Pulse() {
    val reduced = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "pulse")
    val animatedScale by transition.animateFloat(1f, .72f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "pulse-scale")
    val scale = if (reduced) 1f else animatedScale
    Box(Modifier.size(52.dp).scale(scale).clip(RoundedCornerShape(14.dp)).background(Orange))
}

@Composable
internal fun PostDetails(post: ExamplePost, close: () -> Unit) {
    val reduced = LocalReduceMotion.current
    val heroScale = remember(post.id) { Animatable(.82f) }
    LaunchedEffect(post.id, reduced) {
        if (reduced) heroScale.snapTo(1f)
        else heroScale.animateTo(1f, tween(480, easing = CubicBezierEasing(.22f, 1f, .36f, 1f)))
    }
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)) {
        DetailEntrance(0, reduced) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Detalhes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = close) { Text("Voltar") }
            }
        }
        Box(Modifier.fillMaxWidth().height(220.dp).graphicsLayer {
            scaleX = heroScale.value
            scaleY = heroScale.value
            alpha = (.82f + heroScale.value * .18f).coerceIn(0f, 1f)
            transformOrigin = TransformOrigin(.5f, .5f)
        }) { Preview(post.art, Modifier.fillMaxSize()) }
        DetailEntrance(1, reduced) { Text(post.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        DetailEntrance(2, reduced) {
            Text("Exemplo local · " + post.seconds + " s · " + post.fps + " FPS", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DetailEntrance(3, reduced) { DetailLine("Resolução", post.resolution) }
        DetailEntrance(4, reduced) { DetailLine("Quadros", post.frames.toString()) }
        DetailEntrance(5, reduced) { DetailLine("Pastas partN", post.folders.toString()) }
        DetailEntrance(6, reduced) {
            Text("Dados ilustrativos, não extraídos de um arquivo .mrc.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
internal fun DetailEntrance(index: Int, reduced: Boolean, content: @Composable () -> Unit) {
    var shown by remember(index) { mutableStateOf(false) }
    LaunchedEffect(index, reduced) {
        shown = false
        if (reduced) shown = true else { delay(120L + index * 60L); shown = true }
    }
    val alpha by animateFloatAsState(if (shown || reduced) 1f else 0f,
        animationSpec = if (reduced) snap() else tween(360, easing = LinearOutSlowInEasing),
        label = "detail-alpha-$index")
    val offset by animateDpAsState(if (shown || reduced) 0.dp else 20.dp,
        animationSpec = if (reduced) snap() else tween(360, easing = FastOutSlowInEasing),
        label = "detail-offset-$index")
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.graphicsLayer {
        this.alpha = alpha
        translationY = with(density) { offset.toPx() }
    }) { content() }
}

