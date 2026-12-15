# Testes de 7f50bd8

[Execução Android](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49536044948) · [Casos individuais](evidencias/operacional/android.json) · [JUnit Python](evidencias/operacional/backend-tests.xml)

| Ensaio | Resultado | Interpretação |
|---|---|---|
| Python materializado | 67 aprovados, 1 pulado | Imagens externas de test_live_v03 ausentes. Não somar as execuções intermediárias |
| Verificação de diagnóstico | 3 aprovados | Privacidade do resumo, ausência, consistência e máximo de sessão |
| Kotlin Base e IA | 69 aprovados por edição | Mesmo conjunto em cada variante |
| Android 10 | 10 aprovados por edição | Emulador API 29 |
| Android 15 | 10 aprovados por edição | Emulador API 35 |
| Lint | 0 erros e 21 avisos por edição | 16 SetTextI18n, 2 GradleDependency, 1 OldTargetApi, 1 DataExtractionRules e 1 ViewConstructor |
| Regressão JVM em dois catálogos | 399 casos por catálogo | Zero violação das três regras verificadas. Em 50 por catálogo não houve indicação de próximo item |

O primeiro ajuste de cache causou uma falha no teste intermittentShortChangesReuseAdviceButCacheExpires em a9668e7. O ajuste seguinte manteve a granularidade exata de ouro inimigo e preservou a reutilização do resultado em pequenas variações aliadas. O teste original e a regressão de ouro inimigo passaram.

Os emuladores projetam uma atividade controlada com consentimento Android. As asserções cobrem captura, pausa, retomada, parada, invalidação, rotação do painel, toque, acessibilidade, posição, minimização e separação de inventários. Não houve MLBB real, rede da edição IA a partir do celular, ensaio de 30 minutos ou dados de Xiaomi.

> Consulte a [validação operacional de 7f50bd8](OPERACIONAL.md) para os resultados atuais. O registro abaixo é histórico.

# Relatório de testes

| Ensaio | Resultado |
| --- | --- |
| Compilação de referência V0.17 | Reproduzida antes das alterações. 53 testes Kotlin em cada variante |
| Android Base 0.18 | 63 testes JVM, zero falhas e zero pulos |
| Android IA 0.18 | 63 testes JVM, zero falhas e zero pulos |
| Lint Android | Base e IA passaram com 26 avisos por edição e zero erros na execução 45419410410 |
| Backend na árvore completa | 56 aprovados e um pulado. A suíte anterior dependia das imagens da conversa ausentes no pacote |
| Backend com o script de produção na árvore da `main` | 47 aprovados e um pulado pelo mesmo motivo. Essa árvore mantém apenas as revisões necessárias no servidor |
| Ferramentas | Seis testes aprovados para avaliador, evidências duplicadas, atribuição e catálogo |
| Build de validação | APKs Base e IA. Código 19, minSdk 29, target 35, assinatura debug, verificação de SHA-256 e INTERNET exclusivamente na edição IA |
| CI inicial da recuperação | Reprovou a compilação de teste por smart cast de propriedade de outro módulo. Corrigido em `620617e` e confirmado na execução seguinte |
| Android instrumentado e campo | Pendente. Sem ADB em aparelho físico e sem conjunto autorizado de partida |
| Backend externo | Verificação publicada no relatório de integração |

Os testes unitários exercitam regras com entradas controladas. A precisão visual e o desempenho dependem do ensaio em campo. [Execução final](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/45419410410) · [Execução CI que corrigiu a compilação](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/45418636145) · [Integração](RELATORIO_INTEGRACAO.md) · [Precisão](RELATORIO_PRECISAO.md) · [Desempenho](RELATORIO_DESEMPENHO.md) · [Android](RELATORIO_ANDROID.md)
