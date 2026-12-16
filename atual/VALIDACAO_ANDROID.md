# Validação em Android real

Use dois aparelhos com proporções diferentes, um com Android 10 a 13 e outro com Android 14 ou superior. Registre modelo, API, resolução, build, commit, patch do MLBB e idioma. Colete 60 sequências autorizadas com ao menos três quadros úteis por sessão. Reserve partidas distintas para treino, calibração e avaliação. Execute 30 minutos por dispositivo. Inclua modos, fases, skins e equipamentos diferentes e informe as classes sem amostra. Os limiares completos estão nos [critérios de aceitação](ACCEPTANCE_CRITERIA.md).

1. Instale Buildmaster-Mobile-0.22.0.apk. O identificador é `com.mlbb.assistant.validation`. Confira o certificado e siga a seção de instalação segura antes de atualizar.
2. Na tela inicial toque em **Iniciar painel flutuante**. Autorize sobreposição e acesso de uso. Recuse a primeira solicitação de captura e confirme o aviso. Tente novamente e autorize. No Android 14 ou superior, selecione apenas MLBB quando essa opção for oferecida.
3. Abra o placar em treino ou replay autorizado. Deixe o painel compacto fora dos retratos e itens. Calibre placar, slot vazio e saldo da loja com prints da sessão de calibração quando necessário. Verifique primeiro o herói próprio automático. Registre separadamente a tentativa com indicação manual de herói.
4. Colete o placar com posições diferentes, retrato ilegível, duplicatas de herói, slots vazios e ilegíveis, compra, venda e troca de equipamentos. Inclua os casos de seis slots ocupados, saldo baixo, evolução e ausência temporária do placar. Abra o HUD e a loja para verificar a atualização de relógio e saldo.
5. Teste pausa, rotação, saída e retorno do MLBB, parada pela notificação, interrupção inesperada, retorno ao lobby, overlay encobrindo uma área e reinício de partida. Exporte o diagnóstico de cada transição. Sinalize explicitamente quando o sistema ocultar conteúdo.
6. Ative modo avião antes de abrir o app e use o leitor de replays autorizado sem rede. Para testar o jogo ao vivo, respeite a conexão exigida pelo jogo. Registre os cenários em separado. Confirme que o Buildmaster não pede conexão.
7. Registre a tela e exporte o diagnóstico após cada sessão. Compare latência e cadência a 1.000 ms. Registre PSS com `adb shell dumpsys meminfo com.mlbb.assistant.validation`, CPU com `adb shell top -b -d 1 -n 30` e crashes com `adb logcat -d -b crash`. Anote consumo, temperatura, ANR, dispositivo e condições da partida. Uma execução sem medição de renderização deixa o prazo pendente.

## Replay e manifesto

Em **Configurações → Testar reconhecimento com capturas**, selecione as imagens na ordem temporal ou um vídeo de até cinco minutos. Exporte o JSON de replay. A numeração dos quadros começa em 1. Para imagens selecionadas, o replay usa intervalos de 1.000 ms. Use vídeo para preservar o tempo decodificado. Rejeite uma alegação de diversidade baseada em quadros visualmente equivalentes.

O manifesto é uma lista de registros. Os caminhos são relativos ao manifesto. O JSON anotado precisa usar a mesma partida e quadro declarados no registro.

```json
[
  {
    "partida": "sessao-01",
    "quadro": 3,
    "conjunto": "avaliacao",
    "origem": "aparelho-A e patch anotado",
    "modo_heroi": "automatico",
    "esperado": "anotacoes/sessao-01-q3.json",
    "observado": "replays/sessao-01.json"
  }
]
```

Use `treino`, `calibracao` ou `avaliacao` em `conjunto`. O JSON anotado contém `partida`, `quadro`, `placar` booleano e `jogadores` como lista de linhas. Cada entrada descreve índices `lado_indice` de 0 a 1 e `linha_indice` de 0 a 4, `jogador_id` anônimo e constante na partida, `equipe`, `heroi`, `ouro`, `kda`, `nivel` e `slots` quando observáveis. Os slots são uma lista com `slot` de 1 a 6, `estado` e `item` quando confirmado. Use `ITEM_CONFIRMED` com o nome canônico, `EMPTY_CONFIRMED` quando vazio comprovado e `UNREADABLE` quando ilegível. Use os tipos exportados pelo aplicativo e preencha `tempo_partida` e `heroi_proprio` no nível superior quando legíveis. Uma tela sem placar tem `placar` igual a falso e lista de jogadores vazia.

```bash
python tools/score_real_captures.py manifesto.json > metricas.json
```

Envie os JSONs, o manifesto e as amostras autorizadas relevantes. O replay exercita reconhecimento local. O teste ao vivo mede adicionalmente captura, entrega ao painel, estabilidade e integração do APK.

## Instalação segura e coleta adicional

1. Extraia o pacote do APK em uma pasta vazia. Confira COMMIT.txt e execute `sha256sum -c SHA256SUMS.txt`. No Windows, use `Get-FileHash -Algorithm SHA256 caminho.apk` para o arquivo. Compare com o relatório da mesma execução.
2. Compare o certificado com `apksigner verify --verbose --print-certs caminho.apk`. Para verificar a versão instalada, obtenha o caminho com `adb shell pm path com.mlbb.assistant.validation`, copie o base.apk com adb pull e verifique o certificado.
3. Se houver conflito de assinatura, preserve a instalação anterior. Use outro aparelho sem o pacote instalado. Se a remoção for indispensável, primeiro exporte os dados disponíveis, anote calibrações e confirme que aceita perder os dados privados daquela instalação. Evite desinstalar automaticamente. O certificado debug pode mudar entre execuções.
4. No Xiaomi/HyperOS registre versão, restrição de bateria e permissão de janela flutuante. Comece com configurações padrão. Teste bloqueio, desbloqueio, interrupção de projeção, multitarefa e retorno. Registre cada mudança de permissão separadamente. Não contorne uma recusa de captura do sistema.
5. Confira o texto de seleção manual e destaque visual separadamente. Faça uma compra em treino, feche e reabra a loja, cubra o saldo e verifique se o valor anterior deixa de autorizar a compra. Alterne entre o placar e HUD e confira a indicação de dados anteriores.
6. Para a triagem de campo, verifique `partidas_com_tres_quadros` e a diversidade das origens. `itens` inclui vazios. `equipamentos_ocupados` mede os slots anotados com equipamento. Cruze com `itens_falsos_em_vazios` e `itens_atribuidos`. Nenhum indicador isolado certifica a meta.

## Medições físicas

Conecte um aparelho autorizado com a depuração USB habilitada e mantenha os arquivos de diagnóstico no computador de teste. O assistente precisa estar em primeiro plano ou capturando. O script abaixo requer ADB no PATH. O parâmetro opcional `--serial` seleciona o dispositivo. O destino deve ser novo.

```bash
python3 validacao/medir_android.py aparelhoA-sessao01.csv --minutos 30 --intervalo 30
```

O CSV filtra o processo do assistente e guarda apenas tempo, PSS em KiB, CPU, carga, temperatura da bateria e estado térmico informado pelo sistema. Campo vazio indica métrica indisponível. A temperatura da bateria não é temperatura da CPU. Verifique se o cabo está carregando o aparelho antes de interpretar o consumo. Para medir impacto no jogo, repita o mesmo replay com painel desligado e ligado, fixando brilho, FPS, qualidade, rede e condições térmicas. Registre o contador visível de FPS quando disponível. Não atribua variações de uma rodada à captura sem repetição.

Verifique a persistência em duas aberturas com o mesmo replay. No diagnóstico, compare decisão e origem da memória. Faça uma cópia das evidências antes de restaurar um catálogo. Confira nova consulta após alteração do conhecimento. A tela minimizada retorna ao compacto por toque e o cabeçalho permite arrastar o painel. Não compartilhe identificadores pessoais, capturas ou notificações de terceiros sem autorização.

### Interpretação das métricas

Declare `modo_heroi` por quadro como `automatico` para o replay sem indicação ou `manual` para uma seleção assistida. Sem essa declaração a medição fica em `heroi_proprio_indefinido`. Só `heroi_proprio` mede a meta automática. O avaliador depende da declaração correta de quem coleta.

Use as métricas de `deteccao_itens` para avaliar identificações, incluindo falsos positivos em vazios. A linha de confusão de vazio representa alarmes falsos. `associacao_completa` mede pelo recall a fração de equipamentos ocupados com item, posição, equipe, herói e identidade corretos. Examine também `sem_anotacao_de_dono` antes de aceitar o resultado. Os totais antigos de slots incluem vazios. A lista `sem_amostra` usa os descritores desta distribuição.

## Adições da versão 0.20

Priorize um Xiaomi ou Redmi com HyperOS. Exporte o diagnóstico após cada mudança relevante e registre o horário de abertura do placar. O campo primeira_decisao_ms conta desde o início da sessão, incluindo o tempo até abrir a tela. O campo decisao_exibida mede do quadro ao retorno de renderização, com placar atual, herói próprio, inventário completo, decisão e adversário presente. Confira se a decisão está correta nas anotações. Registre também sessões sem leitura útil.

Execute `python validacao/campo20.py manifesto.json > campo.json` para medir associação dos slots 1 a 6 e mudança observada entre anotações do mesmo jogador. Ausência de amostra produz valor nulo. Saldo é opcional na anotação. O replay atual não exporta esse valor isolado e a medição automatizada registra abstenção quando só há o valor esperado. Confronte manualmente com o saldo exibido na loja. A troca de conteúdo em um slot não comprova a causa da mudança.

## Campanha 0.22

Priorize Xiaomi e Redmi com HyperOS. Repita o mesmo replay com o painel desligado, minimizado, compacto e expandido. Alterne a ordem e mantenha iguais brilho, temperatura inicial, modo de economia e resolução. Registre o tamanho, a opacidade e o canto de abertura. Arraste o painel para fora de mapa, controles e loja. Aplique toque longo para minimizar e toque curto para restaurar. Compare permissões e recortes antes e depois de bloquear a tela. Anote cada interferência nos comandos.

Use apenas material autorizado. Remova nomes e identificadores antes de compartilhar qualquer diagnóstico. Sem aprovação para sobreposição, mantenha a avaliação no replay local. Na exportação, identifique o tempo de primeira captura válida, primeira identificação de jogador, leitura dos seis slots, confirmação de saldo, primeira compra válida e apresentação efetiva da recomendação. Conte omissões junto com os falsos positivos e reporte cobertura por classe. Meça quadros lentos, memória, CPU, bateria e temperatura com e sem o painel. A referência de 1.000 ms abrange todo o ciclo, inclusive espera e renderização.
