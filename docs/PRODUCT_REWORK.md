# CustomBootAPP v2 — direção de produto e rework

## Fonte de verdade

O aplicativo Kotlin/Jetpack Compose atual é o produto. O protótipo HTML anterior foi arquivado e não deve ser usado como blueprint, requisito de fidelidade ou limite para mudanças de UX.

O rework deve melhorar a experiência real de quem importa uma mídia, entende o resultado, gera o MRC, escolhe um arquivo do Theme Manager e aplica a substituição com segurança.

## Direção visual

- Dark-first, com tema claro equivalente e contraste independente.
- Identidade de estúdio criativo: laranja quente como ação primária, lavanda para apoio e menta para sucesso.
- Tipografia Fredoka apenas em títulos de destaque; corpo, metadados e controles usam a tipografia padrão do sistema.
- Superfícies em camadas com bordas semânticas, cantos consistentes e espaçamento de 4/8 dp.
- Gradientes são permitidos em heróis e áreas de foco; não devem competir com conteúdo ou reduzir contraste.
- Ícones vetoriais consistentes, sem emojis como controles.
- Conteúdo principal em primeiro plano; detalhes técnicos aparecem perto da etapa em que são necessários.

## Navegação e arquitetura de experiência

1. **Início:** explicar rapidamente o propósito, levar diretamente à criação e apresentar exemplos que possam ser explorados.
2. **Criar:** fluxo guiado com seleção, análise, geração e aplicação. Cada etapa informa o que está acontecendo, o que falta e como recuperar de uma falha.
3. **Projetos:** reunir exemplos salvos e o último MRC criado, com estados vazios úteis.
4. **Ajustes:** agrupar tema, redução de movimento, conta, ajuda e regras de conversão.
5. **Perfil:** manter avatar, dados locais e saída da conta fora da navegação principal, mas acessíveis pelo topo.

## Motion design

- Compose Animation para transições de estado e navegação, com springs curtas e interrompíveis.
- Lottie já está no APK e deve ser reutilizada para análise/conclusão; não adicionar outra runtime sem caso de uso concreto.
- Rubber-banding deve acompanhar o gesto com resistência, funcionar nas bordas superior e inferior e retornar com spring ao soltar.
- Skeleton/shimmer só aparece enquanto a informação está realmente carregando.
- Votos e salvar atualizam imediatamente; se forem conectados a persistência remota futuramente, implementar rollback em falha.
- Shared-element real só deve ser adicionado quando a origem e o destino visual existirem no fluxo; não simular continuidade espacial com animação decorativa.
- Bottom sheets devem ter snap points, gesto previsível, scrim legível e fechamento acessível.
- Respeitar Reduzir movimento em todos os componentes animados.

## Regras de interação e acessibilidade

- Alvos interativos de pelo menos 48 dp, com rótulos semânticos em controles sem texto.
- Estados disabled, loading, success e error precisam de texto/semântica, não apenas cor.
- Campos com rótulos persistentes, tipo de teclado adequado e erros próximos ao campo.
- Não chamar perfil demonstrativo de login Google; OAuth real só quando implementado.
- Respeitar insets do sistema, teclado, rotação, telas compactas e escala de fonte.
- Navegação previsível e preservação do estado de rolagem ao trocar de aba.
- Reduzir animação quando a preferência do usuário estiver ativa.

## Plano técnico

### Fase A — estabilidade
- Corrigir todos os erros de compilação.
- Fazer build debug e testes unitários passarem no CI.
- Adicionar testes para validação ZIP/MRC, limites de GIF, cancelamento e restauração de backup.
- Remover telas e estados legados não utilizados.

### Fase B — experiência
- Concluir o rework de Início, Criar, Projetos, Ajustes, Perfil e autenticação.
- Extrair a integração Shizuku da composição raiz para um ViewModel/serviço dedicado.
- Consolidar componentes reutilizáveis e tokens semânticos.
- Testar retrato, paisagem, telas compactas e escala de fonte ampliada.

### Fase C — motion e robustez
- Refinar rubber-banding, transições de navegação e microinterações.
- Avaliar shared transitions e bottom sheets somente onde melhorarem o fluxo.
- Testar consumo de memória e ciclo de vida dos players.
- Validar instalação e restauração com um MRC real no Xiaomi alvo.

## Estado desta revisão

Já foram iniciados o novo sistema de cores/tipografia, o hero de Início, cartões de mídia, a biblioteca de Projetos, Ajustes agrupados, Perfil e autenticação local. A compilação ainda precisa ser confirmada no CI para o commit final; não declarar o rework concluído até essa validação.
