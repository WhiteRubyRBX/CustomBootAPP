package com.whiteruby.customboot

import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun HomeScreen(
    posts: SnapshotStateList<ExamplePost>,
    sortTop: Boolean,
    onSort: (Boolean) -> Unit,
    onDetails: (ExamplePost) -> Unit,
    toast: (String) -> Unit,
    onCreate: () -> Unit,
    playback: VideoPlaybackRegistry,
    active: Boolean
) {
    val sorted = if (sortTop) posts.sortedWith(compareByDescending<ExamplePost> { it.vote }.thenBy { it.order })
        else posts.sortedBy { it.order }
    val context = LocalContext.current
    LaunchedEffect(posts, context) {
        posts.forEach { post ->
            if (post.mediaInfo == null) {
                val info = runCatching {
                    withContext(Dispatchers.IO) {
                        MediaAnalyzer.analyze(
                            context,
                            Uri.parse("android.resource://${context.packageName}/${post.videoRes}")
                        )
                    }
                }.getOrNull()
                if (info != null) post.mediaInfo = info
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Hero(onCreate) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!sortTop, { onSort(false) }, label = { Text("Recentes") })
                FilterChip(sortTop, { onSort(true) }, label = { Text("Mais votadas") })
            }
        }
        items(sorted, key = { it.id }) { PostCard(it, onDetails, toast, playback, active) }
    }
}

@Composable
internal fun Hero(onCreate: () -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF5865F2), Color(0xFF343CA8))))
            .padding(start = 20.dp, top = 20.dp, end = 14.dp, bottom = 20.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Sua inicialização,\ndo seu jeito", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, lineHeight = 26.sp, color = Color.White)
                Surface(onClick = onCreate, shape = RoundedCornerShape(99.dp),
                    color = Color.White, contentColor = Color(0xFF2F3AB2)) {
                    Text("+ Criar animação", Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                        fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
            }
            Box(Modifier.width(76.dp).height(150.dp).clip(RoundedCornerShape(17.dp))
                .background(Color(0xFF050609))
                .border(2.dp, Color.White.copy(alpha = .33f), RoundedCornerShape(17.dp))
                .padding(7.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF10121A)),
                contentAlignment = Alignment.Center) {
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF8D96FF)))
                Box(Modifier.align(Alignment.TopCenter).padding(top = 3.dp).size(7.dp)
                    .clip(RoundedCornerShape(99.dp)).background(Color(0xFF20232C)))
            }
        }
    }
}

@Composable
internal fun PostCard(
    post: ExamplePost,
    details: (ExamplePost) -> Unit,
    toast: (String) -> Unit,
    playback: VideoPlaybackRegistry,
    active: Boolean
) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = 12.dp
    ) {
            Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Exemplo local", color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall)
            post.mediaInfo?.let { info ->
                Text("%.1f s, %.0f FPS, %d × %d".format(
                    info.durationMs / 1000.0, info.sourceFps, info.width, info.height
                ), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall)
            }
            Box(Modifier.fillMaxWidth().height(232.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.radialGradient(
                    colors = listOf(Color(0xFF1B1E2B), Color(0xFF07080B)),
                    center = androidx.compose.ui.geometry.Offset(0f, 92f), radius = 520f
                )), contentAlignment = Alignment.Center) {
                Box(Modifier.width(104.dp).height(206.dp).clip(RoundedCornerShape(20.dp))
                    .background(Color.Black).border(3.dp, Color(0xFF4A5061), RoundedCornerShape(20.dp))
                    .padding(5.dp).clip(RoundedCornerShape(14.dp))) {
                    VideoPreview(post, playback, Modifier.fillMaxSize().clickable { details(post) }, active)
                    Box(Modifier.align(Alignment.TopCenter).padding(top = 3.dp).size(8.dp)
                        .clip(RoundedCornerShape(99.dp)).background(Color(0xFF20232C)))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(shape = RoundedCornerShape(99.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { post.vote = if (post.vote == 1) 0 else 1 }) {
                            Icon(Icons.Rounded.ThumbUp, null, tint = if (post.vote == 1) Color(0xFF9AA2FF) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(post.vote.toString(), fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface)
                        IconButton(onClick = { post.vote = if (post.vote == -1) 0 else -1 }) {
                            Icon(Icons.Rounded.ThumbDown, null, tint = if (post.vote == -1) Color(0xFF9AA2FF) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { details(post) }) {
                    Icon(Icons.Rounded.Info, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Detalhes")
                }
                TextButton(onClick = {
                    post.saved = !post.saved
                    toast(if (post.saved) "Salvo em Projetos" else "Removido de Projetos")
                }) {
                    Icon(if (post.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (post.saved) "Salvo" else "Salvar")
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
    var visibleFraction by remember(post.id) { mutableFloatStateOf(0f) }
    val activePostId = playback.activePostId
    val visibilityModifier = modifier.onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow()
        val viewportHeight = rootView.height.toFloat()
        val visibleHeight = (minOf(bounds.bottom, viewportHeight) - maxOf(bounds.top, 0f)).coerceAtLeast(0f)
        visibleFraction = if (viewportHeight > 0f && bounds.height > 0f) {
            (visibleHeight / bounds.height).coerceIn(0f, 1f)
        } else 0f
    }
    LaunchedEffect(post.id, visibleFraction, active, playback) {
        playback.setVisible(post.id, if (active) visibleFraction else 0f)
    }
    DisposableEffect(post.id, playback) {
        onDispose { playback.setVisible(post.id, 0f) }
    }
    if (active && activePostId == post.id) {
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
    } else {
        Box(
            visibilityModifier.clip(RoundedCornerShape(16.dp)).background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text("Prévia", color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall)
        }
    }
}


@Composable
internal fun PostDetails(post: ExamplePost, playback: VideoPlaybackRegistry, close: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding().padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(onClick = close, shape = RoundedCornerShape(99.dp),
            color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("Voltar", Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        Box(
            Modifier.fillMaxWidth().weight(1f).heightIn(max = 440.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.radialGradient(
                    colors = listOf(Color(0xFF1B1E2B), Color(0xFF07080B)),
                    center = androidx.compose.ui.geometry.Offset(0f, 180f), radius = 760f
                )),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.width(160.dp).height(340.dp).clip(RoundedCornerShape(22.dp))
                .background(Color.Black).border(3.dp, Color(0xFF4A5061), RoundedCornerShape(22.dp))
                .padding(6.dp).clip(RoundedCornerShape(16.dp))) {
                VideoPreview(post, playback, Modifier.fillMaxSize(), active = true)
                Box(Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(8.dp)
                    .clip(RoundedCornerShape(99.dp)).background(Color(0xFF20232C)))
            }
        }
        Text(post.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        GlassPanel(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), contentPadding = 12.dp) {
            DetailLine("Resolução", post.mediaInfo?.let { "${it.width} × ${it.height}" } ?: "Indisponível")
            DetailLine("Quadros", post.mediaInfo?.frameCount?.toString() ?: "Indisponível")
            DetailLine("Pastas partN", post.mediaInfo?.folderCount?.toString() ?: "Indisponível")
        }
    }
}
