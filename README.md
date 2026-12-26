<div align="center">

  <img src="https://raw.githubusercontent.com/WhiteRubyRBX/CustomBootAPP/main/app/src/main/res/drawable-nodpi/mascote_sem_fundo.png" width="180" alt="Mascote do CustomBoot" />

  <h1>CustomBootAPP</h1>

  **Crie, organize e aplique boot animations personalizadas em dispositivos Xiaomi.**

  Um aplicativo Android de código aberto para converter vídeos e GIFs em arquivos `.mrc`, visualizar exemplos e gerenciar animações de inicialização pelo Theme Manager.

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

## ✨ Recursos

- **Conversão de mídia:** transforme vídeos MP4 e GIFs em arquivos `.mrc`.
- **Análise antes da conversão:** confira duração, resolução, FPS estimado e quantidade de quadros.
- **Geração organizada:** os quadros são separados nas pastas `part0`, `part1` e seguintes, com um `desc.txt` compatível com a estrutura utilizada pelo Theme Manager.
- **Otimização de quadros:** opção para otimizar os JPEGs extraídos de vídeos.
- **Importação de MRC:** importe arquivos existentes para a biblioteca local e normalize a estrutura quando necessário.
- **Biblioteca de projetos:** mantenha os arquivos MRC gerados e importados no próprio aparelho.
- **Exemplos de animações:** explore vídeos de demonstração e coleções temáticas disponíveis no aplicativo.
- **Pré-visualização:** confira os vídeos de exemplo antes de escolher uma referência.
- **Aplicação pelo Theme Manager:** navegue pelos arquivos de boot animation e substitua uma animação usando Shizuku.
- **Backup:** opção de criar uma cópia da animação original antes da substituição.
- **Interface nativa:** desenvolvido em Kotlin e Jetpack Compose, com tema escuro e claro.

## 📥 Download

**Ainda não há uma versão publicada na página de Releases.**

Quando uma versão estiver disponível, os APKs oficiais serão publicados em:

<div align="center">
  <a href="https://github.com/WhiteRubyRBX/CustomBootAPP/releases">
    <img src="https://img.shields.io/badge/Download-GitHub_Releases-181717?style=for-the-badge&logo=github" alt="Baixar pelo GitHub Releases" />
  </a>
</div>

Builds de desenvolvimento e o resultado da compilação podem ser acompanhados na aba [Actions](https://github.com/WhiteRubyRBX/CustomBootAPP/actions).

## 🚀 Como usar

### 1. Criar uma animação

1. Abra a área **Criar** no aplicativo.
2. Selecione um vídeo ou GIF armazenado no dispositivo.
3. Aguarde a análise da mídia e confira as informações detectadas.
4. Ajuste as opções de conversão disponíveis.
5. Inicie a geração e aguarde a extração e organização dos quadros.
6. Salve o arquivo `.mrc` gerado na biblioteca do aplicativo ou compartilhe-o.

### 2. Importar um arquivo MRC

1. Abra a área **Projetos**.
2. Escolha a opção de importar um arquivo.
3. Selecione o arquivo `.mrc` no armazenamento.
4. O aplicativo verifica e organiza o arquivo para uso na biblioteca local.

### 3. Aplicar no Theme Manager

1. Instale e inicie o [Shizuku](https://shizuku.rikka.app/).
2. Conceda ao CustomBoot a autorização solicitada pelo Shizuku.
3. Abra o fluxo de aplicação no CustomBoot.
4. Selecione a animação de boot que deseja substituir.
5. Escolha o arquivo MRC e confirme a operação.
6. Quando disponível, mantenha ativada a opção de backup para preservar a animação original.

> **Atenção:** a substituição de arquivos do sistema envolve riscos. Faça backup da animação original e confirme a compatibilidade do arquivo antes de aplicá-lo. O CustomBoot não consegue garantir o comportamento de todos os dispositivos ou versões do Theme Manager.

## ⚙️ Requisitos e compatibilidade

| Requisito | Informação |
|---|---|
| Sistema | Android 8.0 (API 26) ou superior |
| Formatos de entrada | Vídeo MP4 e GIF |
| Formato de saída | `.mrc` (contêiner ZIP com estrutura de boot animation) |
| Aplicação no sistema | Shizuku instalado, iniciado e autorizado |
| Conexão com a internet | Não é necessária para as funções locais |

A criação, importação, organização e visualização dos arquivos acontecem localmente. O Shizuku é necessário somente para as operações que acessam e substituem arquivos do Theme Manager.

## 🧩 Sobre o formato MRC

O arquivo gerado utiliza um contêiner ZIP com uma estrutura de boot animation:

```text
CustomBoot.mrc
├── desc.txt
├── part0/
│   ├── 1_00000.jpg
│   ├── 1_00001.jpg
│   └── ...
└── part1/
    ├── 1_00052.jpg
    └── ...
```

O `desc.txt` informa a largura, a altura, o FPS e as pastas que contêm os quadros. O aplicativo valida a estrutura do arquivo antes de finalizar a geração.

### Limitações conhecidas

- O FPS de vídeos é estimado a partir das informações da mídia. Em vídeos com taxa de quadros variável (VFR), o valor pode não representar perfeitamente os intervalos originais.
- A extração busca o quadro mais próximo de cada timestamp. Dependendo da mídia, isso pode resultar em quadros repetidos ou omitidos.
- GIFs com tempos de exibição diferentes entre quadros podem não manter exatamente a cadência original.
- A otimização de imagens não garante que todos os arquivos fiquem menores.
- A compatibilidade final depende do dispositivo, da versão do sistema e do Theme Manager. Testes em aparelhos reais continuam necessários.

## 🔒 Privacidade

O CustomBoot foi projetado para funcionar localmente:

- Não possui conta, cadastro ou login Google.
- Não utiliza servidor remoto, banco de dados na nuvem ou comunidade online.
- Não coleta nem envia dados pessoais ou estatísticas de uso.
- Os arquivos e as configurações são mantidos no dispositivo.
- O compartilhamento de arquivos só acontece quando o próprio usuário inicia essa ação por meio do Android.

O Shizuku fornece a autorização explícita necessária para determinadas operações no sistema. Ele não é um mecanismo de coleta ou envio de dados do CustomBoot.

## 🛠️ Desenvolvimento

O projeto utiliza:

- **Kotlin** — linguagem principal.
- **Jetpack Compose** — interface Android.
- **Media3** — reprodução de mídia.
- **FFmpeg Kit** — extração e processamento de quadros.
- **Shizuku** — acesso autorizado aos arquivos do Theme Manager.
- **Gradle** — automação de compilação e testes.

### Compilar o projeto

Requisitos para desenvolvimento:

- Android Studio compatível com o Android Gradle Plugin utilizado pelo projeto.
- JDK 17.
- Android SDK com API 35.

Clone o repositório:

```bash
git clone https://github.com/WhiteRubyRBX/CustomBootAPP.git
cd CustomBootAPP
```

Compile a versão de depuração:

```bash
./gradlew assembleDebug
```

Execute os testes unitários:

```bash
./gradlew test
```

O APK de depuração é gerado em:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 🤝 Contribuições

Contribuições, correções e sugestões são bem-vindas.

1. Verifique se já existe uma [issue](https://github.com/WhiteRubyRBX/CustomBootAPP/issues) relacionada ao problema.
2. Descreva a alteração que pretende fazer.
3. Crie um fork e trabalhe em uma branch própria.
4. Teste a compilação e os testes unitários.
5. Envie um Pull Request com uma descrição clara das mudanças.

Ao reutilizar ou modificar o código, mantenha os avisos de licença e os créditos de autoria exigidos pela GPL-3.0. Identifique claramente as alterações realizadas e não apresente código de terceiros como trabalho próprio.

## 💜 Créditos

- **Desenvolvimento:** [WhiteRubyRBX](https://github.com/WhiteRubyRBX).
- **Personagens mascotes:** Bruce Bronze — [TikTok](https://www.tiktok.com/@brucebronze). Os personagens são conteúdos de terceiros e não estão automaticamente licenciados junto com o código.
- **Ferramentas de IA:** utilizadas como apoio em correções de bugs, revisão de design, criação da introdução em vídeo e auxílio pontual na tradução. A implementação e a validação do projeto são responsabilidade do desenvolvedor.

Os vídeos de demonstração pertencem aos respectivos criadores. Não reutilize personagens, vídeos ou outros materiais de terceiros sem verificar suas permissões.

## 📄 Licença

O código-fonte do CustomBootAPP é distribuído sob a **GNU General Public License v3.0 (GPL-3.0)**. Consulte o arquivo [LICENSE](LICENSE) para ler os termos completos.

A licença do código não concede automaticamente direitos sobre mascotes, vídeos de demonstração, imagens ou outros materiais de terceiros incluídos no aplicativo.

---

<div align="center">

  Feito por **WhiteRuby**.

  <a href="https://github.com/WhiteRubyRBX/CustomBootAPP">CustomBootAPP no GitHub</a>

</div>
