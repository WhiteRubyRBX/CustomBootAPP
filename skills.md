# CustomBootAPP — Design & Engineering Skills

> **Documento normativo de referência para agentes de IA, designers e desenvolvedores que trabalham no CustomBootAPP.**
>
> Repositório principal: https://github.com/WhiteRubyRBX/CustomBootAPP  
> Repositório de referência técnica (não é o app): https://github.com/WhiteRubyRBX/BootAnimation

## 1. Instrução obrigatória para agentes de IA

Em **toda conversa, sessão ou tarefa** relacionada ao CustomBootAPP:

1. Antes de propor design, arquitetura de interface, componentes, animações ou código visual, consulte a versão mais recente deste arquivo no repositório principal.
2. Leia as referências relevantes listadas neste documento. Não presuma que uma referência foi lida apenas porque seu nome aparece aqui.
3. Para decisões importantes, consulte a documentação oficial e atualizada da tecnologia envolvida. Este arquivo é um índice e um conjunto de critérios, não substitui documentação técnica atual.
4. Faça pesquisa aprofundada proporcional à complexidade. Compare alternativas, compatibilidade Android, acessibilidade, desempenho, manutenção e licenças.
5. Diferencie claramente:
   - **Fato verificado:** confirmado em documentação, código ou teste.
   - **Recomendação:** decisão sugerida com justificativa.
   - **Hipótese:** possibilidade ainda não comprovada.
   - **Pendente:** material inacessível, link ambíguo ou análise incompleta.
6. Não invente funcionalidades, APIs, versões, benchmarks, licenças ou conteúdo de sites que não foram efetivamente consultados.
7. Ao usar uma biblioteca web/React/CSS como referência para o app Android, extraia o princípio visual ou comportamental e implemente uma solução nativa adequada. Não adicione uma dependência web ao APK sem justificativa explícita.
8. Preserve a identidade e as decisões já aprovadas no projeto. Não substitua escolhas anteriores silenciosamente.
9. Antes de implementar, apresente a justificativa técnica para dependências novas, especialmente bibliotecas de animação, UI e acesso a arquivos.
10. Ao terminar uma tarefa relevante, registre decisões, limitações e novas descobertas na documentação apropriada do repositório.

### Limite importante sobre conversas

Este arquivo instrui agentes que tenham acesso ao repositório, mas não consegue obrigar automaticamente qualquer IA ou conversa futura a lê-lo. O usuário ou a ferramenta/agente precisa disponibilizar o repositório. Quando houver acesso ao GitHub, buscar a versão atual de `skills.md` no branch padrão antes de iniciar o trabalho.

## 2. Contexto e escopo do produto

O CustomBootAPP é um aplicativo Android destinado a personalizar boot animations em dispositivos Xiaomi, incluindo HyperOS e aparelhos Redmi compatíveis.

- **Repositório principal do aplicativo:** https://github.com/WhiteRubyRBX/CustomBootAPP
- **Repositório auxiliar de referência técnica:** https://github.com/WhiteRubyRBX/BootAnimation
- O repositório auxiliar contém material de estudo sobre arquivos MRC, extração, inspeção, reconstrução e validação. Ele não é o repositório principal do APK.
- O fluxo pretendido pelo projeto envolve trabalhar com arquivos de animação associados ao Xiaomi Theme Manager. O mecanismo exato de acesso e substituição deve ser verificado em dispositivos e versões reais.
- Não presumir que o método funciona em todos os Xiaomi/Redmi/HyperOS ou versões Android.
- Não afirmar que a operação é isenta de risco sem testes, backup, validação e mecanismo de recuperação.
- Não presumir que root é necessário nem que é dispensável: investigar e documentar o mecanismo real utilizado.
- A segurança do arquivo original, integridade do pacote, compatibilidade e recuperação são requisitos centrais.

## 3. Princípios obrigatórios de design

### 3.1 Clareza e hierarquia

- Priorizar a tarefa principal: descobrir, visualizar, importar, validar e aplicar uma boot animation.
- Distinguir claramente conteúdo, ações primárias, ações secundárias, estado e feedback.
- Evitar telas congestionadas, decoração sem função e excesso de cartões.
- Usar divulgação progressiva: detalhes técnicos avançados aparecem quando necessários, sem esconder informações críticas.
- Não depender apenas de cor para comunicar estado; combinar texto, ícone e semântica.

### 3.2 Consistência e sistema de design

- Definir tokens centralizados para cor, tipografia, espaçamento, raios, elevação, dimensões e movimento.
- Reutilizar componentes e padrões; evitar valores arbitrários repetidos.
- Manter consistência entre estados vazios, carregamento, sucesso, erro, permissões e operações em andamento.
- Aplicar ajustes ópticos quando o alinhamento matemático não produzir equilíbrio visual.
- Não misturar sistemas visuais incompatíveis sem uma decisão deliberada.

### 3.3 Android e adaptação

- Priorizar uma experiência Android nativa.
- Material Design 3 é a referência estrutural inicial, não uma obrigação de copiar cada componente.
- Considerar diferentes densidades, tamanhos de tela, orientação, barras do sistema, recortes e áreas seguras.
- Adaptar layouts a telas compactas, médias e expandidas.
- Usar unidades apropriadas ao Android (dp, sp) e respeitar escala de fonte.
- Garantir navegação previsível, alvos de toque confortáveis e comportamento coerente com Android.

### 3.4 Acessibilidade

- Respeitar configurações de tamanho de fonte e contraste.
- Fornecer rótulos semânticos para leitores de tela.
- Não comunicar estados apenas por cor ou animação.
- Manter alvos de toque adequados.
- Respeitar a preferência de redução de movimento quando aplicável.
- Evitar flashes, movimentos excessivos e efeitos que prejudiquem a compreensão.

### 3.5 Motion design

- Movimento deve explicar relações, orientar atenção ou fornecer feedback; nunca existir apenas para enfeitar.
- Usar duração e easing consistentes.
- Preferir transições curtas para feedback e mais longas apenas quando a mudança de contexto justificar.
- Evitar animações concorrentes e sequências longas que atrasem tarefas.
- Garantir que operações reais não sejam simuladas por animações falsas.
- Para tarefas demoradas, apresentar progresso verdadeiro quando disponível, estado atual e possibilidade de recuperação.
- Testar fluidez em aparelhos Xiaomi de diferentes categorias.

### 3.5.1 Implementação de movimento no aplicativo

O aplicativo Kotlin/Jetpack Compose atual é a única fonte de verdade para o produto. Protótipos HTML anteriores e documentos de referência visual foram arquivados: não devem limitar nem ditar o rework. A direção atual é um estúdio criativo Android, dark-first, acolhedor e expressivo, com hierarquia clara, superfícies bem definidas e acentos laranja, lavanda e menta. Gradientes podem ser usados em áreas de destaque com contraste verificado, sem transformar cada cartão em decoração.

- Rolagem vertical usa `rubberBandOverscroll` em `ui/RubberBandScroll.kt`: rubber-banding amortecido nas bordas superior e inferior, resistência durante o gesto e retorno com spring ao soltar. O efeito respeita a opção Reduzir movimento.
- Lottie (Airbnb) é usado para feedback de análise e conclusão; reutilizar a dependência existente antes de adicionar outra biblioteca.
- Compose Spring anima seleção da navegação, votos, salvar e mudanças de etapa. Transições devem ser interrompíveis e não bloquear interação.
- Skeleton/shimmer é reservado para dados que realmente estão carregando; falhas de análise devem trocar o placeholder por uma mensagem estática, nunca deixar brilho infinito.
- Estados de visibilidade de vídeo devem evitar atualizações de estado por pixel quando a lógica só precisa saber se o item está visível.

### 3.6 Superfícies, transparência e efeitos

- Glass, blur, gradientes, sombras e efeitos de profundidade são recursos opcionais, não objetivos por si só.
- Garantir legibilidade e contraste sobre superfícies translúcidas.
- Evitar blur caro ou excessivo em dispositivos modestos.
- Não imitar Liquid Glass ou outro material sem avaliar desempenho, contraste e consistência com o Android.
- Preferir efeitos nativos e progressivos, com alternativa visual quando o hardware não suportar determinado efeito.

## 4. Princípios de engenharia de interface

1. Separar UI, estado, domínio, persistência e operações de arquivo.
2. Componentes visuais devem ser reutilizáveis, previsíveis e testáveis.
3. Modelar explicitamente estados como idle, loading, success, error, permission-required e recovery-required.
4. Não bloquear a thread principal com leitura, escrita, ZIP, decodificação de imagens ou validação.
5. Tratar cancelamento, exceções, falta de espaço e interrupção do processo.
6. Validar entrada não confiável antes de extrair ou processar arquivos.
7. Prevenir ZIP Slip/path traversal, entradas duplicadas, arquivos inesperados, tamanhos excessivos e bombas de descompressão.
8. Preservar o original antes de qualquer operação destrutiva.
9. Usar escrita temporária e substituição controlada quando o mecanismo permitir.
10. Calcular hashes e validar o resultado antes de declarar sucesso.
11. Não declarar uma operação concluída só porque a chamada de escrita retornou sem exceção.
12. Registrar logs úteis sem expor dados privados ou caminhos sensíveis desnecessariamente.
13. Testar em versões e dispositivos reais; emulador não substitui validação Xiaomi.
14. Não adicionar dependências sem avaliar manutenção, tamanho, licença, compatibilidade e alternativas nativas.

## 5. Armazenamento e compatibilidade Android/Xiaomi

O caminho de arquivos pretendido pelo projeto pode envolver diretórios específicos do Theme Manager, por exemplo dentro de:

`Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation/`

Esse caminho é um detalhe de implementação observado, não uma garantia universal.

Antes de escolher uma estratégia de acesso:

- Consultar a documentação Android atual sobre scoped storage, Storage Access Framework e permissões.
- Verificar a versão Android, versão HyperOS/MIUI, pacote e implementação do Theme Manager no dispositivo.
- Testar leitura e escrita separadamente.
- Não presumir que `MANAGE_EXTERNAL_STORAGE`, permissões comuns ou SAF concedem acesso a diretórios privados de outro app.
- Não usar root, Shizuku, ADB ou APIs ocultas sem decisão explícita de produto e análise de segurança.
- Explicar limitações por versão e fornecer mensagens acionáveis.
- Criar backup verificável e mecanismo de restauração.
- Nunca sobrescrever o único original conhecido.
- Não executar aplicação da animação sem confirmação clara do usuário e validação final.

Documentação oficial inicial:
- Android Data and file storage: https://developer.android.com/training/data-storage
- Scoped storage (AOSP): https://source.android.com/docs/core/storage/scoped
- Android 11 storage updates: https://developer.android.com/about/versions/11/privacy/storage

## 6. Referências de Design Systems e layout

Estas referências orientam estrutura, hierarquia, grid, responsividade, espaçamento e adaptação. Consultar as páginas e suas subpáginas relevantes antes de decisões de design.

### Apple Human Interface Guidelines
https://developer.apple.com/design/human-interface-guidelines/layout

Usar para estudar:
- Hierarquia, agrupamento, alinhamento e composição.
- Áreas seguras e adaptação.
- Separação entre conteúdo e controles.
- Progressive disclosure e clareza.
- Princípios de materiais e superfícies, quando relevantes.

Não copiar padrões específicos do iOS sem adaptação Android.

### Material Design 3 — Canonical Layout Examples
https://m3.material.io/foundations/layout/canonical-examples/overview

Usar para estudar:
- Layouts canônicos Android.
- Navegação e organização de conteúdo.
- Adaptação a diferentes larguras.
- Estruturas compactas, médias e expandidas.
- Componentes e padrões Material 3.

### Microsoft Fluent 2 — Layout
https://fluent2.microsoft.design/layout

Usar para estudar:
- Grid, alinhamento e proximidade.
- Layout responsivo e adaptativo.
- Reflow, resize, reposition e show/hide.
- Reorganização de conteúdo conforme espaço disponível.

### IBM Carbon — Spacing
https://www.carbondesignsystem.com/building-blocks/foundations/spacing/overview

Usar para estudar:
- Escalas e tokens de espaçamento.
- Ritmo consistente entre componentes.
- Relação entre espaçamento e hierarquia.

### Atlassian Design System — Spacing
https://atlassian.design/foundations/spacing

Usar para estudar:
- Unidade-base e escala.
- Espaçamento interno e externo.
- Agrupamento e ajuste óptico.

### Ant Design — Layout
https://ant.design/docs/spec/layout

Usar para estudar:
- Grid, proporção e distribuição.
- Adaptação e estrutura de layout.
- Sistemas de colunas e alinhamento.

A grade web de 24 colunas não deve ser transplantada literalmente para telas Android compactas.

## 7. Referências de componentes, microinterações e inspiração

### uiverse Galaxy
https://github.com/uiverse-io/galaxy

Investigar componentes e efeitos visuais. Extrair ideias e reimplementar nativamente quando fizer sentido.

### Interior
https://github.com/ddoemonn/interior

Investigar microinterações e comportamento de componentes. Verificar o conteúdo atual do repositório antes de adotar exemplos.

### SmoothUI
https://github.com/educlopez/smoothui

Referência React para componentes e transições suaves. Usar como inspiração de comportamento, não como dependência Android automática.

### React Awesome Button
https://github.com/rcaferati/react-awesome-button

Estudar estados de botão, feedback, progresso e transições. Adaptar o modelo de estados para operações reais do app.

### React Rewards
https://github.com/thedevelobear/react-rewards

Estudar feedback positivo e partículas. Usar efeitos de conclusão com parcimônia e sem atrapalhar tarefas.

### Codrops MagneticButtons
https://github.com/codrops/MagneticButtons

Estudar interação magnética e resposta ao ponteiro. Baixa prioridade em interfaces exclusivamente touch.

### Hover.css
https://github.com/IanLunn/Hover

Estudar transformações e efeitos de interação CSS. Adaptar somente padrões que façam sentido em toque e acessibilidade.

### Animation Handbook
https://github.com/matinmonshizadeh/animation-handbook

Referência de técnicas de animação, easing, transições e composição. Avaliar cada exemplo, acessibilidade, suporte a toque e redução de movimento.

### AffectUI — site
https://www.affectui.com/

Explorar componentes, blocos, telas, padrões e motion. Verificar licença e disponibilidade de cada item antes de reutilizar.

### Kobra Systems
https://kobra.systems/#free

Explorar componentes e padrões de navegação, inputs, toast, slider, switch, galeria e interações. Verificar implementação e licença de cada recurso.

### AffectUI — GitHub
https://github.com/flohoeller/affectui

Inspecionar código-fonte, estrutura dos componentes, licença, dependências e estado de manutenção. Não assumir equivalência entre site e repositório sem verificar.

## 8. Skills e diretrizes para agentes de design/engenharia

### UI/UX Pro Max
https://github.com/nextlevelbuilder/ui-ux-pro-max-skill

Usar em tarefas de criação, revisão ou reformulação de interfaces. O projeto é Android nativo com Kotlin e Jetpack Compose; consultar a skill principal, as regras mobile em `.claude/skills/ui-ux-pro-max/references/pro-rules.md`, o `quick-reference.md` (prioridades 1–3) e os dados específicos de `jetpack-compose` e `app-interface`.

- Priorizar acessibilidade, gestos e alvos de toque antes de efeitos visuais.
- Usar movimento contextual, interruptível e compatível com Reduzir movimento.
- Adaptar princípios de bibliotecas web/React para Compose; não adicionar dependências web ao APK.
- A skill é uma fonte de recomendações, não substitui as referências aprovadas do CustomBootAPP nem autoriza alterar silenciosamente decisões visuais existentes.


Estas fontes devem ser lidas como instruções de trabalho e critérios de revisão, não apenas como galerias.

### Remotion Skills
https://github.com/remotion-dev/skills

Estudar skills, instruções e padrões de composição/produção de animações. Separar o que é específico de vídeo/Remotion do que é aplicável à UI Android.

### Motion
https://github.com/motiondivision/motion

Estudar princípios e implementações de springs, gestos, timelines, transições de layout e animações vinculadas a estado. A biblioteca é voltada a JavaScript; não presumir uso direto no APK.

### Emil Kowalski — Skills
https://github.com/emilkowalski/skills

Consultar instruções de design engineering, microinterações, motion e qualidade de interface. Confirmar o conteúdo atual e as skills individuais disponíveis.

### 300 Free Resource Websites
https://github.com/Moh4696/300-free-resource-websites

Usar como diretório de descoberta. Avaliar individualmente cada recurso encontrado; presença na lista não significa qualidade, segurança ou licença compatível.

### ThinkUI
https://thinkui.xyz/

Investigar referências de UI e recursos de pesquisa assistida. Confirmar disponibilidade, funcionamento e termos atuais.

### Animatix
https://animatix.dev/

Link fornecido pelo usuário. **Análise pendente:** acessar e verificar o produto, conteúdo, licença e utilidade real antes de recomendá-lo.

### Taste Skill — autor/perfil fornecido
https://github.com/Leonxlnx

O link aponta para o perfil/autor, não identifica inequivocamente um repositório específico. Localizar a skill correta antes de analisá-la ou utilizá-la.

### Emil Design Engineering — perfil
https://github.com/emilkowalski

Perfil de autor. Para uso, localizar o repositório/skill exato e consultar seu conteúdo atual.

### UI Skills
https://github.com/ui-skills

Verificar a organização e os repositórios atuais. Não presumir que o endereço corresponde a um único pacote ou conjunto de instruções.

### Vercel Web Design Guidelines — link abreviado original
https://github.com/vercel-labs/ag…

O link original enviado estava truncado. Um possível destino é https://github.com/vercel-labs/agent-skills, mas isso **não está confirmado**. Não tratar o candidato como substituto definitivo sem confirmação.

### Impeccable
https://impeccable.style/

Estudar critérios e vocabulário para revisão de interfaces, hierarquia, tipografia, espaçamento, composição e redução de resultados genéricos.

### Outclass
https://outclass.design/

Explorar como referência de ideação e composição visual. Verificar recursos atuais, exportação, licença e compatibilidade com o fluxo de trabalho.

### shadcn/ui
https://ui.shadcn.com/

Estudar arquitetura de componentes, composição, acessibilidade, variantes e controle do código. Implementação web; transportar conceitos, não dependências, para Compose.

### 21st.dev
https://21st.dev/

Usar para descobrir padrões e componentes. Avaliar origem, código, licença e qualidade antes de reutilização.

### Motion Primitives
https://motion-primitives.com/

Estudar padrões de motion e componentes. Verificar implementação, dependências e licença.

### Aceternity UI
https://ui.aceternity.com/

Explorar superfícies, efeitos, cards, fundos e componentes animados. Evitar efeitos sem propósito e validar desempenho.

### Magic UI
https://magicui.design/

Estudar gradientes, efeitos, animações de texto, bordas e microinterações. Priorizar legibilidade e desempenho.

### Origin UI
https://originui.com/

Link fornecido para a biblioteca; verificar redirecionamentos e nome atual do projeto. Estudar componentes, acessibilidade e organização.

### Hallmark
https://github.com/Nutlope/hallmark

Estudar critérios para evitar interfaces genéricas e melhorar decisões de design geradas por agentes. Verificar instruções e licença no repositório.

### Stageshow — link/autor fornecido
https://github.com/benjitaylor/sk…

Link original truncado. Identificar o repositório exato antes de analisar ou usar.

### Interface Design — autor/perfil fornecido
https://github.com/jakubkrehel

O link aponta para o perfil, não identifica inequivocamente um repositório. Localizar o projeto exato antes de analisá-lo.

### Jakub Krehel Skills — perfil
https://github.com/jakubkrehel

Mesmo perfil informado para Interface Design. Não duplicar como uma skill confirmada até localizar o repositório correto.

### React Bits
https://reactbits.dev/

Estudar componentes, animações de texto, fundos, efeitos e microinterações. Implementar nativamente apenas os padrões úteis.

### NextUI / HeroUI
https://nextui.org/

Verificar o destino e nome atual do projeto. Estudar componentes, acessibilidade, estados e padrões mobile. Não confundir React Native com Android nativo.

## 9. Ferramentas e motores de animação/gráficos

### Motion
https://github.com/motiondivision/motion

Motor JavaScript para motion, gestos, springs e transições. Referência conceitual; não é motor nativo Android.

### Lottie Web
https://github.com/airbnb/lottie-web

Estudar formato, pipeline e ecossistema Lottie. Para Android, avaliar a implementação Android oficial/compatível, e não incluir Lottie Web no APK.

### Anime.js
https://github.com/juliangarnier/anime

Estudar timelines, easing, sequenciamento e interpolação em JavaScript.

### Motion Canvas
https://github.com/motion-canvas/motion-canvas

Ferramenta TypeScript para animações programáticas e vídeos. Potencial uso em demonstrações e materiais de apresentação, não como UI Android.

### Manim Community
https://github.com/ManimCommunity/manim

Framework Python para animações matemáticas. Baixa prioridade para o produto; útil apenas para explicações ou material técnico.

### Two.js
https://github.com/jonobr1/two.js

Estudar gráficos vetoriais 2D, formas e composição.

### Konva
https://github.com/konvajs/konva

Estudar scene graph, canvas, eventos, transformação e interação. Pode informar um futuro editor visual, mas é web.

### CreateJS TweenJS
https://github.com/CreateJS/TweenJS

Estudar interpolação, easing e sequenciamento.

### Lume
https://github.com/lume/lume

Explorar gráficos e experiências 3D. Baixa prioridade para o escopo inicial.

### gifenc
https://github.com/mattdesl/gifenc

Codificador GIF JavaScript. Considerar apenas se exportação GIF for requisito real.

### Shifty
https://github.com/jeremyckahn/shifty

Estudar tweening, interpolação e controle temporal.

### Ola
https://github.com/franciscop/ola

Estudar interpolação numérica suave para valores e indicadores.

## 10. Inspiração e catálogos

### Inspora
https://www.inspora.design/

Referência de inspiração em product design, motion, branding, ilustração e 3D. Usar para pesquisa visual, não copiar interfaces sem análise.

### 300 Free Resource Websites
https://github.com/Moh4696/300-free-resource-websites

Catálogo de descoberta de recursos. Verificar individualmente a qualidade, licença e segurança de cada recurso.

## 11. Critérios para avaliar qualquer referência

Antes de incorporar uma ideia, componente, skill ou biblioteca, responder:

1. Qual problema concreto do CustomBootAPP isso resolve?
2. A fonte é oficial, mantida e acessível?
3. Qual é a licença? Permite uso, modificação e redistribuição no nosso contexto?
4. É compatível com Kotlin/Android/Jetpack Compose ou exige adaptação?
5. Qual o impacto no tamanho do APK, memória, CPU, GPU e bateria?
6. Funciona em dispositivos Xiaomi de entrada e intermediários?
7. É acessível e respeita redução de movimento?
8. Tem dependências transitivas, riscos ou permissões desnecessárias?
9. Existe uma solução nativa mais simples?
10. Como testar e validar o resultado?

Não adicionar uma dependência apenas porque uma demonstração é visualmente atraente.

## 12. Diretrizes para pesquisa aprofundada

Para cada tópico importante:

- Começar pela documentação oficial.
- Inspecionar README, documentação, exemplos, código e issues relevantes do projeto de referência.
- Verificar data de atualização, releases, compatibilidade, licença e atividade de manutenção.
- Quando a referência for uma skill, ler o arquivo de instruções completo e seus arquivos auxiliares relevantes.
- Quando for um componente, estudar implementação, estados, responsividade e acessibilidade.
- Quando for uma biblioteca, comparar com alternativas nativas Android.
- Registrar links diretos para páginas, arquivos ou trechos relevantes.
- Não declarar análise completa se apenas a página inicial ou README foi consultado.

## 13. Processo de design recomendado

1. Definir o objetivo e a tarefa principal de cada tela.
2. Desenhar a hierarquia de conteúdo e ações.
3. Consultar os Design Systems relevantes.
4. Pesquisar componentes e referências de interação.
5. Definir tokens de design.
6. Criar estados: inicial, vazio, carregando, sucesso, erro, sem permissão e recuperação.
7. Projetar layouts compactos e expandidos.
8. Definir motion e feedback.
9. Revisar acessibilidade e desempenho.
10. Implementar componentes reutilizáveis.
11. Testar em dispositivos reais e diferentes configurações.
12. Atualizar documentação e este arquivo quando as diretrizes mudarem.

## 14. Direção técnica inicial (proposta, não decisão imutável)

A base sugerida para o produto é Android nativo com Kotlin e Jetpack Compose, usando Material 3 como estrutura inicial. A escolha final de bibliotecas deve ocorrer após análise de requisitos, app Kotlin atual e compatibilidade.

Possíveis áreas:
- Interface e navegação.
- Biblioteca de animações.
- Importação e seleção de arquivos.
- Parser/inspector do formato.
- Validação e reconstrução.
- Integração com o fluxo Xiaomi Theme Manager.
- Backup e recuperação.
- Preferências e compatibilidade.
- Testes unitários, instrumentados e em dispositivos reais.

Não criar essas camadas prematuramente se os requisitos ainda não estiverem claros.

## 15. Registro de análise e pendências

Os links abaixo foram fornecidos pelo usuário e devem permanecer neste documento. Alguns são perfis, links abreviados ou destinos que podem mudar; devem ser verificados antes de qualquer uso.

Pendências explícitas:
- Confirmar o destino completo de Vercel Web Design Guidelines (`github.com/vercel-labs/ag…`).
- Identificar o repositório exato de Stageshow (`github.com/benjitaylor/sk…`).
- Identificar a skill/repositório exato de Taste Skill (`github.com/Leonxlnx`).
- Identificar o repositório exato de Interface Design e Jakub Krehel Skills (`github.com/jakubkrehel`).
- Verificar os projetos atuais da organização UI Skills (`github.com/ui-skills`).
- Verificar o conteúdo atual de Animatix.
- Verificar redirecionamentos e estado atual de Origin UI e NextUI.

### Regra final

O objetivo não é copiar sites nem acumular bibliotecas. O objetivo é construir um aplicativo Android Xiaomi-focused com identidade própria, excelente usabilidade, motion intencional, acessibilidade, desempenho e operações de arquivo seguras e verificáveis.
