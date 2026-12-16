# Buildmaster Mobile 0.21.0

[**Baixar APK de validação**](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49819393228/artifacts/17009064984) · [**Baixar fontes completas**](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/raw/main/atual/downloads/Buildmaster-Mobile-0.21.0-fontes.zip) · [Conferir SHA-256](downloads/SHA256SUMS-0.21.txt)

## Instalar

O APK está em um artefato temporário do GitHub Actions. Entre no GitHub, baixe o ZIP e extraia `Buildmaster-Mobile-0.21.0.apk`. O ZIP de fontes contém o projeto para desenvolvimento.

**A assinatura mudou desde a V0.20.** Preserve os dados da instalação anterior. Leia o [guia de instalação e compilação](INSTALACAO.md).

## Explorar a versão

| Pasta | Conteúdo |
|---|---|
| [android-app](android-app/) | Projeto Android, interface, painel e motor estratégico |
| [Banco de conhecimento](android-app/app/src/main/assets/) | Catálogo, regras e referências visuais |
| [downloads](downloads/) | Fontes em ZIP e hashes do APK e das fontes |
| [validacao](validacao/) | Ensaios de estratégia, memória e desempenho |
| [tools](tools/) | Ferramentas de auditoria |
| [evidencias/v21](evidencias/v21/) | Medições da versão atual, certificado e manifesto |

[Relatório estratégico](V021.md) · [Testes e capturas](TEST_REPORT.md) · [Matriz de qualidade](MATRIZ.md) · [Validação física](VALIDACAO_ANDROID.md) · [Mudanças](CHANGELOG.md)

Os testes usaram emuladores e dados controlados. A precisão em partidas reais e a meta de um segundo permanecem pendentes.

## Origem

Esta pasta reúne a [entrega 493717d](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/tree/493717d876eb4aa6e1233b3ba2fd14a112b2aaf2). O [APK foi compilado em a23942d](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49819393228). O [workflow da versão](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/blob/493717d876eb4aa6e1233b3ba2fd14a112b2aaf2/.github/workflows/sme.yml) roda na branch de desenvolvimento. Para reproduzir os testes locais, use esta pasta como raiz.
