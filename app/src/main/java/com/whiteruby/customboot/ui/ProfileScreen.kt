package com.whiteruby.customboot

import android.net.Uri
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Seu perfil", style = MaterialTheme.typography.headlineMedium)
        Box(Modifier.size(132.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            if (account.avatarUri.isNotBlank() && !account.avatarIsVideo) {
                AndroidView(factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setImageURI(Uri.parse(account.avatarUri)) } },
                    update = { it.setImageURI(Uri.parse(account.avatarUri)) }, modifier = Modifier.fillMaxSize().clip(CircleShape))
            } else Icon(if (account.avatarIsVideo) Icons.Rounded.Videocam else Icons.Rounded.Person, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(account.displayName, style = MaterialTheme.typography.titleLarge)
        Text("@${account.username}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(account.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = { picker.launch(arrayOf("image/*", "video/*")) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text("Escolher foto ou vídeo")
        }
        Text("A mídia permanece no dispositivo. Vídeos são reconhecidos como avatar, mas a prévia animada e o recorte ainda precisam ser implementados.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Sair da conta") }
    }
}
