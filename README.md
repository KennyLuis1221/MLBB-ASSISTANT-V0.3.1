# MLBB Assistant 0.20.0 • SME 20.1

Aplicativo de validação para Android 10 ou superior. Analisa localmente uma captura consentida ou replay e recomenda uma compra com base em dados visíveis. O assistente não executa comandos. O jogo pode exigir conexão. O APK usa o identificador com.mlbb.assistant.validation e versão interna 21.

## Instalar e conferir

1. Entre no GitHub e baixe [SME-020-offline](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49809285333/artifacts/17005821853). Extraia o ZIP. O artefato tem retenção limitada.
2. Execute `sha256sum -c SHA256SUMS.txt` na pasta extraída ou `Get-FileHash .\MLBB-SME-0.20.0.apk` no PowerShell. Compare com [o hash publicado](evidencias/v20/apk/SHA256SUMS.txt).
3. Use o instalador do Android com autorização temporária para a fonte escolhida ou `adb install -r MLBB-SME-0.20.0.apk` com depuração autorizada. A assinatura é de teste e pode mudar entre execuções. Em caso de conflito de certificado, preserve os dados e use um aparelho de teste sem a instalação anterior.
4. Em modo avião, teste primeiro o replay local com imagens autorizadas. Para a captura, permita sobreposição, acesso de uso e a projeção pelo diálogo do Android. Abra o placar. Confira a identidade do jogador, o saldo e a disponibilidade na loja. Encerre a projeção após o teste.

## Evidências e limites

- [Relatório de estratégia, conhecimento, desempenho e limitações](V020.md)
- [Matriz](MATRIZ.md) · [Resultados Android](TEST_REPORT.md) · [Mudanças](CHANGELOG.md)
- [Validação física](VALIDACAO_ANDROID.md) · [Diagnóstico](DIAGNOSTICS.md) · [Testes locais](validacao/README.md)
- [GitHub Actions](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49809285333) · [Workflow](.github/workflows/sme.yml)

A precisão em partidas reais e a latência de uma recomendação útil no celular ainda não foram comprovadas. Os resultados anteriores à V0.20 permanecem identificados como históricos. Para esta versão consulte evidencias/v20.

## Compilar

Use JDK 17, SDK 35, Build Tools 35.0.0 e Gradle 8.9. A primeira compilação baixa dependências. O commit da compilação de referência está em evidencias/v20/apk/COMMIT.txt. Use sua própria revisão se modificar o código.

```bash
cd android-app
gradle --no-daemon -PmlbbCommit="$(cat ../evidencias/v20/apk/COMMIT.txt)" :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

A assinatura de uma nova compilação altera seu hash. Nunca importe dados de origem desconhecida.
