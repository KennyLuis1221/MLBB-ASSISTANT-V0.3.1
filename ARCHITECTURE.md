# Arquitetura e auditoria da V0.16

Referência `a554185ea74461edc3c97d52f07f31e22f0f08f7` da branch `development-v023`. O repositório preserva o ZIP de origem e aplica revisões pela ordem do workflow. A auditoria verificou o resultado materializado do Android e do backend, inclusive mudanças que sobrescrevem versões anteriores.

## Fluxo atual

`MediaProjection → VirtualDisplay → ImageReader RGBA → OfflineTextAnalyzer → observações temporais → Strategy13 → painel`

A rotina de captura descarta quadros da superfície anterior quando a dimensão muda. A apresentação de resultado usa a geração da captura para filtrar retornos de operações preexistentes. Android 14+ fornece mudanças na geometria através do callback da projeção. Nas versões anteriores, o serviço observa mudanças na tela padrão. A captura depende da autorização Android, da permissão de sobreposição e do acesso de uso que indique o jogo em foco. O serviço preserva o mesmo VirtualDisplay até encerrar a sessão.

ML Kit lê texto latino localmente. O detector usa descritores visuais de retratos e equipamentos com corte central, contraste, distância e margem. O placar é buscado por geometria calibrada ou por hipóteses proporcionais à tela. Candidatos repetidos na mesma linha e no mesmo slot ganham confirmação temporal. A posição do herói próprio associa os lados. O destaque visual é uma hipótese. A escolha manual só confirma o lado quando o herói aparece entre as observações repetidas. Slots sem classificação permanecem desconhecidos.

O motor `Strategy13` usa a observação disponível e o catálogo versionado. Ouro total do placar e saldo calibrado da loja são campos diferentes. A edição IA usa as mesmas regras e acrescenta uma consulta HTTPS em executor separado quando existe placar recente, o herói próprio está no lado aliado e há ao menos um inimigo. O backend valida os nomes e candidatos antes de chamar Gemini e valida a resposta antes de devolver um complemento. O painel mantém a análise Base utilizável durante falhas de rede e de provedor.

## Causas verificadas no código anterior

| Causa | Consequência | Correção |
| --- | --- | --- |
| O serviço escolhia análise local **ou** remota pela disponibilidade de URL. Intervalo com URL de 60 s para uma janela temporal de 20 s | Uma falha remota disparava OCR local tarde demais para confirmar os quadros. O modo online substituía o resultado local | Mesmo fluxo local em ambas as edições e consulta assíncrona opcional |
| O detector de retratos dependia de rótulos do placar ou de contagem de números extraídos pelo OCR | Um placar visível com texto reduzido podia nunca chegar ao detector | Classificação visual independente de rótulos, com suporte geométrico e repetição |
| Uma exceção ou espera do OCR interrompia a análise do quadro | Resultado sem retratos e builds | Espera local limitada para OCR. O detector visual ainda pode executar |
| Geometria calibrada inconclusiva bloqueava a busca em outras geometrias | Uma calibração incompatível ou mal posicionada podia suprimir todos os resultados | Busca alternativa, com diagnóstico da geometria usada |
| O modo replay processava o mesmo print duas vezes | Um arquivo repetido podia ser apresentado como confirmação em dois quadros | O fluxo aceita até dois prints distintos e mostra cada leitura |
| Redimensionamento dependia somente do callback novo e o bitmap intermediário era copiado com padding e recomprimido para JPEG | Orientações mais antigas sem atualização e perda potencial de detalhes | Observação da rotação nas APIs antigas, conversão considerando o stride de cada linha e bitmap direto para análise local |

As causas acima foram identificadas no código. A contribuição de cada uma para a falha relatada no aparelho permanece sem reprodução.

## Fluxo recuperado na 0.18

`ProjectionService` agenda a análise local em batidas de 1.000 ms e adquire o quadro mais recente. O serviço verifica a integridade e o foco do jogo. O replay entrega bitmaps e timestamps ao mesmo `OfflineTextAnalyzer`. Nenhum quadro do replay é enviado à edição IA.

`ScreenEvidence` classifica telas por sinais de OCR. `DetailedMatcher` combina cabeçalhos, alinhamento das linhas, âncoras e perfis de regiões. Retratos e equipamentos são lidos separadamente. `SlotObservation` descreve cada leitura com estado, origem, confiança heurística e instante. A calibração de slot vazio exige uma amostra positiva.

`MatchTracker` associa linhas dentro da sessão pelo lado, posição e sinais confirmados. As observações passam por confirmação temporal e expiração por campo. A revisão do estado, os IDs das linhas e os tempos acompanham o placar consolidado. O relógio avança a partir de uma leitura recente confirmada e sinaliza estimativa. O HUD oferece relógio quando observável. Seleção, carregamento, morte e resultado têm classificação contextual. Loja calibrada oferece saldo. A composição e o inventário detalhado dependem da abertura do placar.

`Strategy13` recebe o estado consolidado e chama a simulação de receitas, que verifica espaço, consumo de componentes e orçamento. O motor local alimenta ambas as edições. Na edição IA, `CloudEvidence` limita os candidatos e evidencia apenas o estado recente. O backend permite que o provedor escolha um item e cite IDs de evidências. O servidor e o cliente montam a mensagem a partir dos fatos validados.

O painel mantém a vista compacta e a expandida. O diagnóstico registra recepção, descarte, integridade, tentativas de análise, validade dos campos e entrega ao painel separadamente.

## Ajustes em 7f50bd8

O aplicador 0.18 integra contract.patch ao backend antes do ramo exclusivo de Android. operational.patch, evidence.patch e minimize.patch são aplicados depois dos patches históricos e antes da cópia dos arquivos Kotlin adicionais. Os testes usam a árvore resultante. A projeção mantém a geração de captura e a análise lê o mesmo bitmap para OCR e descritores. A fase anterior deixa de impedir a avaliação de um quadro sem texto. A identidade divergente fica em espera por até cinco segundos sem atualizar o inventário antigo. Uma divergência repetida abre uma nova linha, ainda sujeita à confirmação temporal normal. Essa proteção prioriza evitar mistura entre jogadores e pode atrasar uma nova confirmação.

O contrato usa apenas candidatos e informações estruturadas. O cache conserva o ouro exato de inimigos porque o backend pode citar esse valor. O ouro aliado permanece em faixas para pequenas oscilações. A janela de diagnóstico limita a 300 os tempos retidos por etapa. A compilação lê as estatísticas de 23/11. A importação opcional atualiza o catálogo por arquivo atômico após validação do esquema. Consulte a [matriz e os limites](OPERACIONAL.md).
