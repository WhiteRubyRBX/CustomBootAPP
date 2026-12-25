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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
    var googleEmail by remember { mutableStateOf<String?>(null) }
    var googleName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }

    fun handleGoogleResult(email: String, name: String?) {
        val existing = store.findGoogleAccount(email)
        if (existing != null) {
            onAuthenticated(existing)
        } else {
            googleEmail = email
            googleName = name.orEmpty()
            displayName = name.orEmpty()
            username = email.substringBefore("@").replace(Regex("[^a-zA-Z0-9_.]"), "").take(20)
            if (username.length < 3) username = "usuario"
        }
    }

    fun startGoogleSignIn() {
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
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build()
                val result = credentialManager.getCredential(activityContext, request)
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val google = GoogleIdTokenCredential.createFrom(credential.data)
                    if (google.idToken.isBlank() || google.id.isBlank()) {
                        error = "O Google não retornou uma identidade válida."
                    } else {
                        handleGoogleResult(google.id, google.displayName)
                    }
                } else {
                    error = "O Google retornou um tipo de credencial não compatível."
                }
            } catch (e: GetCredentialException) {
                error = when (e) {
                    is androidx.credentials.exceptions.GetCredentialCancellationException -> "Login cancelado."
                    else -> "Não foi possível entrar com o Google: ${e.message ?: e.javaClass.simpleName}"
                }
            } catch (e: Exception) {
                error = "Falha no login Google: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                loading = false
            }
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(
            Modifier.fillMaxWidth().fillMaxHeight(.82f).align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {}
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Mascot(wow = loading || googleEmail != null)
            Text(
                if (googleEmail == null) "Seu estúdio está esperando."
                else "Vamos montar seu perfil.",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 27.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                if (googleEmail == null) "Entre com sua Conta do Google para continuar."
                else "Escolha como você aparecerá no CustomBoot.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )

            if (googleEmail == null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Termos de uso e privacidade", fontWeight = FontWeight.Bold)
                        Text(
                            "O CustomBoot mantém perfis e arquivos localmente neste aparelho. O login usa o Google para obter sua identidade e seu e-mail; o endereço fica privado e não aparece no perfil nem nos arquivos compartilhados.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = accepted, onCheckedChange = { accepted = it; if (it) store.acceptTerms() })
                            Text("Li e aceito os termos e a política de privacidade.", modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { showLegal = true }, contentPadding = PaddingValues(0.dp)) {
                            Text("Ler termos e política completos")
                        }
                    }
                }
                Button(
                    onClick = { startGoogleSignIn() },
                    enabled = accepted && !loading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(17.dp)
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text("Continuar com Google", fontWeight = FontWeight.Bold)
                }
                Text(
                    "O acesso sem conta e o cadastro por senha foram removidos.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center
                )
            } else {
                Text("Nome de exibição", modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = displayName, onValueChange = { displayName = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    shape = RoundedCornerShape(14.dp), placeholder = { Text("Seu nome ou apelido") }
                )
                Text("@username", modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = username, onValueChange = { username = it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' }.take(20) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    shape = RoundedCornerShape(14.dp), prefix = { Text("@") },
                    supportingText = { Text("3 a 20 caracteres. A disponibilidade é verificada apenas neste aparelho.") }
                )
                Text("Conta Google conectada. Seu Gmail não será exibido no perfil.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(
                    onClick = {
                        val result = store.registerGoogleAccount(displayName.ifBlank { googleName }, googleEmail.orEmpty(), username)
                        if (result.account != null) onAuthenticated(result.account)
                        else error = result.error ?: "Não foi possível criar o perfil."
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    enabled = username.length in 3..20 && displayName.isNotBlank(),
                    shape = RoundedCornerShape(17.dp)
                ) { Text("Criar perfil", fontWeight = FontWeight.Bold) }
                TextButton(onClick = { googleEmail = null; error = "" }) { Text("Voltar") }
            }

            if (error.isNotBlank()) {
                Text(error, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showLegal) {
        AlertDialog(
            onDismissRequest = { showLegal = false },
            title = { Text("Termos de uso e política de privacidade") },
            text = {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Funcionamento local", fontWeight = FontWeight.Bold)
                    Text("O CustomBoot armazena localmente neste aparelho o perfil, as preferências, os projetos e os arquivos .mrc criados. Não existe servidor ou sincronização em nuvem nesta versão.")
                    Text("2. Login Google", fontWeight = FontWeight.Bold)
                    Text("O login usa o Google Credential Manager para obter uma credencial de identidade. O aplicativo recebe o identificador de e-mail e o nome disponibilizados pelo Google. O e-mail é armazenado apenas localmente para reconhecer a conta e não é mostrado no perfil, feed ou metadados compartilhados.")
                    Text("3. Arquivos e compartilhamento", fontWeight = FontWeight.Bold)
                    Text("Os arquivos selecionados e gerados são processados no aparelho. Ao escolher compartilhar, você decide qual aplicativo ou destinatário receberá o arquivo. Confira o conteúdo antes de enviar.")
                    Text("4. Limitações", fontWeight = FontWeight.Bold)
                    Text("Sem backend, não há reserva global de @username, recuperação de conta pelo CustomBoot, sincronização entre aparelhos ou validação do token Google em servidor. O login confirma que o Credential Manager entregou uma credencial Google ao aplicativo, mas não substitui validação de identidade no servidor.")
                    Text("5. Consentimento", fontWeight = FontWeight.Bold)
                    Text("Você pode sair da conta pelo perfil. Os dados locais permanecem no aparelho até serem removidos pelo próprio aplicativo ou pela limpeza dos dados do app.")
                    Text("Este texto descreve o funcionamento desta versão e não constitui aconselhamento jurídico.")
                }
            },
            confirmButton = { TextButton(onClick = { accepted = true; store.acceptTerms(); showLegal = false }) { Text("Aceitar") } },
            dismissButton = { TextButton(onClick = { accepted = false; showLegal = false }) { Text("Fechar") } }
        )
    }
}

private tailrec fun Context.findActivityContext(): Context =
    when (this) {
        is androidx.activity.ComponentActivity -> this
        is ContextWrapper -> baseContext.findActivityContext()
        else -> this
    }
