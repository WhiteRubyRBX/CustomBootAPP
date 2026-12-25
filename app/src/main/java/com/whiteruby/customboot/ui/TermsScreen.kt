package com.whiteruby.customboot

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.whiteruby.customboot.data.TermsAcceptanceStore

@Composable
internal fun TermsScreen(store: TermsAcceptanceStore, onAccepted: () -> Unit) {
    var accepted by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Mascot()
        Text("Termos de Uso", style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold)
        Text("Leia e aceite estas condições para continuar usando o CustomBoot.")
        Text("1. Uso do aplicativo", fontWeight = FontWeight.Bold)
        Text("O CustomBoot converte vídeos e GIFs em arquivos .mrc para uso em dispositivos compatíveis. Você é responsável pelas mídias selecionadas e pelos arquivos que aplicar.")
        Text("2. Compatibilidade e segurança", fontWeight = FontWeight.Bold)
        Text("A aplicação de boot animations pode falhar ou causar comportamento inesperado no sistema. Mantenha uma cópia de segurança da animação original antes de substituí-la.")
        Text("3. Conteúdo e direitos", fontWeight = FontWeight.Bold)
        Text("Utilize apenas mídias que você tenha autorização para usar. O aplicativo não concede direitos sobre conteúdos de terceiros.")
        Text("4. Shizuku e aplicação no sistema", fontWeight = FontWeight.Bold)
        Text("O Shizuku é necessário para que o CustomBoot acesse, com autorização explícita, os arquivos de boot animation do sistema e aplique ou substitua um arquivo .mrc. A criação, importação, visualização e organização dos arquivos .mrc acontecem localmente e não exigem Shizuku. O Shizuku deve estar instalado, iniciado e autorizado pelo usuário. O aplicativo não obtém acesso privilegiado por conta própria.")
        Text("5. Processamento local", fontWeight = FontWeight.Bold)
        Text("O CustomBoot não exige conta, cadastro, login Google ou servidor. A conversão e o gerenciamento dos arquivos são feitos localmente no dispositivo.")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = accepted, onCheckedChange = { accepted = it })
            Text("Li e aceito os Termos de Uso.")
        }
        Button(
            onClick = { store.acceptTerms(); onAccepted() },
            enabled = accepted,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) { Text("Aceitar e continuar") }
    }
}
