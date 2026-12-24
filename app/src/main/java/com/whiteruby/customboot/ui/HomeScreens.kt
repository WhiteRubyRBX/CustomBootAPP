package com.whiteruby.customboot

import com.whiteruby.customboot.model.ExamplePost
import com.whiteruby.customboot.ui.theme.LocalReduceMotion

import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.snapshots.SnapshotStateList
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun HomeScreen(
    posts: SnapshotStateList<ExamplePost>,
    sortTop: Boolean,
    onSort: (Boolean) -> Unit,
    onDetails: (ExamplePost) -> Unit,
    toast: (String) -> Unit,
    playback: VideoPlaybackRegistry,
    active: Boolean
) {
    val sorted = if (sortTop) posts.sortedWith(compareByDescending<ExamplePost> { it.vote }.thenBy { it.order })
        else posts.sortedBy { it.order }
    val context = LocalContext.current
    LaunchedEffect(posts, context) {
        posts.forEach { post ->
            if (post.mediaInfo == null) {
                val info = try {
                    withContext(Dispatchers.IO) {
                        MediaAnalyzer.analyze(context,
                            Uri.parse("android.resource://${context.packageName}/${post.videoRes}"))
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                post.mediaInfo = info
                post.mediaInfoError = info == null
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize().rubberBandOverscroll(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SingleChoiceSegmentedButtonRow(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                SegmentedButton(selected = !sortTop, onClick = { onSort(false) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2), label = { Text("Recentes") })
                SegmentedButton(selected = sortTop, onClick = { onSort(true) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2), label = { Text("Mais votadas") })
            }
        }
        items(sorted, key = { it.id }) { PostCard(it, onDetails, toast, playback, active) }
    }
}

@Composable
private fun MediaInfoSkeleton() {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "media-info-shimmer")
    val animatedShimmer by transition.animateFloat(
        initialValue = -180f,
        targetValue = 420f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "media-info-shimmer-offset"
    )
    val shimmer = if (reduceMotion) 0f else animatedShimmer
    val base = MaterialTheme.colorScheme.surfaceVariant
    Box(
        Modifier.fillMaxWidth(0.72f)
            .height(9.dp)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        base,
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                        base
                    ),
                    start = Offset(shimmer, 0f),
                    end = Offset(shimmer + 130f, 0f)
                )
            )
    )
}

@Composable
internal fun PostCard(
    post: ExamplePost,
    details: (ExamplePost) -> Unit,
    toast: (String) -> Unit,
    playback: VideoPlaybackRegistry,
    active: Boolean
 ) {
    val reduceMotion = LocalReduceMotion.current
    val likeScale = animateFloatAsState(
        targetValue = if (post.vote == 1) 1.18f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.48f, stiffness = 520f),
        label = "post-like-scale"
    )
    val dislikeScale = animateFloatAsState(
        targetValue = if (post.vote == -1) 1.18f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.48f, stiffness = 520f),
        label = "post-dislike-scale"
    )
    val saveScale = animateFloatAsState(
        targetValue = if (post.saved) 1.14f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.42f, stiffness = 480f),
        label = "post-save-scale"
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
        Text(post.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
            fontWeight = FontWeight.SemiBold)
        post.mediaInfo?.let { info ->
            Text("%.1f s, %.0f FPS, %d × %d".format(
                info.durationMs / 1000.0, info.sourceFps, info.width, info.height
            ), color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall)
        } ?: if (post.mediaInfoError) {
            Text("Não foi possível analisar os metadados", color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall)
        } else MediaInfoSkeleton()
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(312.dp).clip(RoundedCornerShape(16.dp))
            .background(Color.Black), contentAlignment = Alignment.Center) {
            Box(Modifier.width(112.dp).height(224.dp).clip(RoundedCornerShape(17.dp))
                .background(Color.Black)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(17.dp))
                .padding(5.dp).clip(RoundedCornerShape(13.dp))) {
                VideoPreview(post, playback, Modifier.fillMaxSize().clickable { details(post) }, active)
                Box(Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(7.dp)
                    .clip(CircleShape).background(Color(0xFF292020)))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { post.vote = if (post.vote == 1) 0 else 1 }) {
                        Icon(Icons.Rounded.ThumbUp, "Gostei",
                            modifier = Modifier.graphicsLayer { scaleX = likeScale.value; scaleY = likeScale.value },
                            tint = if (post.vote == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(post.vote.toString(), fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = { post.vote = if (post.vote == -1) 0 else -1 }) {
                        Icon(Icons.Rounded.ThumbDown, "Não gostei",
                            modifier = Modifier.graphicsLayer { scaleX = dislikeScale.value; scaleY = dislikeScale.value },
                            tint = if (post.vote == -1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { details(post) }) {
                Icon(Icons.Rounded.Info, null); Spacer(Modifier.width(4.dp)); Text("Detalhes")
            }
            TextButton(onClick = {
                post.saved = !post.saved
                toast(if (post.saved) "Salvo em Projetos" else "Removido de Projetos")
            }) {
                Icon(if (post.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (post.saved) "Remover dos projetos" else "Salvar nos projetos",
                    modifier = Modifier.graphicsLayer { scaleX = saveScale.value; scaleY = saveScale.value })
                Spacer(Modifier.width(4.dp)); Text(if (post.saved) "Salvo" else "Salvar")
            }
        }
    }
}

@Composable
internal fun VideoPreview(
    post: ExamplePost,
    playback: VideoPlaybackRegistry,
    modifier: Modifier = Modifier,
    active: Boolean = true
) {
    val rootView = LocalView.current.rootView
    var isVisible by remember(post.id) { mutableStateOf(false) }
    val visibilityModifier = modifier.onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow()
        val viewportWidth = rootView.width.toFloat()
        val viewportHeight = rootView.height.toFloat()
        val visibleWidth = (minOf(bounds.right, viewportWidth) - maxOf(bounds.left, 0f)).coerceAtLeast(0f)
        val visibleHeight = (minOf(bounds.bottom, viewportHeight) - maxOf(bounds.top, 0f)).coerceAtLeast(0f)
        val nextVisible = viewportWidth > 0f && viewportHeight > 0f &&
            bounds.width > 0f && bounds.height > 0f && visibleWidth > 0f && visibleHeight > 0f
        // Playback only needs a visible/not-visible decision. Avoid writing a new
        // floating-point state on every scroll pixel and triggering recomposition.
        if (isVisible != nextVisible) isVisible = nextVisible
    }
    LaunchedEffect(post.id, isVisible, active, playback) {
        playback.setVisible(post.id, if (active && isVisible) 1f else 0f)
    }
    DisposableEffect(post.id, playback) {
        onDispose { playback.setVisible(post.id, 0f) }
    }
    val player = playback.player(post.id)
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                this.player = player
            }
        },
        modifier = visibilityModifier.clip(RoundedCornerShape(16.dp)).background(Color.Black),
        update = { view ->
            if (view.player !== player) view.player = player
        }
    )
}


@Composable
internal fun PostDetails(post: ExamplePost, playback: VideoPlaybackRegistry, close: () -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        val previewHeight = (maxHeight * 0.48f).coerceIn(220.dp, 440.dp)
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .rubberBandOverscroll().verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(onClick = close, shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.surfaceVariant) {
                Text("Voltar", Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Box(
                Modifier.fillMaxWidth().height(previewHeight)
                    .clip(RoundedCornerShape(16.dp)).background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                val phoneHeight = minOf(previewHeight * 0.78f, 340.dp)
                val phoneWidth = phoneHeight * (160f / 340f)
                Box(Modifier.width(phoneWidth).height(phoneHeight).clip(RoundedCornerShape(22.dp))
                    .background(Color.Black).border(3.dp, Color(0xFF4A5061), RoundedCornerShape(22.dp))
                    .padding(6.dp).clip(RoundedCornerShape(16.dp))) {
                    VideoPreview(post, playback, Modifier.fillMaxSize(), active = true)
                    Box(Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(8.dp)
                        .clip(RoundedCornerShape(99.dp)).background(Color(0xFF20232C)))
                }
            }
            Text(post.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Column(Modifier.fillMaxWidth()) {
                DetailLine("Resolução", post.mediaInfo?.let { "${it.width} × ${it.height}" } ?: "Indisponível")
                DetailLine("Quadros", post.mediaInfo?.frameCount?.toString() ?: "Indisponível")
                DetailLine("Pastas partN", post.mediaInfo?.folderCount?.toString() ?: "Indisponível")
            }
        }
    }
}
