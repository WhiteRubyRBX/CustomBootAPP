package com.whiteruby.customboot

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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

    Box(Modifier.fillMaxSize().background(
        Brush.radialGradient(
            colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = .20f), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background),
            radius = 1150f
        )
    )) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .82f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .75f))
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("BOOT ANIMATION STUDIO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text("Custom", fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                Text("Boot", fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            }
            Text("Dê personalidade à inicialização do seu aparelho.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Mascot(wow = passwordFocused || googleDialog)
            Text(if (signup) "Comece sua próxima criação." else "Bom ter você por aqui.",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(if (signup) "Crie um perfil local para organizar seus projetos."
                else "Entre para continuar de onde você parou.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Surface(
                Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp, shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .7f))
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (signup) {
                        OutlinedTextField(name, { name = it; error = "" }, Modifier.fillMaxWidth(),
                            label = { Text("Nome ou apelido") }, singleLine = true, shape = RoundedCornerShape(16.dp))
                        OutlinedTextField(username, { username = it; error = "" }, Modifier.fillMaxWidth(),
                            label = { Text("Username único") },
                            supportingText = { Text("3 a 20 caracteres, letras, números, ponto e underline.") },
                            singleLine = true, shape = RoundedCornerShape(16.dp))
                    }
                    OutlinedTextField(identifier, { identifier = it; error = "" }, Modifier.fillMaxWidth(),
                        label = { Text(if (signup) "E-mail" else "E-mail ou username") },
                        leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), shape = RoundedCornerShape(16.dp))
                    OutlinedTextField(password, { password = it; error = "" },
                        Modifier.fillMaxWidth().onFocusChanged { passwordFocused = it.isFocused },
                        label = { Text(if (signup) "Senha (mínimo 8 caracteres)" else "Senha") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, null) }, singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) "Ocultar" else "Mostrar") } },
                        shape = RoundedCornerShape(16.dp))
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            val result = if (signup) store.register(name, username, identifier, password) else store.login(identifier, password)
                            if (result.account != null) onAuthenticated(result.account) else error = result.error ?: "Falha na autenticação."
                        },
                        Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (signup) "Criar conta" else "Entrar", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                        Text("  ou  ", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    OutlinedButton(onClick = { googleDialog = true }, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                        Text("G", color = Color(0xFF4285F4), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(9.dp))
                        Text("Continuar com Google", fontWeight = FontWeight.SemiBold)
                    }
                    Text("Modo demonstrativo: não conecta ao Google nem envia seus dados. A conta fica salva neste dispositivo.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            TextButton(onClick = { signup = !signup; error = "" }) {
                Text(if (signup) "Já tenho uma conta · Entrar" else "Ainda não tem conta? Criar agora")
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (googleDialog) AlertDialog(
        onDismissRequest = { googleDialog = false },
        title = { Text("Criar perfil demonstrativo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Este fluxo é local e não solicita acesso à sua conta Google.", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
