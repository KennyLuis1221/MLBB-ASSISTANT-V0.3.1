## V0.22

[Reconhecimento e limites](V022.md) · [Medições reproduzíveis](TEST_REPORT.md). Sem verdade de referência em partidas reais. A seguir, histórico.

> Histórico da V0.19. Consulte [o relatório da V0.21](V021.md) e [a validação Android](TEST_REPORT.md) para os resultados atuais.

# Reconhecimento e cobertura do catálogo

A auditoria foi executada sobre o TSV e os descritores que entram no APK. [Resultados por equipamento](evidencias/cobertura.json) · [Origem e licença](android-app/app/src/main/assets/DATA_ATTRIBUTION.md)

| Medida | Evidência nesta versão |
|---|---|
| Heróis | 133 nomes e 133 referências correspondentes |
| Equipamentos | 90 dos 90 rótulos da loja no recorte têm descritor. Athena’s Shield é normalizado para Valkyrie's Shield |
| Outros registros | Oito legados e quatro especiais ou legados ainda sem conciliação. Bud of Hope, Flower of Hope, Lantern of Hope e Shimmering Lantern |
| Conhecimento | 532 registros de habilidade, 102 itens, 9.516 relações de counter, 4.788 de sinergia, 3.883 builds e 266 referências de combo. Contagens incluem diferentes ranks e direções |
| Corpus independente recebido | 0 partidas e 0 quadros autorizados anotados |
| Acurácia operacional | Não mensurável nesta execução |

A data de 14/12/2026 identifica as estatísticas comunitárias, não uma validação de todas as fórmulas nessa data. A revisão do patch 2.2.23 é parcial. Permanecem divergências sobre defesa mágica de Vale e ataque físico de Zetian no nível 15. O catálogo não substitui esses dados por estimativas. Consulte [as divergências](android-app/app/src/main/assets/patch-review.json). Habilidades e passivas têm diferentes graus de modelagem e existem 41 passos de combo não resolvidos na auditoria herdada. Ícones do painel dependem das imagens efetivamente observadas. Os descritores de reconhecimento não são ilustrações exibíveis.

A aprovação requer amostra independente, com pelo menos 60 sequências, dois aparelhos e três quadros úteis por sequência, sem compartilhar partidas entre calibração e avaliação. Reportar suporte de cada classe, cobertura, precisão, recall, F1, abstenção e erros por slot. Separar indicação manual de reconhecimento automático. As metas são 99% de precisão para o herói próprio, 98% para precisão e recall de heróis, 97% para precisão e recall de itens e 98% de associação correta. Quadros quase idênticos exigem revisão complementar à deduplicação por hash. Não contar linhas sem anotação como prova de acerto.

[Como coletar, anotar e executar o avaliador](VALIDACAO_ANDROID.md) · [Critérios detalhados](ACCEPTANCE_CRITERIA.md)
