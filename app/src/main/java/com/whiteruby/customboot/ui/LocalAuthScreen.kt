package com.whiteruby.customboot
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.whiteruby.customboot.data.LocalAccount
import com.whiteruby.customboot.data.LocalAccountStore
import kotlinx.coroutines.launch

@Composable
internal fun LocalAuthScreen(store: LocalAccountStore, onAuthenticated: (LocalAccount) -> Unit) {
    val context = LocalContext.current
    val activityContext = remember(context) { context.findActivityContext() }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()
    var accepted by remember { mutableStateOf(store.hasAcceptedTerms()) }
    var showLegal by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var isRegister by remember { mutableStateOf(false) }
    var identifier by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    fun signInWithGoogle() {
        if (!accepted || loading) return
        loading = true
        error = ""
        scope.launch {
            try {
                val option = GetGoogleIdOption.Builder()
                    .setServerClientId(context.getString(R.string.google_web_client_id))
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val result = credentialManager.getCredential(activityContext, request)
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val google = GoogleIdTokenCredential.createFrom(credential.data)
                    if (google.idToken.isBlank() || google.id.isBlank()) {
                        error = "O Google não retornou uma identidade válida."
                    } else {
                        val account = store.findGoogleAccount(google.id)
                        if (account != null) onAuthenticated(account)
                        else {
                            email = google.id
                            isRegister = true
                            error = "Esse Gmail ainda não está vinculado. Crie uma conta com esse mesmo e-mail para usar o Google como acesso adicional."
                        }
                    }
                } else error = "Credencial Google incompatível. Use usuário/Gmail e senha."
            } catch (e: GetCredentialException) {
                error = if (e is androidx.credentials.exceptions.GetCredentialCancellationException)
                    "Login Google cancelado. Você ainda pode entrar com usuário/Gmail e senha."
                else "Google indisponível no momento. Entre com usuário/Gmail e senha."
            } catch (_: Exception) {
                error = "Google indisponível no momento. Entre com usuário/Gmail e senha."
            } finally { loading = false }
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(Modifier.fillMaxWidth().fillMaxHeight(.82f).align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {}
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Spacer(Modifier.height(8.dp))
            Mascot(wow = loading || isRegister)
            Text(if (isRegister) "Crie sua conta." else "Seu estúdio está esperando.",
                style = MaterialTheme.typography.headlineMedium, fontSize = 27.sp, lineHeight = 34.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground)
            Text(if (isRegister) "Cadastre seus dados para acessar o CustomBoot."
                else "Entre com seu usuário ou Gmail e sua senha.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium)

            if (!accepted) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Termos de uso e privacidade", fontWeight = FontWeight.Bold)
                        Text("O aceite é obrigatório antes de entrar ou criar uma conta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { showLegal = true }, contentPadding = PaddingValues(0.dp)) {
                            Text("Ler termos e política completos")
                        }
                    }
                }
                Button(onClick = { showLegal = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    shape = RoundedCornerShape(17.dp)) { Text("Revisar e aceitar termos") }
            } else if (isRegister) {
                OutlinedTextField(displayName, { displayName = it }, Modifier.fillMaxWidth(),
                    label = { Text("Nome de exibição") }, placeholder = { Text("Seu nome ou apelido") },
                    singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(username, { username = it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' }.take(20) },
                    Modifier.fillMaxWidth(), label = { Text("Nome de usuário") }, prefix = { Text("@") },
                    supportingText = { Text("De 3 a 20 caracteres: letras, números, ponto ou _.") },
                    singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(email, { email = it.trim().take(120) }, Modifier.fillMaxWidth(),
                    label = { Text("Gmail / e-mail") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(),
                    label = { Text("Senha") }, visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = { TextButton(onClick = { passwordVisible = !passwordVisible }) { Text(if (passwordVisible) "Ocultar" else "Mostrar") } },
                    supportingText = { Text("Mínimo de 8 caracteres.") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(confirmPassword, { confirmPassword = it }, Modifier.fillMaxWidth(),
                    label = { Text("Confirmar senha") }, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true, shape = RoundedCornerShape(14.dp))
                Button(onClick = {
                    val result = store.registerAccount(displayName, username, email, password, confirmPassword)
                    if (result.account != null) onAuthenticated(result.account)
                    else error = result.error ?: "Não foi possível criar a conta."
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    enabled = displayName.isNotBlank() && username.length in 3..20 &&
                        email.contains("@") && password.length >= 8 && confirmPassword.isNotEmpty(),
                    shape = RoundedCornerShape(17.dp)) { Text("Criar conta", fontWeight = FontWeight.Bold) }
                TextButton(onClick = { isRegister = false; error = "" }) { Text("Já tenho uma conta · Entrar") }
            } else {
                OutlinedTextField(identifier, { identifier = it }, Modifier.fillMaxWidth(),
                    label = { Text("Usuário ou Gmail") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp))
                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(),
                    label = { Text("Senha") }, visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = { TextButton(onClick = { passwordVisible = !passwordVisible }) { Text(if (passwordVisible) "Ocultar" else "Mostrar") } },
                    singleLine = true, shape = RoundedCornerShape(14.dp))
                Button(onClick = {
                    val result = store.login(identifier, password)
                    if (result.account != null) onAuthenticated(result.account)
                    else error = result.error ?: "Não foi possível entrar."
                }, enabled = identifier.isNotBlank() && password.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    shape = RoundedCornerShape(17.dp)) { Text("Entrar", fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { signInWithGoogle() }, enabled = !loading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(17.dp)) {
                    if (loading) CircularProgressIndicator(Modifier.size(19.dp), strokeWidth = 2.dp)
                    else Text("Continuar com Google (opcional)")
                }
                TextButton(onClick = { isRegister = true; error = ""; password = ""; confirmPassword = "" }) {
                    Text("Criar uma conta")
                }
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall)
            if (accepted) TextButton(onClick = { showLegal = true }) { Text("Termos e política de privacidade") }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (showLegal) AlertDialog(
        onDismissRequest = { showLegal = false },
        title = { Text("Termos de uso e política de privacidade") },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Funcionamento local", fontWeight = FontWeight.Bold)
                Text("O CustomBoot armazena neste aparelho o perfil, as preferências, os projetos e os arquivos .mrc. Esta versão não possui servidor de contas nem sincronização em nuvem.")
                Text("2. Conta e senha", fontWeight = FontWeight.Bold)
                Text("O cadastro usa nome de usuário, e-mail e senha. A senha é protegida por derivação criptográfica com salt e fica armazenada localmente. Não há recuperação de senha nesta versão.")
                Text("3. Login Google opcional", fontWeight = FontWeight.Bold)
                Text("O Google é um método adicional de acesso. O e-mail retornado é usado para localizar uma conta já cadastrada com o mesmo endereço. O Google não é obrigatório.")
                Text("4. Arquivos e compartilhamento", fontWeight = FontWeight.Bold)
                Text("Os arquivos são processados no aparelho. Ao compartilhar, você escolhe o aplicativo ou destinatário.")
                Text("5. Limitações e privacidade", fontWeight = FontWeight.Bold)
                Text("Sem backend, não há reserva global de usuário, sincronização entre aparelhos ou recuperação de conta. O e-mail não aparece publicamente no perfil.")
                Text("6. Consentimento", fontWeight = FontWeight.Bold)
                Text("O aceite é obrigatório para entrar ou criar uma conta. Os dados locais permanecem no aparelho até serem removidos pelo aplicativo ou pela limpeza dos dados.")
                Text("Este texto descreve o funcionamento desta versão e não constitui aconselhamento jurídico.")
            }
        },
        confirmButton = { TextButton(onClick = {
            accepted = true; store.acceptTerms(); showLegal = false; error = ""
        }) { Text("Aceitar e continuar") } },
        dismissButton = { TextButton(onClick = { accepted = false; showLegal = false }) { Text("Não aceitar") } }
    )
}
private tailrec fun Context.findActivityContext(): Context = when (this) {
    is androidx.activity.ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivityContext()
    else -> this
}
