# MLBB Assistant 0.19.0 • Strategic Memory Engine

Edição única de validação para Android 10 ou posterior. A captura consentida, a leitura de texto, os descritores, o catálogo e a análise funcionam localmente. O assistente não executa compras. O painel indica um objetivo e, quando útil, um componente imediato. Confira o preço e a disponibilidade na loja do jogo.

## Instalação

1. Abra a [execução de validação](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49545021725) com login no GitHub e baixe SME-019-offline. Extraia o ZIP. O artefato tem retenção limitada.
2. No diretório extraído, execute `sha256sum -c SHA256SUMS.txt` e compare com o [registro no repositório](evidencias/apk/SHA256SUMS.txt). No PowerShell use `Get-FileHash .\MLBB-SME-0.19.0.apk`.
3. Transfira o APK ao Android e autorize a instalação pela fonte escolhida. Revogue essa autorização após instalar. Outra opção com depuração autorizada é `adb install -r MLBB-SME-0.19.0.apk`. A assinatura debug é da execução. Se houver conflito de certificado com com.mlbb.assistant.validation, preserve os dados e use outro aparelho sem o pacote instalado. Não desinstale uma versão com dados necessários.
4. Ative o modo avião e desligue Wi-Fi e dados. Abra o app, permita sobreposição e inicie a captura pelo diálogo do Android. Use uma tela autorizada sem dados privados. Confira o herói e os itens identificados. Informe o herói manualmente se necessário. Encerre a captura após o teste.

## Compilação

Use JDK 17, SDK Android 35, Build Tools 35.0.0 e Gradle 8.9. A primeira compilação pode precisar baixar dependências. O ZIP contém a árvore pronta. Para reproduzir a identificação do APK publicado, use o SHA registrado em evidencias/apk/COMMIT.txt com os mesmos fontes Android.

```bash
cd android-app
gradle --no-daemon -PmlbbCommit="$(cat ../evidencias/apk/COMMIT.txt)" :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Use o SHA próprio em builds modificados. Uma nova assinatura altera o hash. [Workflow](.github/workflows/sme.yml) · [Reprodução dos ensaios](validacao/README.md)

## Evidências e limites

- [Matriz](MATRIZ.md) · [Resultados e problemas restantes](TEST_REPORT.md) · [Mudanças](CHANGELOG.md)
- [Arquitetura](ARCHITECTURE.md) · [Catálogo e precisão](RELATORIO_PRECISAO.md) · [Estratégia A–J](ESTRATEGIA.md) · [Desempenho](RELATORIO_DESEMPENHO.md)
- [Teste físico](VALIDACAO_ANDROID.md) · [Diagnósticos](DIAGNOSTICS.md) · [Aceitação](ACCEPTANCE_CRITERIA.md)

O diretório historico conserva os arquivos da versão anterior fora da compilação. O ZIP de fontes inclui somente a árvore ativa. Não há certificação de uso em partida real.
