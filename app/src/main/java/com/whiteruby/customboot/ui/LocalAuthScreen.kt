package com.whiteruby.customboot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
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

    Box(Modifier.fillMaxSize().background(Brush.radialGradient(
        colors = listOf(Color(0xFF2B3060).copy(alpha = .48f), Color(0xFF0E0F13)),
        center = androidx.compose.ui.geometry.Offset(500f, 0f),
        radius = 1100f
    ))) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Mascot(wow = passwordFocused || googleDialog)
            Text(
                if (signup) "Criar conta" else "Que bom te ver!",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, color = Color(0xFFECEEF2)
            )
            Text(
                if (signup) "Leva menos de um minuto." else "Entre para salvar as suas animações.",
                color = Color(0xFFA9AFBC), style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            if (signup) {
                AuthFieldLabel("Nome ou apelido")
                OutlinedTextField(name, { name = it; error = "" }, Modifier.fillMaxWidth().height(56.dp),
                    singleLine = true, shape = RoundedCornerShape(16.dp))
                AuthFieldLabel("Username")
                OutlinedTextField(username, { username = it; error = "" }, Modifier.fillMaxWidth().height(56.dp),
                    singleLine = true, shape = RoundedCornerShape(16.dp))
            }
            AuthFieldLabel(if (signup) "E-mail" else "E-mail ou username")
            OutlinedTextField(identifier, { identifier = it; error = "" },
                Modifier.fillMaxWidth().height(56.dp), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(16.dp))
            if (!signup) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AuthFieldLabel("Senha", Modifier.weight(1f))
                    TextButton(onClick = { showPassword = !showPassword }, contentPadding = PaddingValues(0.dp)) {
                        Text(if (showPassword) "Ocultar" else "Mostrar", color = Color(0xFF9AA2FF))
                    }
                }
            } else AuthFieldLabel("Senha (mínimo 8 caracteres)")
            OutlinedTextField(password, { password = it; error = "" },
                Modifier.fillMaxWidth().height(56.dp).onFocusChanged { passwordFocused = it.isFocused },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(16.dp))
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
                Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)
            ) {
                Text(if (signup) "Criar conta" else "Entrar", fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = Color(0xFF2C303B))
                Text("  ou  ", color = Color(0xFFA9AFBC), style = MaterialTheme.typography.labelMedium)
                HorizontalDivider(Modifier.weight(1f), color = Color(0xFF2C303B))
            }
            OutlinedButton(onClick = { googleDialog = true },
                Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFECEEF2))) {
                Text("G", color = Color(0xFF4285F4), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(9.dp))
                Text("Continuar com Google", fontWeight = FontWeight.SemiBold)
            }
            Text("A integração Google ainda é local e demonstrativa.",
                style = MaterialTheme.typography.labelSmall, color = Color(0xFFA9AFBC),
                textAlign = TextAlign.Center)
            TextButton(onClick = { onAuthenticated(LocalAccount("visitante", "Visitante", "")) }) {
                Text("Continuar sem conta", color = Color(0xFF9AA2FF))
            }
            TextButton(onClick = { signup = !signup; error = ""; showPassword = false }) {
                Text(if (signup) "Já tenho conta" else "Criar uma conta", color = Color(0xFF9AA2FF))
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (googleDialog) AlertDialog(
        onDismissRequest = { googleDialog = false },
        title = { Text("Criar perfil demonstrativo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Este fluxo é local e não solicita acesso à sua conta Google.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    Text(text, modifier = modifier.fillMaxWidth(), color = Color(0xFFA9AFBC),
        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
}
