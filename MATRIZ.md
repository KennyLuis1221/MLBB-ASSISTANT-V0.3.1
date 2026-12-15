# Matriz de qualidade • 0.19.0

🟢 VERDE indica aprovação restrita ao escopo da linha. 🟡 AMARELO indica cobertura parcial ou dimensão ainda não medida. 🔴 VERMELHO indica ausência, reprovação ou bloqueio. Operação em emulador é identificada separadamente. Qualidade estratégica exige evidência sobre a decisão. Funcionalidades de infraestrutura sem essa medição permanecem amarelas nessa dimensão.

| Funcionalidade e evidência | Implementação | Testes automatizados | Integração | Validação operacional | Qualidade estratégica | Desempenho |
|---|---|---|---|---|---|---|
| [APK único sem rede](evidencias/apk/permissoes.txt) | 🟢 | 🟢 | 🟢 | 🟢 | 🟡 | 🟡 |
| [OCR local em emulador, meta de 1.000 ms](evidencias/ocr_emulador.tsv) | 🟢 | 🟢 | 🟢 | 🟢 | 🟡 | 🔴 |
| [Captura, pausa e encerramento em emulador](evidencias/testes_android.json) | 🟢 | 🟢 | 🟢 | 🟢 | 🟡 | 🟡 |
| [Painel e limite de dois itens em emulador](evidencias/testes_android.json) | 🟢 | 🟢 | 🟢 | 🟢 | 🟡 | 🟡 |
| [Leitura de heróis, loja e placar](RELATORIO_PRECISAO.md) | 🟡 | 🟡 | 🟡 | 🔴 | 🟡 | 🟡 |
| [Associação e continuidade da partida](ARCHITECTURE.md) | 🟡 | 🟡 | 🟡 | 🟡 | 🟡 | 🟡 |
| [Índices de 133 heróis e 102 itens](evidencias/afinidades.tsv) | 🟢 | 🟢 | 🟢 | 🟡 | 🟡 | 🟡 |
| [Modelagem de passivas e habilidades](RELATORIO_PRECISAO.md) | 🟡 | 🟡 | 🟡 | 🟡 | 🟡 | 🟡 |
| [Ameaças, sinergias e counters A–J](ESTRATEGIA.md) | 🟢 | 🟢 | 🟢 | 🟡 | 🟡 | 🟡 |
| [Simulação e evolução da build](ARCHITECTURE.md) | 🟡 | 🟡 | 🟢 | 🟡 | 🟡 | 🟡 |
| [Restrições de compra nos 399 casos](evidencias/jvm.txt) | 🟢 | 🟢 | 🟢 | 🟡 | 🟡 | 🟡 |
| [Progressão de inventário em 1.141 estados](evidencias/progressao.tsv) | 🟢 | 🟢 | 🟢 | 🟡 | 🟡 | 🟡 |
| [Cache reaberto e permutações na JVM](evidencias/sequencia.txt) | 🟢 | 🟢 | 🟢 | 🟢 | 🟡 | 🟢 |
| [Instrumentação e coleta física](VALIDACAO_ANDROID.md) | 🟡 | 🟡 | 🟡 | 🔴 | 🟡 | 🔴 |

Os verdes de operação do pacote, captura e painel cobrem exclusivamente os testes instrumentados em emulador. A meta de 1.000 ms para leitura útil não foi atingida nos ciclos de OCR medidos.

O verde de desempenho do cache cobre somente a redução observada de mediana e p95 nas duas passagens JVM com igualdade das decisões. Os bloqueios físicos exigem aparelhos e uma amostra rotulada independente. [Resultados detalhados](TEST_REPORT.md).
