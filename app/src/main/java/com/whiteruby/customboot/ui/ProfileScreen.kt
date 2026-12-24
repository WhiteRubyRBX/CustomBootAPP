package com.whiteruby.customboot

import android.net.Uri
import android.widget.ImageView
import android.view.TextureView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight

@Composable
internal fun ProfileScreen(account: LocalAccount, store: LocalAccountStore, onAccountChanged: (LocalAccount) -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val video = context.contentResolver.getType(uri)?.startsWith("video/") == true
            store.updateAvatar(account.username, uri.toString(), video)
            onAccountChanged(account.copy(avatarUri = uri.toString(), avatarIsVideo = video))
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                "Seu perfil",
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            Column(
                Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.size(112.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(4.dp).clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (account.avatarUri.isNotBlank()) {
                        AvatarMedia(
                            uri = account.avatarUri,
                            isVideo = account.avatarIsVideo,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(Icons.Rounded.Person, null, modifier = Modifier.size(52.dp),
                            tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Text(account.displayName, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                Text("@${account.username}", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
                if (account.email.isNotBlank()) {
                    Text(account.email, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            HorizontalDivider(
                Modifier.fillMaxWidth().widthIn(max = 560.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
        item {
            Row(
                Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Foto ou vídeo de perfil", fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.PlayCircleOutline, null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("image/*", "video/*")) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).height(52.dp),
                shape = RoundedCornerShape(99.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null)
                Spacer(Modifier.width(8.dp))
                Text("Alterar foto ou vídeo")
            }
        }
        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).height(50.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Rounded.Logout, null)
                Spacer(Modifier.width(8.dp))
                Text("Sair da conta")
            }
        }
    }
}


@Composable
internal fun AvatarMedia(uri: String, isVideo: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    if (!isVideo) {
        AndroidView(
            factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setImageURI(Uri.parse(uri)) } },
            update = { it.setImageURI(Uri.parse(uri)) },
            modifier = modifier
        )
    } else {
        val player = remember(uri) {
            ExoPlayer.Builder(context.applicationContext).build().apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(Uri.parse(uri)))
                prepare()
                playWhenReady = true
            }
        }
        DisposableEffect(player) {
            onDispose { player.release() }
        }
        AndroidView(
            factory = { viewContext ->
                TextureView(viewContext).apply {
                    isOpaque = false
                    player.setVideoTextureView(this)
                }
            },
            modifier = modifier
        )
    }
}
