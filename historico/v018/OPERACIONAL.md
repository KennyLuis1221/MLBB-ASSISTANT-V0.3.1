# Recuperação e validação operacional

**Situação do produto** — validação automatizada concluída, ensaio físico pendente. Não aprovado para uso competitivo ou distribuição final.

[APKs e certificado](RELATORIO_ANDROID.md) · [Instalação e ensaio](VALIDACAO_ANDROID.md) · [Testes](TEST_REPORT.md) · [Dados opcionais](validacao/README.md) · [Diagnóstico](DIAGNOSTICS.md)

## Continuidade

A base foi de995d60432a0efa7a0dcf6ce931dfc9bc6f9461. A comparação pelo grafo mostrou que development-v023, codex/mlbb-auditoria e codex/mlbb-recuperacao-v3 eram ancestrais a 25, 21 e 13 commits, respectivamente. A main tinha dois commits exclusivos, bab7769 e ad46ce2. O diff de deploy, contrato Python 0.17 e backend.patch 0.18 já era vazio. A diferença no aplicador inclui patches Android que devem ser preservados. Nenhuma branch original foi substituída.

A extração do ZIP inicial e as atualizações são executadas em ordem pelo workflow. O materializador usa essas mesmas etapas. Uma substituição integral da cadeia exigiria comparar os estágios legados e o deploy isolado. Ela foi mantida para preservar os testes intermediários. A reprodução exige rede para dependências e o snapshot fixado de dados. Builds debug não são idênticos byte a byte entre máquinas.

## Matriz desta execução

I representa implementação, T testes automatizados, G integração e O operação em campo. 🟢 comprovado no escopo indicado, 🟡 parcial ou pendente e 🔴 ausente ou bloqueado. A matriz abaixo prevalece sobre registros de execuções anteriores. [Causas e arquivos históricos](ISSUE_MATRIX.md)

| Função | Causa ou limite | Arquivo e mudança | Evidência e pendência | I | T | G | O |
|---|---|---|---|---|---|---|---|
| Projeção, serviço, foco e rotação | Superfície pode perder quadros e permissões podem ser revogadas | ProjectionService e CapturePanelTest mantidos | Consentimento e interrupção em teste controlado. Falta HyperOS e MLBB | 🟡 | 🟡 | 🟡 | 🟡 |
| OCR e reconhecimento local | Fase de carregamento bloqueava visão com texto ausente | operational.patch permite procurar o placar no quadro seguinte | Fluxo compilado. Falta taxa de erro por tela | 🟡 | 🟡 | 🟡 | 🟡 |
| Identidade e inventário | Conflito isolado apagava uma linha, índices ambíguos afetavam itens | MatchTracker, RecoveryMatchTest | Regressões de troca, repetição, vazios e reordenação. Falta medir atribuição em skins | 🟢 | 🟢 | 🟡 | 🟡 |
| Herói próprio | Origem manual indistinguível | MatchTracker e evidence.patch | Teste de alternância manual e visual. Falta meta de 99% | 🟢 | 🟢 | 🟡 | 🟡 |
| Tempo e economia | Recuos separados reiniciavam partida e saldo anterior podia persistir | MatchTracker e operational.patch | Teste de relógio. Saldo e nível requerem calibração | 🟡 | 🟡 | 🟡 | 🟡 |
| Minimapa, torres, objetivos e estados especiais | Faltam detectores e anotações confiáveis | ScreenEvidence só classifica sinais de tela | Não há validação de Lorde, Tartaruga, torres e buffs | 🔴 | 🔴 | 🔴 | 🔴 |
| Dados e referências | Catálogo parcial, patch incerto | validacao/estatisticas-2026-12-14.tsv e auditoria nominal | JVM leu ambos os arquivos. Faltam quatro especiais e dois atributos divergentes | 🟡 | 🟢 | 🟡 | 🟡 |
| Motor Base, receitas e compras | Restrições de saldo e seis slots | Strategy13, Recipe131 e RegressaoBase.kt | 798 cenários controlados, sem violação dos invariantes examinados. Falta jogo offline | 🟡 | 🟢 | 🟡 | 🟡 |
| Draft, counters, sinergias e combate | Dados comunitários e regras condicionais incompletas | Combat132, Team15, Patch15 e TSV opcional | Sem certificação de combos, passivas, talentos e escalamentos | 🟡 | 🟡 | 🟡 | 🟡 |
| IA complementar | Cache agrupava ouro de inimigos e servidor aceitava slots incoerentes | evidence.patch, contract.patch | Regressões e endpoint real. Nova validação só no código da branch. Falta cadeia pelo celular | 🟡 | 🟢 | 🟡 | 🟡 |
| Painel | Dois estados e ausência de idade no compacto | minimize.patch e OverlayPanelTest | Minimização, toque, arraste, expansão em API 29 e 35. Ícone somente se observado. Falta ergonomia física | 🟢 | 🟢 | 🟢 | 🟡 |
| Latência | Máximo e última leitura ocultavam distribuição | LatencyWindow, LiveDiagnostics e conferir.py | Teste de janela e três testes do resumo. Sem amostra de ponta a ponta | 🟢 | 🟢 | 🟡 | 🟡 |
| Replay e precisão | Vazios podiam inflar resultados de itens | score_real_captures.py e testes | Ocupados e partidas com três quadros separados. Faltam amostras e deduplicação de quase iguais | 🟡 | 🟢 | 🟡 | 🔴 |
| Empacotamento | Certificados debug variam | development-v023.yml | APKs conferidos, sem teste de atualização física | 🟢 | 🟢 | 🟢 | 🟡 |

## Bloqueadores para liberação

Sem os dois aparelhos e o corpus autorizado, não se conhecem precisão, recall, identificação própria, associação de equipamentos, erros por classe, estabilidade térmica ou prazo do painel. O aplicativo não mede dados ocultos. Não há reconhecimento completo de objetivos. O servidor em produção não foi alterado. O pacote de estatísticas é opcional, separado dos APKs. A interface inicial e os motores já existentes foram preservados, com alterações concentradas no fluxo de leitura e painel. Não ocorreu uma reformulação integral do aplicativo ou do simulador de habilidades.

[Critérios](ACCEPTANCE_CRITERIA.md) · [Precisão](RELATORIO_PRECISAO.md) · [Desempenho](RELATORIO_DESEMPENHO.md) · [Backend](RELATORIO_INTEGRACAO.md) · [Limitações](LIMITATIONS.md)
