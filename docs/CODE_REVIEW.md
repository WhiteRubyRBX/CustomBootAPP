# Revisão técnica e plano de qualidade

Escopo: branch `first-version-review`. Este documento registra os achados verificados no código e separa correções aplicadas de trabalho ainda pendente.

## Correções aplicadas nesta revisão

- `MainActivity.kt` foi reduzido ao ponto de entrada Android; a composição raiz passou para `CustomBootApp.kt`.
- As telas que usam `Step`, `ExamplePost` e `LocalReduceMotion` receberam os imports corretos.
- As telas passaram a chamar o modificador existente `rubberBandOverscroll()`, evitando referências a `rubberBandBottom()` inexistentes.
- `LocalAccountStore.kt` agora pertence ao pacote `data`, coerente com seu diretório.
- O backup automático do Android foi desativado no manifesto porque as preferências locais contêm hashes de credenciais.
- A análise de GIF agora limita a entrada a 32 MiB antes de decodificar, reduzindo risco de consumo excessivo de memória.
- O ViewModel publica progresso em intervalos de quatro quadros, evitando criar uma coroutine na thread principal para cada callback nativo.
- A geração captura `UnsatisfiedLinkError` separadamente e não converte cancelamentos em erros de geração (`MediaWorkflowViewModel.kt:86-129`).
- A instalação MRC usa nomes temporários únicos, serializa substituições na instância do serviço e valida caminhos ZIP, pastas, sequência dos quadros, dimensões e FPS antes de substituir o original.
- As operações assíncronas de leitura/compartilhamento/instalação preservam `CancellationException`.

## Achados restantes

### 1. Orquestração ainda concentrada em CustomBootApp

**Prioridade: média | Arquivo:** `app/src/main/java/com/whiteruby/customboot/CustomBootApp.kt:80-506`

A Activity está separada, mas a composição raiz ainda concentra estado de autenticação, tema, navegação, reprodução, seleção de mídia e integração Shizuku.

**Ação recomendada:**
1. Criar `ThemeInstallerViewModel` para estado, permissão, conexão, diagnóstico e substituição via Shizuku.
2. Criar um `AppUiState` imutável para tema, conta, aba, detalhe e mensagens.
3. Extrair `AppNavigation`/ `AppScaffold` para um arquivo de UI dedicado.
4. Manter a lógica de conversão no `MediaWorkflowViewModel` e os composables sem operações de arquivo ou chamadas de serviço.

Evitar uma extração mecânica que apenas mova centenas de linhas para outro arquivo sem separar responsabilidades.

### 2. Autenticação local não é autenticação de produção

**Prioridade: alta para publicação | Arquivo:** `app/src/main/java/com/whiteruby/customboot/data/LocalAccountStore.kt:22-23, 59-80, 83-102, 126-129`

As senhas locais são derivadas com PBKDF2-HMAC-SHA256, salt aleatório e 120.000 iterações. A senha em texto puro não é persistida. Os registros e hashes, porém, ficam em SharedPreferences privadas, sem criptografia adicional. O backup Android foi desativado nesta revisão.

O fluxo `google-demo` é explicitamente demonstrativo, não OAuth do Google, e não prova identidade.

**Ação recomendada:** manter a interface claramente identificada como conta local/demonstração enquanto não houver backend/OAuth real. Antes de tratar esses dados como credenciais de produção, avaliar criptografia com Android Keystore, migração de dados e política de recuperação. Não apresentar o login atual como proteção de conta remota.

### 3. Estimativa de FPS para vídeos com taxa variável

**Prioridade: média | Arquivo:** `app/src/main/java/com/whiteruby/customboot/MediaAnalyzer.kt:62-68, 89-118`

A taxa média é estimada pela quantidade de timestamps dividida pela duração. Isso é uma aproximação para vídeos VFR e não preserva necessariamente a cadência temporal original. O README já documenta essa limitação.

**Ação recomendada:** criar testes com amostras CFR e VFR, comparar timestamps selecionados e confirmar que a geração não cria quadros artificiais. Preservar a regra do produto de não aumentar a taxa acima da origem e limitar a saída a 30 FPS.

### 4. GIFs com dimensões extremas

**Prioridade: média | Arquivo:** `app/src/main/java/com/whiteruby/customboot/MediaAnalyzer.kt:33-34, 89-118`

O limite de 32 MiB protege contra arquivos de entrada excessivos, mas não substitui validação de largura, altura e total de pixels. Um GIF relativamente pequeno pode declarar dimensões extremas e gerar custo alto de decodificação.

**Ação recomendada:** validar dimensões e produto largura × altura antes de aceitar a mídia; cobrir GIFs truncados, tabelas de cores incompletas e dimensões fora do limite nos testes.

### 5. Reprodução dos vídeos do feed

**Prioridade: baixa no conjunto atual | Arquivo:** `app/src/main/java/com/whiteruby/customboot/VideoPlaybackRegistry.kt:28-38, 60-76`

Os players são preparados na criação do feed e a reprodução é pausada quando o item deixa de estar visível ou o app vai para segundo plano. Isso atende ao comportamento solicitado para o feed atual de três vídeos.

**Ação recomendada:** se o feed crescer, medir memória e decodificadores simultâneos. Manter os itens preparados conforme o requisito do produto, mas impor um limite de players ativos e testar ciclo de vida, rotação e retorno do segundo plano.

### 6. Cobertura de testes insuficiente para operações destrutivas

**Prioridade: alta antes de publicação**

Os testes existentes em `app/src/test/java/com/whiteruby/customboot/MediaInfoTest.kt:6-36` e `GifTimingTest.kt:6-37` cobrem cálculo de pastas/FPS e parsing básico de delays GIF. Ainda faltam testes específicos para:

- Arquivo ZIP malformado, entradas duplicadas, caminhos inesperados e sequência inválida de `partN`.
- Falha durante backup, cópia temporária, rename e restauração.
- Cancelamento de geração e compartilhamento.
- Permissão Shizuku negada, serviço desconectado e UID não suportado.
- Persistência e migração de contas locais.
- Reprodução pausada/retomada após navegação, rotação e segundo plano.

**Ação recomendada:** extrair validação ZIP para uma classe Kotlin pura testável sem Shizuku e testar a instalação com filesystem temporário. Para Shizuku e Theme Manager, complementar com testes instrumentados no dispositivo.

### 7. Compatibilidade Xiaomi ainda depende de teste real

**Prioridade: alta antes de publicar**

O serviço valida o arquivo, cria backup SHA-256, escreve temporário e usa rename. Isso reduz risco de corrupção, mas não comprova que cada versão do Theme Manager e HyperOS permite o acesso e aceita o arquivo.

**Ação recomendada:** testar listagem, substituição e restauração com um MRC real no aparelho-alvo, registrar versão do Android/HyperOS/Theme Manager e verificar o resultado após reiniciar. Não declarar compatibilidade universal.

## UI, movimento e acessibilidade

O HTML e o documento de protótipo anterior foram arquivados. A fonte de verdade é o app Kotlin atual. A reformulação atual estabelece um sistema visual dark-first com superfícies sólidas, acentos quentes e transições funcionais; não há obrigação de reproduzir layouts antigos.

- Rubber-banding usa `ui/RubberBandScroll.kt:29-100` e deve permanecer amortecido, interrompível e desativado com Reduzir movimento.
- Navegação e detalhes usam `CustomBootApp.kt:429-468` com `AnimatedContent`, transições curtas e alternativa sem movimento.
- Lottie (Airbnb) já está instalada; reutilizar essa dependência antes de adicionar outra biblioteca.
- Springs de Compose são adequadas para seleção, votos e salvar; evitar animações longas em tarefas operacionais.
- Skeleton/shimmer só deve existir enquanto a análise estiver em andamento (`ui/HomeScreens.kt:90-123`); erros devem ser estáticos e legíveis.
- Manter alvos de toque de pelo menos 48 dp, rótulos acessíveis e respeito aos insets do sistema.

## Validação

**Pendente:** build e testes no GitHub Actions para o SHA final desta revisão. A última execução de CI conhecida pertence a um SHA anterior e falhou; ela não valida os commits atuais. Também estão pendentes inspeção visual em telas compactas/landscape e teste real de substituição/restauração no Xiaomi.

Não considerar a revisão concluída até que o CI passe e os testes de dispositivo sejam realizados.
