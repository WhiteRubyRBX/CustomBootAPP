<div align="center">

  <img src="https://raw.githubusercontent.com/WhiteRubyRBX/CustomBootAPP/main/app/src/main/res/drawable-nodpi/mascote_sem_fundo.png" width="180" alt="Mascote do CustomBoot" />

  <h1>CustomBootAPP</h1>

  **Crie, organize e aplique animações de inicialização personalizadas em dispositivos Xiaomi.**

  Um aplicativo Android de código aberto para converter vídeos e GIFs em arquivos `.mrc`, importar animações existentes e substituir arquivos de boot pelo Theme Manager com autorização do Shizuku.

  <br />

  <a href="https://github.com/WhiteRubyRBX/CustomBootAPP/actions/workflows/android.yml">
    <img src="https://github.com/WhiteRubyRBX/CustomBootAPP/actions/workflows/android.yml/badge.svg?branch=main" alt="Android build and tests" />
  </a>
  <a href="https://github.com/WhiteRubyRBX/CustomBootAPP/blob/main/LICENSE">
    <img src="https://img.shields.io/badge/license-GPL--3.0-blue.svg" alt="GPL-3.0 license" />
  </a>
  <a href="https://developer.android.com/about/versions/oreo">
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 or newer" />
  </a>
  <a href="https://kotlinlang.org/">
    <img src="https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  </a>

  <br /><br />

  <a href="https://github.com/WhiteRubyRBX/CustomBootAPP">Código-fonte</a>
  ·
  <a href="https://github.com/WhiteRubyRBX/CustomBootAPP/issues">Reportar um problema</a>
  ·
  <a href="https://github.com/WhiteRubyRBX/CustomBootAPP/releases">Releases</a>

</div>

---

## Download

A primeira versão pública já está disponível.

<div align="center">

  <a href="https://github.com/WhiteRubyRBX/CustomBootAPP/releases/download/v1/CustomBootXiaomi.apk">
    <img src="https://img.shields.io/badge/Download-APK_v1.0-181717?style=for-the-badge&logo=android&logoColor=white" alt="Baixar CustomBootAPP v1.0" />
  </a>

  **[Ver todas as Releases](https://github.com/WhiteRubyRBX/CustomBootAPP/releases)**

</div>

| Informação | Detalhes |
|---|---|
| Versão publicada | CustomBootAPP v1.0 |
| Tag | `v1` |
| Arquivo | `CustomBootXiaomi.apk` |
| Distribuição | GitHub Releases |

Baixe o APK pelo link acima e instale-o no Android. Se o sistema bloquear a instalação, permita a instalação de aplicativos da origem utilizada nas configurações do próprio Android.

## Recursos

- **Conversão de mídia:** transforme vídeos e GIFs em arquivos `.mrc`.
- **Análise da mídia:** identifica duração, dimensões e quadros disponíveis antes da conversão.
- **Controle de FPS:** respeita a taxa de quadros de origem e aplica o limite configurado, sem aumentar artificialmente a taxa para criar quadros extras.
- **Extração de quadros:** utiliza FFmpeg para processar a mídia e conferir os arquivos extraídos.
- **Otimização JPEG:** oferece uma etapa opcional de otimização dos quadros JPEG.
- **Importação de MRC:** importa arquivos existentes, valida sua estrutura e reorganiza os quadros para a biblioteca.
- **Biblioteca local:** mantém os arquivos MRC gerados e importados no armazenamento privado do aplicativo.
- **Animações de exemplo:** permite explorar demonstrações e salvar referências na biblioteca.
- **Aplicação pelo Theme Manager:** lista animações MRC disponíveis e substitui a escolhida com autorização do Shizuku.
- **Backup e restauração de segurança:** pode preservar uma cópia do arquivo original e verifica a integridade durante a substituição.
- **Interface Android:** desenvolvida em Kotlin e Jetpack Compose, com temas claro e escuro.

## Como usar

### 1. Criar uma animação

1. Abra a área **Criar**.
2. Selecione um vídeo ou GIF disponível no dispositivo.
3. Confira as informações da mídia e ajuste as opções de conversão.
4. Inicie a geração e acompanhe o progresso da extração.
5. Aguarde a validação dos quadros e a criação do arquivo `.mrc`.
6. Salve ou compartilhe o arquivo gerado.

### 2. Importar um arquivo MRC

1. Abra **Projetos** ou a biblioteca.
2. Toque em **Importar .mrc**.
3. Escolha o arquivo no seletor do Android.
4. Aguarde a validação e a reorganização.
5. O arquivo importado aparecerá na biblioteca local.

### 3. Aplicar uma animação pelo Theme Manager

1. Instale e inicie o [Shizuku](https://shizuku.rikka.app/).
2. Conceda ao CustomBoot a autorização solicitada.
3. Abra a função de aplicação no aplicativo.
4. Atualize ou consulte a lista de animações MRC encontradas.
5. Escolha a animação do sistema que deseja substituir.
6. Selecione o arquivo MRC personalizado e confirme.
7. Mantenha o backup ativado se quiser preservar uma cópia permanente do arquivo original.

> **Atenção:** a substituição altera arquivos utilizados pelo sistema. Um arquivo incompatível ou uma falha durante a aplicação pode impedir a animação de funcionar corretamente. Faça backup, confira o arquivo e não desligue o dispositivo durante a operação. A compatibilidade depende da versão do Android, da MIUI/HyperOS e do Theme Manager.

## Requisitos e compatibilidade

| Requisito | Informação |
|---|---|
| Android mínimo | Android 8.0 (API 26) |
| Android de compilação | API 35 |
| Formatos de entrada | Vídeos compatíveis com o Android/FFmpeg e GIF |
| Formato de saída | `.mrc` |
| Aplicação no sistema | Shizuku instalado, iniciado e autorizado |
| Dispositivo | Foco em dispositivos Xiaomi com Theme Manager |

O aplicativo pode ser instalado em versões Android compatíveis, mas isso não significa que a substituição de animações MRC funcione em todos os aparelhos. A estrutura dos arquivos e o acesso ao Theme Manager variam conforme a versão do sistema.

### Observações sobre a conversão

- A taxa de quadros de saída é limitada pelas configurações e pela mídia de origem. O aplicativo não deve aumentar artificialmente o FPS para inventar quadros.
- A seleção de quadros de vídeos é baseada nos timestamps disponibilizados pela faixa de vídeo.
- GIFs têm seus tempos entre quadros analisados; ainda assim, diferenças entre decodificadores podem afetar a reprodução final.
- A otimização JPEG pode alterar a qualidade e não garante que todos os arquivos fiquem menores.
- Vídeos longos e arquivos grandes podem exigir bastante armazenamento temporário e memória.
- A compatibilidade final do MRC depende do dispositivo e do Theme Manager.

## Privacidade

O CustomBoot foi desenvolvido para executar suas funções localmente:

- O manifesto Android do aplicativo não declara a permissão `INTERNET`.
- Não há integração declarada com servidor remoto, Firebase ou banco de dados em nuvem.
- A criação, importação, organização e pré-visualização dos arquivos são realizadas no dispositivo.
- Os arquivos da biblioteca são mantidos no armazenamento privado do aplicativo.
- O compartilhamento só ocorre quando o usuário inicia essa ação pelo Android.
- O Shizuku é utilizado para conceder acesso autorizado às operações necessárias no Theme Manager.

## Desenvolvimento

Tecnologias principais:

- **Kotlin:** linguagem do aplicativo.
- **Jetpack Compose:** interface e componentes visuais.
- **Media3:** reprodução de mídia.
- **FFmpeg Kit:** extração e processamento de quadros.
- **Shizuku:** comunicação autorizada com operações do sistema.
- **Gradle:** compilação e automação de testes.

### Compilar o projeto

Requisitos:

- JDK 17.
- Android SDK com plataforma API 35.
- Gradle Wrapper do repositório.

Clone o projeto:

```bash
git clone https://github.com/WhiteRubyRBX/CustomBootAPP.git
cd CustomBootAPP
```

Gere o APK de depuração:

```bash
./gradlew assembleDebug
```

Execute os testes unitários:

```bash
./gradlew testDebugUnitTest
```

O APK de depuração será gerado em:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Integração contínua

O GitHub Actions executa a compilação de depuração, verifica o ícone empacotado e roda os testes unitários em pushes para as branches configuradas e em Pull Requests. O APK de desenvolvimento é disponibilizado como artefato da execução.

Acompanhe as execuções em [GitHub Actions](https://github.com/WhiteRubyRBX/CustomBootAPP/actions).

## Contribuições

Contribuições, correções, traduções e sugestões são bem-vindas.

1. Confira se já existe uma [issue](https://github.com/WhiteRubyRBX/CustomBootAPP/issues) sobre o assunto.
2. Descreva a alteração proposta.
3. Crie um fork e trabalhe em uma branch própria.
4. Compile o projeto e execute os testes.
5. Envie um Pull Request com uma descrição clara.

Ao reutilizar ou modificar o código, preserve os avisos de licença e os créditos de autoria aplicáveis. Identifique as alterações realizadas e respeite os termos da GPL-3.0.

## Créditos

- **Desenvolvimento:** [WhiteRubyRBX](https://github.com/WhiteRubyRBX).
- **Personagens mascotes:** Bruce Bronze — [TikTok](https://www.tiktok.com/@brucebronze). Os personagens são materiais de terceiros e não estão automaticamente licenciados junto com o código.
- **Vídeos de demonstração:** pertencem aos respectivos criadores. Verifique as permissões antes de reutilizar vídeos, personagens, imagens ou outros materiais.

O uso de ferramentas de inteligência artificial no desenvolvimento foi de apoio para revisão de código, correção de bugs, avaliação de design e tradução. A autoria e as decisões finais do projeto permanecem sob responsabilidade do mantenedor.

## Licença

O código-fonte do CustomBootAPP é distribuído sob a **GNU General Public License v3.0 (GPL-3.0)**. Consulte o arquivo [LICENSE](LICENSE) para ler os termos completos.

A licença do código não concede automaticamente direitos sobre mascotes, vídeos de demonstração, imagens ou outros materiais de terceiros incluídos no aplicativo.

---

<div align="center">

  Feito por **WhiteRuby**.

  <a href="https://github.com/WhiteRubyRBX/CustomBootAPP">CustomBootAPP no GitHub</a>

</div>
