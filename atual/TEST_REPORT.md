# Validação do Buildmaster Mobile 0.21.0

[Execução 49819393228](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49819393228) · [APK](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49819393228/artifacts/17009064984) · [Commit](evidencias/v21/apk/COMMIT.txt) · [Resultados por teste](evidencias/v21/ci.json)

## Integridade

- O pacote com.mlbb.assistant.validation, versão interna 22, exige API 29 ou superior. O manifesto final declara Buildmaster Mobile. [Permissões](evidencias/v21/apk/permissoes.txt) sem INTERNET nem ACCESS_NETWORK_STATE.
- [Assinatura debug v2](evidencias/v21/apk/assinatura.txt) verificada pelo apksigner. O certificado difere da V0.20. [Instalação e estratégia de assinatura](README.md).
- SHA-256 do APK extraído e conferido localmente `65411db6cf7b9c1a13f5bb5ae44ea966fa74b16b064df58978a065e0f2b0c30d`. Os arquivos strategy13.tsv, knowledge21.tsv e references_v7.txt são idênticos aos do repositório.
- [ZIP de compilação](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49819393228/artifacts/17009932671) com 212 arquivos conferidos byte a byte contra a23942d. SHA-256 do ZIP interno `226e9b0324f3ebc14e046441b98f5d8ac4c6dd1739a98a29a2f60d72f9180289`. Os metadados em evidencias dentro desse ZIP refletem a rodada anterior. O ZIP de entrega inclui os relatórios posteriores. Ambos excluem somente os diretórios de histórico e de entregas antigas.
- 83 testes de unidade no Gradle e 19 em Python. O lint registrou 28 avisos, dos quais 21 tratam de internacionalização, dois de dependências, dois de carregamento de imagens e três de API alvo, extração de dados e construtor de View.
- Duas execuções JVM coincidiram byte a byte em matriz, efeitos, progressão, histórico final, busca, sequência, mecânicas e afinidades. A recompilação das três revisões também reproduziu os três arquivos de reserva. [Resultados estratégicos](V021.md).

## Histórico da instrumentação

Nas execuções [49816112920](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49816112920) e [49816733185](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49816733185), o teste de retomada procurou novamente o botão da página inicial durante a pausa. A correção removeu esse segundo clique do teste. Foram mantidos o diálogo do sistema, as verificações de pausa, retomada e encerramento e os prazos anteriores. O CI passou a tentar recolher as telas também em caso de falha e a exigir os 15 PNGs por dispositivo.

A [primeira rodada corrigida](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49817547170) em e3a53f1 passou em 15 casos por emulador. Os [tempos do OCR](evidencias/v21/ci-e3a53f1.json) foram 4.536 ms no Android 10 e 2.787 ms no Android 15. Na [abertura da Activity](evidencias/v21/abertura-e3a53f1.json), o sistema registrou 1.861 e 2.333 ms na navegação. As telas do painel saíram ocultas pela proteção da janela. O launcher também não assumiu a rotação solicitada. A revisão a23942d alterou somente a instrumentação Android em relação ao código Android desse APK. O teste abre uma Activity horizontal e usa uma instância isolada do painel, com dados sintéticos. Confirma a flag de privacidade antes de removê-la apenas na janela do teste de imagem. A janela do serviço continua protegida e nunca participa dessa captura.

## O que as telas mostram

A tela inicial exibe coroa, paisagem azul, nome, subtítulo, botão dourado e os seis módulos em duas linhas sem dados da partida. O título MOBILE tem contraste menor na região clara da ilustração. Os módulos mostram seleção de rota, simulador, comparação, biblioteca, diagnósticos, configurações e consentimento. As demais telas cobrem dicas, permissões e opções avançadas. O visual interno ainda é mais textual do que a referência. A biblioteca preserva descrições em inglês e o diagnóstico usa JSON. Não houve execução com capturas reais para exibir os fluxos de calibração ou replay.

Os arquivos inicio.png e modulo-0.png a modulo-6.png seguem a ordem acima. build.png, privacidade.png e avancado.png mostram páginas secundárias. minimo.png, compacto.png, expandido.png e detalhes.png formam a sequência do painel. As imagens registram o trecho visível da tela. O ensaio usa toque programático em controles e o mesmo perfil de emulador nas duas versões. Faltam provas em densidades diferentes, aumento de fonte, contraste, ajustes de transparência em uso e interferência sobre áreas jogáveis.

## Leitura de desempenho

O ensaio de captura usa o texto VICTORY e confirma a transição de estado no painel. O log registra o intervalo entre Start process bitmap e OCR process succeeded do PipelineManager, incluindo trabalho que pode concluir após o orçamento do quadro. O teste aceita reconhecimento eventual. Esse intervalo não mede o tempo para uma compra válida aparecer. A média dos dois ciclos de e3a53f1 foi 3.661,5 ms, acima dos 2.641 ms da V0.20 e abaixo dos 4.127 ms da V0.19. São poucas amostras em máquinas distintas. Não é possível atribuir a diferença ao cache de OCR nem afirmar ganho sustentado.

## Rodada final • a23942d

Todos os 15 testes instrumentados passaram em cada emulador em modo avião, sem erros ou omissões. A etapa opcional de certificado persistente ficou desativada. A revisão visual confirmou o painel horizontal em quatro estados sobre uma Activity de teste identificada, com a compra sintética Dagger. Os controles de pausa e encerramento ficam no fim da rolagem. Ícones de equipamento dependem da arte observada e estão ausentes nesta entrada sintética. Os arquivos originais de tela ficam nos artefatos temporários do GitHub.

| Ambiente | Capturas revisadas | Exibição da página na navegação | Exibição ao iniciar o teste de captura | OCR |
|---|---|---:|---:|---:|
| Android 10 | [15 PNG](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49819393228/artifacts/17011056082) · [Hashes](evidencias/v21/telas-29.sha256) | 1.122 ms | 387 ms | 3.365 ms |
| Android 15 | [15 PNG](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49819393228/artifacts/17008589558) · [Hashes](evidencias/v21/telas-35.sha256) | 1.230 ms | 211 ms | 2.501 ms |

O [registro de abertura](evidencias/v21/abertura.json) mede a exibição da Activity pelo sistema durante os testes. Não isola uma inicialização fria. O OCR teve um ciclo completo em cada emulador, sem eventos órfãos. A média de 2.933 ms ficou acima da meta de 1.000 ms. A diferença entre rodadas reforça a necessidade de várias medições físicas. O desempenho e a precisão de leitura de placares reais continuam sem validação.
