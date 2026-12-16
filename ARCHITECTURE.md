# Atualização 0.21.0

Consulte [a revisão técnica](V021.md) para o grafo coletivo, planejamento por inventário, cache e reconhecimento concorrente. As seções anteriores à revisão descrevem a base herdada.

A Activity coordena páginas e permissões com Views Android. BrandHome monta a página inicial, Library21 controla busca e filtros e PanelSettings persiste preferências. ProjectionService mantém a projeção consentida. OfflineTextAnalyzer interpreta os quadros, MatchTracker separa sessões e OverlayPanel limita a apresentação. O catálogo chega via CatalogStorage e recebe knowledge21.tsv antes da construção dos índices. A versão local e o resumo do catálogo participam da chave da memória. Ainda há responsabilidades de navegação e formulários concentradas em MainActivity.


# Arquitetura local do SME

O código Android está em [android-app](android-app/). A base de 7f50bd8 foi extraída do pacote da branch de validação no commit 8de8df9 e comparada com a árvore que havia passado no CI anterior. O histórico conserva a cadeia de atualizações. O diretório historico/v018 do repositório não é módulo do Gradle, fonte de dados ativa ou etapa de construção. O pacote de fontes desta versão exclui esse diretório.

## Fluxo de dados

| Responsabilidade | Implementação | Fronteira |
|---|---|---|
| Consentimento e captura | MainActivity, ProjectionService, FrameContent, FrameBudget | MediaProjection, visibilidade, foco e geração. Usa a imagem mais recente, fecha Image e recicla o bitmap |
| Reconhecimento local | OfflineTextAnalyzer, DetailedMatcher, BoardCalibration, Fields15, ScreenEvidence, StableLabel | Texto por ML Kit embarcado, escala de volta à imagem original e descritores por posição |
| Memória de partida | MatchTracker, RepeatedField e OfflineTextAnalyzer | Identidade e lado, seis slots independentes, troca de posição, último valor confirmado, origem, histórico limitado e reinício |
| Memória permanente | GameData13, CatalogStorage, ItemReference e StrategicMemory.Knowledge | TSV local validado, mapas por herói, equipamento e par, atributos e interações precalculados por catálogo |
| Composição, ameaça e resposta | StrategicMemory.analyze e grade, Team15, Tactics132 | Sinais simultâneos, prioridade contínua, cobertura aliada e ajuste de utilidade |
| Simulação e elegibilidade | Combat132, Effects16, Patch15, Recipe131, BuildCompare14 | Simulação condicional, custos, alocação por máscara, conflitos e projeção da build |
| Decisão, estabilidade e explicação | Strategy13 e StrategicMemory | Pesos, busca em feixe, confirmação temporal, preferência de continuidade e frases rastreáveis |
| Cache e invalidação | SituationCache, estado anterior em OfflineTextAnalyzer | Leitura local por assinatura, checksum e comparação dos candidatos elegíveis |
| Apresentação e diagnóstico | OverlayPanel, Panel16, LiveDiagnostics, LatencyWindow | Limite de recomendações, estado, idade, contadores, histórico, tempos e percentis |

## O que permanece no aparelho

O TSV embarcado contém fatos, descrições, receitas, dados por rank e caminhos de referência. O importador local limita o arquivo a 6 MB, verifica esquema, nomes, slugs, datas, receitas, ciclos e contagens. Usa AtomicFile, preserva uma versão anterior e exige reinício para trocar os dados ativos. Não autentica o autor do TSV. Use somente pacotes confiáveis. O índice de conhecimento é criado uma vez por snapshot, com 13.566 linhas de afinidade. Uma afinidade não autoriza uma compra. O filtro de disponibilidade e o estado atual continuam obrigatórios. [Exportação de afinidades](evidencias/afinidades.tsv) e [sinais](evidencias/mecanicas.tsv).

O estado consolidado fica em RAM. O rastreador exige repetição e expira os campos principais após 45 s. O relógio usa validade menor e marca extrapolação. A completude da mochila requer seis slots confirmados recentes. A origem manual é diferenciada do destaque. Cenários de lobby, carregamento, draft, recuo confirmado e mudança de elenco podem iniciar outra sessão. Em interrupções que invalidam a projeção, o serviço limpa a apresentação e pode descartar o histórico para evitar misturar capturas.

A assinatura SHA-256 usa versão do motor, revisão de patch, conteúdo do snapshot e estado ordenado. Inclui quantidades repetidas, sinais de cobertura, função, equipes, níveis e economia. Ouro e preços são exatos para preservar limiares de compra. O minuto substitui timestamps de captura. O mecanismo usa um diretório privado noBackupFilesDir, com 96 entradas por padrão, sete dias de validade e leitura limitada a 64 KiB por arquivo. A limpeza ocorre na gravação. Um checksum inválido, ausência de arquivo ou diferença de versão leva ao recálculo. São guardados candidatos com suas parcelas, pontuações e razões. Não são guardados frames, nomes de conta ou históricos completos de partida no cache.

O caminho de RAM evita refazer a estratégia quando o estado não muda. Um acerto no disco reaproveita as utilidades, recalcula o perfil coletivo e verifica a lista, os conflitos, caminhos e receita. A continuidade é aplicada depois da leitura. Trocar o catálogo invalida conservadoramente todo o espaço de chaves. Não há reaprendizado por repetição. A revisão do conteúdo é integral e ainda não identifica o menor subconjunto de interações a reconstruir.

## Tratamento de OCR lento

O limite anterior de 4.800 ms de OCR podia consumir quase toda a validade de 5.000 ms. A leitura passa a esperar até 720 ms. O serviço descarta resultados com mais de 1.000 ms antes de publicar. Enquanto o reconhecedor está ocupado, a leitura visual prossegue. Há no máximo uma tarefa OCR por analisador e a escala diminui após timeout.

Quando a tarefa termina depois do prazo, apenas um rótulo de tela elegível pode ser reconferido. As dimensões precisam coincidir, a área deve ter bordas suficientes e a variação entre as bordas do retângulo antigo e do atual precisa ficar dentro dos limites heurísticos de StableLabel. O texto tardio não informa heróis, itens, saldo, nível, relógio ou KDA. O buffer de luminância temporário é descartado na reconferência ou reinício. A verificação não equivale a medir latência óptica ou precisão em campo.

O placar calibrado também pode ser reconhecido por itens em pelo menos duas linhas de cada lado, usando os primeiros slots como evidência estrutural quando há poucos retratos e âncoras. Faltam medições de falsos positivos em telas parecidas. A imagem não é enviada ao exterior. Não há automação de comandos no jogo.
