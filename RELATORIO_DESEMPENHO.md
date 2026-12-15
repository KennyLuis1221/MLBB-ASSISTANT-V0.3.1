# Relatório de desempenho

A meta é processar um quadro em até 1.000 ms e seguir uma cadência local de 1 s enquanto o MLBB fornece novos quadros. A análise Base roda separadamente da rede. Se o quadro não cumprir o prazo ou a entrega não puder ser medida, o diagnóstico registra a ocorrência.

A suíte Kotlin cobre o limite de 1.000 ms, o atraso de 1.001 ms e o cálculo do próximo intervalo sem somar o tempo de análise à cadência. A entrega do painel usa a confirmação de submissão de frame oferecida pelo Android. Essa medição local não inclui uma medição óptica de apresentação no visor.

| Medida em partida real | Resultado |
| --- | --- |
| Latência captura → painel e intervalo entre inícios | Pendente, sem Android físico |
| Quadros descartados por prazo na partida | Pendente |
| CPU, PSS, bateria, aquecimento e estabilidade | Pendentes |
| Casos de captura, interrupção e rotação por fabricante | Pendentes |

Consulte o [diagnóstico](DIAGNOSTICS.md) e o [ensaio Android](VALIDACAO_ANDROID.md).

## Medição isolada na JVM

Em Java 21, Linux x86_64, foram executadas 399 chamadas a Strategy13.recommend por catálogo em um só processo. O catálogo do APK veio primeiro. Aquecimento, ordem e carga afetam os tempos. Não interpretar as diferenças entre catálogos como melhoria de velocidade. [Valores brutos em microssegundos](evidencias/operacional/jvm.txt)

| Catálogo | Mediana ms | p95 ms | p99 ms | Máximo ms |
|---|---:|---:|---:|---:|
| Embarcado | 6,586 | 18,098 | 29,887 | 79,038 |
| Estatísticas opcionais | 5,877 | 9,714 | 13,368 | 37,776 |

O teto de espera de OCR permanece 4.800 ms e a expiração de resultado em 5.000 ms. O objetivo de 1.000 ms de ponta a ponta permanece sem comprovação. O diagnóstico separa tempos de processamento, publicação e submissão ao compositor do Android. [Como conferir](DIAGNOSTICS.md)
