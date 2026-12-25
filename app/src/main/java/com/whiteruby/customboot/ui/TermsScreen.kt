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
        Text("3. Código aberto, modificações e atribuição", fontWeight = FontWeight.Bold)
        Text("O código-fonte do CustomBoot é público e distribuído sob a GNU General Public License v3.0 (GPL-3.0), conforme o arquivo LICENSE do projeto. Você pode estudar, reutilizar, modificar e redistribuir o código respeitando integralmente essa licença, incluindo a preservação dos avisos de direitos autorais e licença, a disponibilização do código-fonte correspondente e a identificação das alterações nas versões modificadas. Ao reutilizar código deste projeto, mantenha os créditos de autoria com a atribuição: \"WhiteRuby; code reutilized\". Não apresente o trabalho original ou partes dele como se fossem de sua autoria. A remoção de créditos, a falsa atribuição de autoria ou o uso de materiais sem autorização poderá resultar nas medidas legais cabíveis, conforme a legislação brasileira e os direitos aplicáveis. Esta condição não substitui nem restringe os direitos concedidos pela GPL-3.0.")
        Text("4. Créditos de personagens e mídias de exemplo", fontWeight = FontWeight.Bold)
        Text("Os personagens mascotes utilizados no aplicativo são de autoria de Bruce Bronze: https://www.tiktok.com/@brucebronze. Os vídeos exibidos como exemplos não são de autoria do desenvolvedor do CustomBoot; pertencem aos respectivos criadores. Esses personagens e vídeos são conteúdos de terceiros e não são automaticamente licenciados pela GPL-3.0 do código do aplicativo. Respeite os direitos de seus autores e obtenha autorização antes de reutilizá-los ou redistribuí-los. O uso de personagens furry e de vídeos com essa temática reflete apenas o gosto pessoal e a identidade criativa do desenvolvedor. Não utilize este aplicativo, seus exemplos ou seus espaços de divulgação para direcionar ataques, assédio, insultos ou mensagens de ódio ao desenvolvedor ou a outras pessoas por serem furry, por gostarem da comunidade furry ou por utilizarem esse tipo de conteúdo. Discordâncias e críticas devem ser respeitosas e direcionadas ao trabalho, nunca à identidade ou aos gostos pessoais de alguém.")
        Text("5. Uso de ferramentas de inteligência artificial", fontWeight = FontWeight.Bold)
        Text("A inteligência artificial foi utilizada apenas como ferramenta de apoio em tarefas como correção de bugs, revisão de alguns elementos de design e criação da introdução em vídeo, além de auxílio pontual na tradução. A pesquisa, os testes práticos, a identificação de erros e padrões de funcionamento, a validação da extração dos frames e a implementação e verificação da geração dos arquivos .mrc foram conduzidos pelo desenvolvedor, que utilizou esse processo de experimentação, com apoio de IA, para construir o CustomBoot e cumprir sua função de criar e aplicar boot animations.")
        Text("6. Privacidade e processamento local", fontWeight = FontWeight.Bold)
        Text("O CustomBoot não coleta, transmite nem compartilha dados pessoais ou dados de uso. Não há conta, cadastro, login Google, servidor remoto, analytics ou banco de dados na nuvem. A conversão, as configurações, a aceitação dos termos e o gerenciamento dos arquivos são processados e armazenados localmente no dispositivo. Os arquivos selecionados pelo usuário permanecem no aparelho, salvo quando o próprio usuário decide compartilhá-los ou exportá-los por meio de outros aplicativos.")
        Text("7. Shizuku e aplicação no sistema", fontWeight = FontWeight.Bold)
        Text("O Shizuku é necessário para que o CustomBoot acesse, com autorização explícita, os arquivos de boot animation do sistema e aplique ou substitua um arquivo .mrc. A criação, importação, visualização e organização dos arquivos .mrc acontecem localmente e não exigem Shizuku. O Shizuku deve estar instalado, iniciado e autorizado pelo usuário. O aplicativo não obtém acesso privilegiado por conta própria.")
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
