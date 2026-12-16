## V0.22

[Configuração e privacidade do diário de campo](CAMPO22.md) · [Resultados de testes](TEST_REPORT.md). Os detalhes históricos seguem abaixo.

# Diagnóstico

Abra **Diagnósticos**, toque em **Atualizar** e, para guardar a evidência, toque em **Exportar JSON**. Use o arquivo exportado logo após reproduzir a falha. O relógio do Android é registrado em UTC para os horários absolutos. As latências usam relógio monotônico.

| Campo | Interpretação |
| --- | --- |
| `captura`, `servico_ativo`, `permissao_*` | Estado do serviço e autorizações vigentes |
| `resolucao`, `ultimo_quadro_utc`, `quadros_recebidos` | Resolução da superfície de entrada, horário do último quadro amostrado pelo diagnóstico e contador recebido |
| `quadros_analisados_tentativas`, `quadros_processados`, `quadros_fora_do_prazo` | Tentativas com MLBB em foco, resultados locais publicados e leituras descartadas por terem mais de 1 s na publicação |
| `latencia_entrega_ms`, `entregas_acima_da_meta`, `entrega_visual_sem_medicao` | Latência da última confirmação gráfica, confirmações acima de 1 s e publicações sem confirmação medida. O contador de análises avança quando o resultado é publicado. |
| `latencia_local_ms`, `latencia_maxima_ms`, `ultima_latencia_fora_do_prazo_ms` | Latência de publicação local, máximo dessa latência e idade da última leitura descartada por atraso, em milissegundos |
| `ultimo_intervalo_local_ms`, `maior_intervalo_local_ms` | Intervalos observados entre inícios de análises na mesma sequência |
| `processamento_ms`, `entrega_visual_sem_medicao` | Tempo da etapa local e quantidade de entregas em que o Android não ofereceu a confirmação de renderização |
| `quadros_validos`, `quadros_descartados`, `quadros_duplicados` | Validade do conteúdo, descarte e duplicação. Um quadro válido também pode ser descartado por atraso |
| `reconhecimentos_completos`, `reconhecimentos_parciais`, `invalidacoes`, `erros` | Cobertura do placar entregue, invalidações e erros da captura/análise |
| `ocr`, `placar_atual`, `idade_observacao_ms` | Volumes de elementos/texto lido, confirmação no quadro atual e idade da observação |
| `jogadores`, `slots`, `distancia_retrato`, `margem_retrato` | Estado reconhecido. Distância menor e margem maior favorecem um candidato no detector. São escores do algoritmo |
| `base`, `justificativa_base`, `ultimo_erro` | Última recomendação, justificação local, erro registrado |

O diagnóstico copia apenas campos selecionados. A exportação exclui imagens, OCR bruto, nomes de conta, identificadores de conta, URLs e credenciais. A área **Testar reconhecimento com print** exporta uma sequência de leituras do mesmo analisador local que pode ser comparada com a verdade de campo usando o script de pontuação.

## Distribuições por sessão na versão operacional de teste

Acesse Diagnóstico da captura e exporte um JSON após cada cenário. A partir da raiz do código entregue, execute em Python 3.

```sh
python3 validacao/conferir.py mlbb-diagnostico.json --commit f5a184cf096700ff60968457e69cce390864992f
```

O resumo separa processamento, publicação, intervalo entre tentativas, entrega confirmada pelo Android e resultados expirados. Cada janela registra n e percentis p50, p95 e p99 pelo posto mais próximo superior nas últimas 300 amostras. O máximo cobre a sessão inteira. A entrega mede submissão de quadro pelo Android. A janela de publicação inclui apenas leituras aceitas. Verifique os descartes e entregas sem medição antes de interpretar percentis. Usar somente o p95 pode esconder congelamentos. A ausência de alertas não aprova uma sessão.

Para comparar aparelhos, guarde resultados separados por sessão e versão. Não some nem tire médias de percentis. O resumo usa apenas contadores e tempos. Examine os JSONs originais e o conteúdo visual antes do compartilhamento.

## Campos SME

- `memoria` registra RAM, disco, cálculo ou espera. `motor` identifica a política. `historico` registra até doze transições locais. Uma mudança observada de slot não prova venda ou compra.
- `etapas_us` usa microssegundos. A preparação inclui aquisição após o relógio de referência, conversão e verificações anteriores à análise. OCR e visão com consolidação temporal são medidos à parte. O total de decisão já inclui as subetapas, que não devem ser somadas novamente. A consulta mede leitura e validação do arquivo. A simulação com ranking inclui a gravação nos casos novos. Leituras da RAM não executam essas etapas. Telas especiais podem não produzir todos os campos.
- `utilidade` registra as parcelas do candidato em centésimos de ponto, na ordem afinidade, composição, prioridade, build, economia, contribuição aliada, urgência, custo da passiva sem alvo e cenário Breaker. O sinal # precede o total local. O arredondamento por parcela pode diferir do truncamento do total. A margem local compara com o primeiro outro candidato viável. A pontuação de rota inclui planejamento. A margem de rota usa a melhor sequência retida que começa com outra compra. Se todas começam pelo mesmo objetivo, aparece n/d.
- `ameacas` lista prioridades e sinais de composição. Distância e margem dos descritores são heurísticas. Nomes de heróis e identificadores temporários das linhas podem aparecer nos JSONs. O resumo de conferir.py não copia esses campos.

## Medições da V0.20

`primeira_decisao_ms` mede desde o início da sessão até a primeira entrega com jogador próprio, inventário completo, objetivo e linha atual de um rival. O valor inclui o tempo até o usuário abrir o placar. `decisao_exibida` registra a distribuição da latência por quadro com esses requisitos e confirmação de exibição. A ausência desses campos indica que não foi observada uma entrega qualificável. Um resultado exibido ainda requer conferência com a anotação. Em `etapas_us`, o tempo de espera de OCR inclui o trabalho visual simultâneo. A métrica `quadro_com_decisao_us` é anterior à renderização.
