# Buildmaster Mobile 0.22.0

[**Baixar APK de validação**](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49843006990/artifacts/17021855737) · [**Baixar fontes completas**](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/archive/d16424c3ac659a69792be13ccaec9a39ba40fc45.zip) · [Artefatos e hashes do CI](downloads/Downloads-0.22.md)

## Instalar

O APK está em um artefato temporário do GitHub Actions. Entre no GitHub, baixe o ZIP e extraia `Buildmaster-Mobile-0.22.0.apk`. O ZIP de fontes contém o projeto para desenvolvimento.

**A assinatura mudou desde a V0.21.** Preserve os dados da instalação anterior. Leia o [guia de instalação e compilação](INSTALACAO.md).

## Explorar a versão

| Pasta | Conteúdo |
|---|---|
| [android-app](android-app/) | Projeto Android, interface, painel e motor estratégico |
| [Banco de conhecimento](android-app/app/src/main/assets/) | Catálogo, regras e referências visuais |
| [downloads](downloads/) | Links para os arquivos e hashes da compilação |
| [validacao](validacao/) | Ensaios de estratégia, memória e desempenho |
| [tools](tools/) | Ferramentas de auditoria |
| [evidencias/v22](evidencias/v22/) | Medições da versão atual, certificado e manifesto |

[Guia de campo](CAMPO22.md) · [Relatório estratégico](V022.md) · [Testes e capturas](TEST_REPORT.md) · [Matriz de qualidade](MATRIZ.md) · [Validação física](VALIDACAO_ANDROID.md) · [Mudanças](CHANGELOG.md)

Os testes usaram emuladores e dados controlados. A precisão em partidas reais e a meta de um segundo permanecem pendentes.

## Origem

Esta pasta reúne a [entrega d16424c](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/tree/d16424c3ac659a69792be13ccaec9a39ba40fc45). O [APK foi compilado em 139c413](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49843006990). O [workflow da versão](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/blob/d16424c3ac659a69792be13ccaec9a39ba40fc45/.github/workflows/sme.yml) roda na branch de desenvolvimento. Para reproduzir os testes locais, use esta pasta como raiz.
