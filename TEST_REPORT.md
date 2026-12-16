# Validação de MLBB Assistant 0.20.0

[Execução 49809285333](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49809285333) · [APK em ZIP](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49809285333/artifacts/17005821853) · [Commit da compilação](evidencias/v20/apk/COMMIT.txt)

A versão 21 usa o pacote com.mlbb.assistant.validation. O SHA-256 do APK extraído coincide com [o registro do CI](evidencias/v20/apk/SHA256SUMS.txt). A assinatura debug v2 foi verificada por apksigner. Conferimos a correspondência byte a byte do strategy13.tsv do APK com o arquivo versionado. As [permissões](evidencias/v20/apk/permissoes.txt) não incluem INTERNET ou ACCESS_NETWORK_STATE.

## Testes da versão

- 80 testes unitários do Android, incluindo os 73 anteriores e sete novos. Nenhuma falha, erro ou omissão. Lint com 22 avisos e nenhum erro.
- 19 testes Python no pacote de validação final. A execução de compilação usou os 17 existentes antes das adições ao avaliador externo.
- Dois ensaios JVM reproduziram as mesmas decisões nas sequências de progressão, reserva estratégica e busca reduzida. [Dados, desenho dos testes e casos desfavoráveis](V020.md).
- [Relatório extraído dos artefatos](evidencias/v20/ci.json). A captura controlada usa a palavra VICTORY. O teste aceita reconhecimento eventual. Não representa um placar nem mede a precisão das recomendações em uma partida.

Os avisos do lint abrangem 17 ocorrências de internacionalização, duas dependências, extração de dados, API de destino e construtor de View.

## Android em modo avião

- API-29 passou em 13 testes. O ciclo de OCR durou 3.182 ms, sem eventos órfãos.
- API-35 passou em 13 testes. O ciclo de OCR durou 2.100 ms, sem eventos órfãos.

O teste foi executado em emuladores x86_64. São os mesmos casos nas duas versões. A nova média descritiva dos 2 ciclos completos foi 2.641 ms. A [referência](evidencias/v20/ocr-referencia.json) apresentou 4.127 ms de média em quatro ciclos completos. A quantidade de amostras e a variação dos emuladores impedem atribuir causalidade ou estimar percentis confiáveis. A meta de 1.000 ms não foi demonstrada.

A medição usa os horários do PipelineManager no log de CapturePanelTest. O teste não exercita a região do relógio de um placar real. A latência de uma decisão válida exibida, o custo energético e o impacto no jogo dependem da [coleta física](VALIDACAO_ANDROID.md). Nenhuma partida real foi incluída.
