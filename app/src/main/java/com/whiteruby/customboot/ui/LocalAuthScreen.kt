package com.whiteruby.customboot

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.whiteruby.customboot.data.LocalAccountStore

@Composable
internal fun TermsScreen(store: LocalAccountStore, onAccepted: () -> Unit) {
    var accepted by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Mascot()
        Text("Termos de Uso", style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold)
        Text(
            "Antes de usar o CustomBoot, leia e aceite estas condições.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text("1. Uso do aplicativo", fontWeight = FontWeight.Bold)
        Text("O CustomBoot permite converter vídeos e GIFs em arquivos .mrc para uso em dispositivos compatíveis. Você é responsável pelo conteúdo que selecionar e pelos arquivos que aplicar.")
        Text("2. Compatibilidade e riscos", fontWeight = FontWeight.Bold)
        Text("A aplicação de boot animations pode falhar ou causar comportamento inesperado no sistema. Faça e mantenha uma cópia de segurança da animação original antes de substituí-la.")
        Text("3. Conteúdo e direitos", fontWeight = FontWeight.Bold)
        Text("Use apenas mídias que você tenha autorização para utilizar. O aplicativo não concede direitos sobre conteúdos de terceiros.")
        Text("4. Funcionamento offline", fontWeight = FontWeight.Bold)
        Text("O aplicativo não exige conta, cadastro, login ou servidor para suas funções locais. Os arquivos são processados no próprio dispositivo.")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = accepted, onCheckedChange = { accepted = it })
            Text("Li e aceito os Termos de Uso.", fontWeight = FontWeight.Medium)
        }
        Button(
            onClick = {
                store.acceptTerms()
                onAccepted()
            },
            enabled = accepted,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text("Aceitar e continuar")
        }
    }
}
