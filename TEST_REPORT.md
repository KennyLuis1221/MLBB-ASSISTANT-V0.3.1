# Boletim de validação • MLBB Assistant 0.19.0

[Execução 49545021725](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49545021725) · [Pacote com um APK](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49545021725/artifacts/16882935996) · [Commit Android](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/commit/f5a184cf096700ff60968457e69cce390864992f)

- MLBB-SME-0.19.0.apk, versão 20, com.mlbb.assistant.validation, assinatura debug v2 verificada pelo apksigner.
- SHA-256 do APK extraído e conferido após download `5176f9123ff39413c02bf32d3efecd256439ea30753c62654cd1f08e8a96f0ec`.
- [Certificado](evidencias/apk/assinatura.txt) · [Manifesto](evidencias/apk/manifesto.txt) · [Permissões](evidencias/apk/permissoes.txt). Ausência de INTERNET e ACCESS_NETWORK_STATE. O Android solicita permissões locais para a projeção, sobreposição, notificações e acesso de uso.

## Ensaios e correções

- [Python local](evidencias/python.xml) passou em 13 testes, incluindo o coletor ADB. A versão do CI na compilação executou os 11 testes anteriores ao coletor.
- [JUnit](evidencias/testes_android.json) passou em 73 testes unitários. O [lint](evidencias/lint.xml) emitiu 21 avisos sem erro, incluindo 16 de internacionalização, dois de dependências, um de API alvo, um de extração de dados e um de construtor de View.
- [Estratégia](ESTRATEGIA.md) e [desempenho](RELATORIO_DESEMPENHO.md) documentam os casos, referências alternativas e duas execuções independentes do roteiro JVM.
- As tentativas anteriores expuseram restrições do Android para o acionamento do modo avião e um problema de OCR tardio na API 35. [Correções aplicadas](CHANGELOG.md).

## Resultado da execução final

A execução 49545021725 terminou com sucesso. Passaram 12 de 12 testes no [Android 15, API 35](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49545021725/artifacts/16881982667) e 12 de 12 no [Android 10, API 29](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49545021725/artifacts/16882602259), sem falhas, erros ou casos pulados. São os mesmos 12 casos em dois ambientes x86_64. O workflow desligou Wi-Fi e dados e o teste verificou a configuração global de modo avião e a ausência de permissões de rede. A suíte cobre o diálogo de consentimento, captura real da tela de referência, apresentação eventual do resultado, pausa, retomada, encerramento e comportamento do painel. [Resumo por teste](evidencias/testes_android.json).

A meta de 1.000 ms não foi atingida no OCR em emulador. [Tempos observados](evidencias/ocr_emulador.tsv).

## Pendências para uso real

O teste de captura usa uma tela controlada com texto VICTORY e fundo variável. Não mede a precisão da leitura de placares reais. No [ensaio anterior](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49543384701), a API 29 passou em 12 casos, mas na API 35 apenas 11 passaram. O log mostra uma segunda exibição da atividade e ciclos do OCR local de vários segundos. Por isso o fluxo de abertura da fonte foi corrigido e os testes foram repetidos. O prazo de publicação de 1.000 ms foi mantido. O intervalo até o primeiro reconhecimento útil pode exceder esse prazo.

- Não havia celular físico conectado ou amostra independente de partidas anotadas. Latência total, consumo, temperatura, estabilidade em sessão longa e precisão por classe continuam sem aprovação.
- O conhecimento é parcial para mecânicas de passivas, interações condicionais de habilidades, objetivos globais, minimapa e disponibilidade individual de habilidades. A revisão do patch e a conciliação de itens especiais permanecem incompletas. Consulte o [relatório de cobertura](RELATORIO_PRECISAO.md).
- A simulação compara condições aproximadas. Desempenho contra referências em cenários controlados não estabelece recomendação ótima, ganho de vitória ou aderência às regras de cada competição. Acesso e captura dependem de consentimento e das restrições do Android e do jogo.
- O APK é de validação. Não há assinatura de produção, distribuição pública em loja ou atualização automática. A retenção do artefato depende do GitHub.

## Retomada da árvore e6aba47

Conferimos o SHA-256 do APK baixado da execução 49545021725. A árvore android-app coincide com f5a184c. A revisão altera somente o avaliador externo, seus testes e a documentação. Foram aprovados 17 testes Python. A auditoria de catálogo reproduziu cobertura.json.

O roteiro JVM com Java 21 e Gradle 8.9 reproduziu os cenários A–J e a progressão sem diferenças nos dois TSV. Foram 399 casos sem violação, 1.800 consultas com 1.740 reutilizações e zero divergências, 1.141 estados com 1.114 compras simuladas. Em 133 composições o p95 foi de 28,930 ms para cálculo e gravação e 24,028 ms na reabertura. Estes tempos excluem captura e reconhecimento. Os resultados Android acima são da execução anterior. As pendências físicas e de cobertura continuam abertas.
