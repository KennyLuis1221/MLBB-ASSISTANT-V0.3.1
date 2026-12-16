## V0.22

[Motor e cache na JVM](V022.md) · [Android e OCR](TEST_REPORT.md). A seguir, histórico.

> Histórico da V0.19. Consulte [o relatório da V0.21](V021.md) e [a validação Android](TEST_REPORT.md) para os resultados atuais.

# Desempenho do planejamento

JVM 21 em ambiente de desenvolvimento, uma série por condição. Tempos em milissegundos, arredondados. [Amostras resumidas em microssegundos](evidencias/jvm.txt) · [Código](validacao/Perfis.kt)

| Ensaio | n | p50 | p95 | p99 | máximo |
|---|---:|---:|---:|---:|---:|
| Restrições por herói | 399 | 5,00 | 17,04 | 43,42 | 93,73 |
| Cinco inimigos, cálculo e gravação | 133 | 11,99 | 28,73 | 81,19 | 200,60 |
| Cinco inimigos, reabertura e reavaliação | 133 | 6,12 | 17,07 | 43,67 | 50,44 |

Um [segundo ensaio](evidencias/reteste.txt) reproduziu as escolhas, componentes e utilidades dos 133 heróis. A mediana foi de 11,43 ms na primeira passagem e 6,01 ms na reabertura.

As 133 decisões foram preservadas, com 28 objetivos distintos. Aquecimento da JVM e cache de arquivos do sistema podem favorecer a segunda passagem. Não há atribuição causal isolada do ganho. Em 399 casos ocorreram 50 abstenções e zero violações das condições verificadas.

Na [sequência sintética](validacao/Sequencia.kt), 60 estados foram consultados 1.800 vezes com reaberturas e permutações. Houve 1.740 reutilizações, 89 mudanças entre entradas sucessivas, 600 objetivos com seis espaços ocupados e nenhuma divergência entre entradas equivalentes. [Registro](evidencias/sequencia.txt). A repetição deliberada aumenta a taxa de acertos. O ensaio não mede duração em partida.

## Medição pendente no Android

A meta de 1.000 ms inclui captura, reconhecimento, análise e apresentação. O descarte por prazo pode reduzir a cobertura. Devem ser contados também prazos perdidos, quadros descartados e abstenções. Um rótulo tardio só pode contribuir após reconferência visual. O reconhecimento tardio de texto variável não é reaproveitado.

Não foram medidos CPU, memória, bateria, aquecimento ou latência ponta a ponta em aparelho físico. Execute o [protocolo](VALIDACAO_ANDROID.md) com [coleta ADB](validacao/medir_android.py) e compare sessões equivalentes com e sem painel. Não extrapole os percentis acima para o Android.

## OCR em emulador • meta não atingida

O [registro de intervalos](evidencias/ocr_emulador.tsv) usa os horários do logcat de CapturePanelTest entre Start process bitmap e OCR process succeeded do PipelineManager. A API 35 apresentou dois ciclos completos de 3.488 e 3.084 ms. A API 29 registrou um de 6.031 ms. São três amostras do reconhecimento na projeção de uma tela controlada. Não incluem todo o caminho até a apresentação, não permitem estimar percentis e não representam um celular físico. O teste passou porque verificou a apresentação eventual após reconferência do rótulo estático. O prazo para publicar um quadro recente não garante uma leitura nova a cada segundo. Leituras numéricas que ultrapassam o limite permanecem indisponíveis. Isso pode impedir decisões úteis em equipamentos lentos.
