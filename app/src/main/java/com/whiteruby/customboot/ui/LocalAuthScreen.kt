package com.whiteruby.customboot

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
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.65f), MaterialTheme.colorScheme.background)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("CUSTOMBOOT", style=MaterialTheme.typography.labelLarge, fontWeight=FontWeight.ExtraBold, letterSpacing=1.5.sp)
            Mascot(wow=passwordFocused)
            Text(if(signup) "Sua próxima criação começa aqui." else "Que bom te ver!", style=MaterialTheme.typography.headlineSmall, fontWeight=FontWeight.Bold, textAlign=TextAlign.Center)
            Text(if(signup) "Crie sua conta neste dispositivo." else "Entre para acessar seus projetos.", color=MaterialTheme.colorScheme.onSurfaceVariant, textAlign=TextAlign.Center)
            Surface(Modifier.fillMaxWidth(), shape=RoundedCornerShape(26.dp), color=MaterialTheme.colorScheme.surface, tonalElevation=3.dp) {
                Column(Modifier.padding(18.dp), verticalArrangement=Arrangement.spacedBy(11.dp)) {
                    if(signup) {
                        OutlinedTextField(name,{name=it;error=""},Modifier.fillMaxWidth(),label={Text("Nome ou apelido")},singleLine=true)
                        OutlinedTextField(username,{username=it;error=""},Modifier.fillMaxWidth(),label={Text("Username único")},supportingText={Text("3 a 20 caracteres, letras/números/._")},singleLine=true)
                    }
                    OutlinedTextField(identifier,{identifier=it;error=""},Modifier.fillMaxWidth(),label={Text(if(signup) "E-mail" else "E-mail ou username")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email))
                    OutlinedTextField(password,{password=it;error=""},Modifier.fillMaxWidth().onFocusChanged{passwordFocused=it.isFocused},label={Text(if(signup) "Senha (mínimo 8 caracteres)" else "Senha")},singleLine=true,visualTransformation=if(showPassword) VisualTransformation.None else PasswordVisualTransformation(),trailingIcon={TextButton(onClick={showPassword=!showPassword}){Text(if(showPassword)"Ocultar" else "Mostrar")}})
                    if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
                    Button(onClick={
                        val result=if(signup) store.register(name,username,identifier,password) else store.login(identifier,password)
                        if(result.account!=null) onAuthenticated(result.account) else error=result.error ?: "Falha na autenticação."
                    },Modifier.fillMaxWidth().height(52.dp)){Text(if(signup)"Criar conta" else "Entrar")}
                    HorizontalDivider()
                    OutlinedButton(onClick={googleDialog=true},Modifier.fillMaxWidth().height(50.dp)){
                        Text("G",color=Color(0xFF4285F4),fontSize=21.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.width(8.dp));Text("Continuar com Google (simulação)")
                    }
                    Text("Não acessa sua conta Google. Cria apenas um perfil local demonstrativo.",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,textAlign=TextAlign.Center)
                }
            }
            TextButton(onClick={signup=!signup;error=""}){Text(if(signup)"Já tenho uma conta" else "Criar uma conta")}
        }
    }
    if(googleDialog) AlertDialog(onDismissRequest={googleDialog=false},title={Text("Perfil Google demonstrativo")},
        text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(googleName,{googleName=it},label={Text("Nome")},singleLine=true)
            OutlinedTextField(googleEmail,{googleEmail=it},label={Text("E-mail")},singleLine=true)
            OutlinedTextField(googleUsername,{googleUsername=it},label={Text("Username")},singleLine=true)
            if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
        }},
        confirmButton={TextButton(onClick={
            val result=store.registerGoogleDemo(googleName,googleEmail,googleUsername)
            if(result.account!=null){googleDialog=false;onAuthenticated(result.account)}else error=result.error ?: "Falha."
        }){Text("Criar perfil")}},
        dismissButton={TextButton(onClick={googleDialog=false}){Text("Cancelar")}})
}
