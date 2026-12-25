# CustomBootAPP

Aplicativo Android offline. Não possui servidor, banco remoto, contas, perfis, login Google, comunidade online ou painel administrativo. Os termos de uso são aceitos localmente no aparelho.


Aplicativo Android nativo para converter vídeos e GIFs em arquivos MRC organizados para o fluxo Xiaomi Theme Manager.

## Primeira versão 0.1.0
- Importação via Storage Access Framework.
- Análise de duração, dimensões e FPS estimado.
- FPS de saída limitado a 30.
- PNG reprocessado sem perdas visuais.
- ZIP MRC com desc.txt e pastas part0, part1… com até 52 PNGs cada.
- Validação estrutural antes da exportação.
- Compartilhamento do arquivo gerado.

## Regras
- GIFs importados têm limite de 32 MB para evitar consumo excessivo de memória durante a análise.
- Duração máxima aceita nesta primeira versão: 15 segundos.
- Cabeçalho de desc.txt: largura, altura e FPS.
- Uma linha c 1 0 partN para cada pasta.
- Máximo de 52 imagens por pasta, regra interna do CustomBootAPP.
- FPS abaixo de 30 preservado na granularidade inteira do descritor; acima de 30 limitado a 30.
- Numeração dos quadros contínua entre pastas.
- Contêiner ZIP com extensão MRC.

## Limitações conhecidas
- FPS de vídeo estimado pela contagem de amostras dividida pela duração. Em taxa variável, é aproximação e não preserva timestamps exatos.
- MediaMetadataRetriever busca o quadro mais próximo do timestamp; mídias VFR podem repetir ou omitir quadros.
- Reprocessar PNG é sem perdas, mas não garante arquivo menor em todos os casos. Não há quantização com perdas.
- GIF usa Movie e taxa média derivada dos delays; GIFs com delays variáveis podem não preservar perfeitamente a cadência original.
- Não aplica o arquivo no Theme Manager nem acessa diretórios privados de outros apps.
- Compatibilidade do MRC reconstruído depende de teste real no Theme Manager.
- Loop até o boot estar pronto não foi implementado porque sua semântica ainda precisa ser comprovada.
