package com.whiteruby.customboot

import com.whiteruby.customboot.data.LocalAccount
import com.whiteruby.customboot.data.LocalAccountStore

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun LocalAuthScreen(store: LocalAccountStore, onAuthenticated: (LocalAccount) -> Unit) {
    var signup by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var passwordFocused by remember { mutableStateOf(false) }
    var googleDialog by remember { mutableStateOf(false) }
    var googleName by remember { mutableStateOf("") }
    var googleEmail by remember { mutableStateOf("") }
    var googleUsername by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(
            Modifier.fillMaxWidth().fillMaxHeight(.80f).align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {}
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .rubberBandOverscroll().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = CircleShape
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("CUSTOMBOOT STUDIO", style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold, letterSpacing = .8.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Mascot(wow = passwordFocused || googleDialog)
            Text(
                if (signup) "Crie seu espaço criativo" else "Seu estúdio está esperando.",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                if (signup) "Organize suas animações e mantenha seus projetos por perto."
                else "Entre para continuar criando e organizar suas boot animations.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            if (signup) {
                AuthFieldLabel("Nome ou apelido")
                OutlinedTextField(name, { name = it; error = "" }, Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    singleLine = true, shape = RoundedCornerShape(12.dp))
                AuthFieldLabel("Username")
                OutlinedTextField(username, { username = it; error = "" }, Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    singleLine = true, shape = RoundedCornerShape(12.dp))
            }
            AuthFieldLabel(if (signup) "E-mail" else "E-mail ou username")
            OutlinedTextField(identifier, { identifier = it; error = "" },
                Modifier.fillMaxWidth().heightIn(min = 56.dp), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(12.dp))
            if (!signup) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AuthFieldLabel("Senha", Modifier.weight(1f))
                    TextButton(onClick = { showPassword = !showPassword }, contentPadding = PaddingValues(0.dp)) {
                        Text(if (showPassword) "Ocultar" else "Mostrar", color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else AuthFieldLabel("Senha (mínimo 8 caracteres)")
            OutlinedTextField(password, { password = it; error = "" },
                Modifier.fillMaxWidth().height(56.dp).onFocusChanged { passwordFocused = it.isFocused },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(12.dp))
            if (error.isNotBlank()) {
                Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall)
            } else Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val result = if (signup) store.register(name, username, identifier, password)
                        else store.login(identifier, password)
                    if (result.account != null) onAuthenticated(result.account)
                    else error = result.error ?: "Falha na autenticação."
                },
                Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(17.dp)
            ) {
                Text(if (signup) "Criar conta" else "Entrar", fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                Text("  ou  ", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
            }
            OutlinedButton(onClick = { googleDialog = true },
                Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                Text("Criar perfil demonstrativo", fontWeight = FontWeight.SemiBold)
            }
            Text(
                "O login Google ainda não está conectado. Este perfil é apenas local.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )
            TextButton(onClick = { onAuthenticated(LocalAccount("visitante", "Visitante", "")) }) {
                Text("Continuar sem conta", color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = { signup = !signup; error = ""; showPassword = false }) {
                Text(if (signup) "Já tenho conta" else "Criar uma conta", color = Color(0xFF9AA2FF))
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (googleDialog) AlertDialog(
        onDismissRequest = { googleDialog = false },
        title = { Text("Perfil de demonstração") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                
                OutlinedTextField(googleName, { googleName = it }, label = { Text("Nome") }, singleLine = true)
                OutlinedTextField(googleEmail, { googleEmail = it }, label = { Text("E-mail") }, singleLine = true)
                OutlinedTextField(googleUsername, { googleUsername = it }, label = { Text("Username") }, singleLine = true)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val result = store.registerGoogleDemo(googleName, googleEmail, googleUsername)
                if (result.account != null) { googleDialog = false; onAuthenticated(result.account) }
                else error = result.error ?: "Falha ao criar perfil."
            }) { Text("Criar perfil") }
        },
        dismissButton = { TextButton(onClick = { googleDialog = false }) { Text("Cancelar") } }
    )
}

@Composable
private fun AuthFieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
}
