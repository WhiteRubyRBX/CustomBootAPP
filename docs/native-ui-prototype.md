# CustomBootAPP · interface nativa

## Referência visual

A referência vigente é `CustomBoot-prototipo-v3.html`, acompanhada de `ajuste-v3.md` e das capturas em `referencias-v3.zip`. A escala é 1 px do HTML = 1 dp no Compose. O tema escuro é a primeira referência de validação; o claro deve preservar a mesma hierarquia e espaçamento.

## Tokens visuais

- Escuro: fundo `#151011`, superfície `#201819`, superfície elevada `#2C2223`, texto `#F5EDE8`, texto secundário `#BBABA8`, divisores `#322728`, laranja `#FF7A33`, destaque `#FF9C66`, sucesso `#90D7A2`.
- Claro: fundo `#F7F4F3`, superfície `#FFFFFF`, texto `#211719`, texto secundário `#6C5C5E`, divisores `#E5DCDA`, laranja `#A93D08`.
- Dynamic color desativado. Títulos usam Fredoka; dados, rótulos e botões usam Roboto.
- Botões em pílula com 52 dp; campos com raio de 12 dp; prévias com raio de 16 dp; folhas e formulários com raio superior de 28 dp.
- Não usar glassmorphism, gradientes decorativos, brilho atrás do mascote ou sombras coloridas. Cartões de feed, projetos, ajustes e perfil são substituídos por listas planas e divisores.

## Telas e navegação

- Introdução com quatro páginas e quatro indicadores lineares: mascote, sequência de quadros, estrutura real do MRC e comparação entre animação original e personalizada.
- Login/cadastro local com mascote expressivo, campos rotulados e tema correspondente à preferência do app. A autenticação ainda é local, sem Firebase ou Google OAuth real.
- Navegação inferior com quatro destinos: Início, Criar, Projetos e Ajustes. Perfil é aberto pelo avatar no topo.
- Início apresenta feed plano, controle segmentado e prévias de vídeo dentro de molduras de telefone.
- Criar apresenta seletor em formato de telefone com contorno tracejado. Os estados de mídia pronta, geração e conclusão usam superfícies sólidas e prévia da mídia em uma moldura de telefone.
- Projetos, Ajustes e Perfil usam hierarquia tipográfica, linhas e divisores, sem cartões decorativos.

## Conversão e instalação

- A conversão real é feita pelo pipeline de análise, extração e geração MRC. A estrutura de saída respeita até 52 PNGs por pasta `partN`, sem pastas vazias, e o FPS de saída é limitado a 30 sem duplicar quadros.
- O compartilhamento cria uma cópia independente do MRC em `Download/CustomBoot`.
- A substituição Xiaomi usa um explorador interno em tela cheia, alimentado pelo serviço Shizuku, porque o seletor de documentos do Android normalmente não consegue navegar em `Android/data` de outro app. A lista é filtrável e permite selecionar um arquivo MRC específico.
- Antes da substituição, o serviço cria um backup e confere o SHA-256. A cópia nova é validada como ZIP com `desc.txt` e PNGs, escrita em arquivo temporário e aplicada por rename atômico. Não apaga o original como fallback quando o rename falha.
- A compatibilidade real do caminho e da operação ainda precisa ser confirmada no aparelho Xiaomi. Diagnósticos de UID e caminhos são exibidos no explorador.

## Movimento e acessibilidade

- Compose controla navegação, estados e transições. Lottie é usado apenas para feedback vetorial local.
- A opção Reduzir movimento deve desativar animações não essenciais.
- Alvos de toque devem ter pelo menos 48 dp; ícones interativos precisam de descrições acessíveis.

## Validação pendente
- GIFs acima de 32 MB são recusados antes da decodificação para limitar o consumo de memória; reduzir ou otimizar o arquivo é necessário antes de importar.

- Build e testes unitários no GitHub Actions após as alterações mais recentes.
- Comparação visual em aparelho nas telas escura e clara, incluindo 360 × 640 dp e escala de fonte 1,3.
- Teste de instalação/substituição/restauração com um MRC real no Theme Manager do Xiaomi.

## Revisão responsiva e áreas seguras

- O app usa edge-to-edge; telas principais recebem o espaço reservado pelo `Scaffold`, com `TopAppBar` e `NavigationBar` responsáveis pelos próprios insets.
- O explorador MRC em diálogo de tela cheia aplica `safeDrawingPadding()` e `imePadding()` no conteúdo inteiro. O rodapé não aplica um segundo inset de navegação, evitando deslocamento e sobreposição da ação principal.
- Listas das abas não adicionam um rodapé artificial de 104 dp: o espaço da navegação inferior já é fornecido pelo `Scaffold`.
- Detalhes, perfil, introdução e autenticação permitem rolagem quando a altura disponível diminui; a prévia de detalhes reduz proporcionalmente em telas compactas.
- O perfil usa uma lista rolável, sem botão preso por `Spacer(weight)` fora da área visível.
- Textos repetidos sobre o tipo de arquivo e explicações redundantes foram removidos. Informações de segurança do backup foram mantidas em formato curto.
- Alvos de toque permanecem com pelo menos 48 dp; botões principais usam 52 dp.
- Referência de validação compacta: 360 × 640 dp com escala de fonte 1,3. Essa validação visual em dispositivo/emulador ainda precisa ser executada; a build não substitui esse teste.
