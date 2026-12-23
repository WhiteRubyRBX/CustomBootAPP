package com.whiteruby.customboot

import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.snapshots.SnapshotStateList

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

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Hero(onCreate) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!sortTop, { onSort(false) }, label = { Text("Recentes") })
                FilterChip(sortTop, { onSort(true) }, label = { Text("Mais votadas") })
            }
        }
        items(sorted, key = { it.id }) { PostCard(it, onDetails, toast, playback, active) }
        item {
            Text(
                "Os nove vídeos desta lista estão incluídos no aplicativo. As prévias reproduzem os arquivos locais.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
internal fun Hero(onCreate: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().shadow(12.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF5865F2), Color(0xFF343CA8))))) {
        Box(Modifier.matchParentSize().background(Brush.radialGradient(
            colors = listOf(Color(0xFFBFC5FF).copy(alpha = .42f), Color.Transparent),
            center = androidx.compose.ui.geometry.Offset(0f, 0f),
            radius = 620f
        )))
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "CUSTOMBOOT  /  STUDIO",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                color = Color.White.copy(alpha = .72f)
            )
            Text(
                "Sua inicialização, do seu jeito.",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                lineHeight = 30.sp
            )
            Text(
                "Confira os vídeos de exemplo incluídos no CustomBoot ou escolha sua própria mídia.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .88f)
            )
            FilledTonalButton(
                onClick = onCreate,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF2F3AB2)
                )
            ) {
                Text("Criar animação", fontWeight = FontWeight.SemiBold)
            }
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
        shape = RoundedCornerShape(22.dp),
        contentPadding = 12.dp
    ) {
            Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            VideoPreview(post, playback, Modifier.fillMaxWidth().height(190.dp).clickable { details(post) }, active)
            Text(
                post.fileName,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = { post.vote = if (post.vote == 1) 0 else 1 }) {
                    Icon(Icons.Rounded.ThumbUp, null, tint = if (post.vote == 1) Brand else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(post.vote.toString(), fontWeight = FontWeight.Medium)
                IconButton(onClick = { post.vote = if (post.vote == -1) 0 else -1 }) {
                    Icon(Icons.Rounded.ThumbDown, null, tint = if (post.vote == -1) Brand else MaterialTheme.colorScheme.onSurfaceVariant)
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
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInWindow()
                    val viewportHeight = rootView.height.toFloat()
                    val visibleHeight = (minOf(bounds.bottom, viewportHeight) - maxOf(bounds.top, 0f)).coerceAtLeast(0f)
                    visibleFraction = if (viewportHeight > 0f && bounds.height > 0f) {
                        (visibleHeight / bounds.height).coerceIn(0f, 1f)
                    } else 0f
                },
            update = { view ->
                if (view.player !== player) view.player = player
            }
        )
    } else {
        Box(
            modifier.clip(RoundedCornerShape(16.dp)).background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text("Prévia", color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall)
        }
    }
}


@Composable
internal fun PostDetails(post: ExamplePost, playback: VideoPlaybackRegistry, close: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Detalhes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            TextButton(onClick = close) { Text("Voltar") }
        }
        VideoPreview(post, playback, Modifier.fillMaxWidth().height(280.dp))
        Text(post.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        DetailLine("Arquivo", post.fileName)
        DetailLine("Origem", "Incluído localmente no aplicativo")
        Text(
            "Esta prévia reproduz o MP4 original. Duração, resolução e FPS serão exibidos quando forem extraídos do arquivo, sem valores fictícios.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
