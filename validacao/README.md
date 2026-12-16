# Reprodução do SME

Execute na raiz da árvore materializada. O pacote do Gradle 8.9 inclui o compilador Kotlin usado pelo ensaio independente. O diretório de evidências deve aceitar gravação. Faça uma cópia se quiser preservar os tempos originais.

```bash
python3 -m pytest -q tools/tests validacao
python3 tools/audit_visual_catalog.py android-app/app/src/main/assets
GRADLE_HOME=/caminho/gradle-8.9 bash validacao/rodar_jvm.sh .
```

RegressaoBase verifica três condições de compra por herói. Perfis gera os índices em TSV e testa igualdade depois de reabrir o cache em 133 composições. Cenarios aplica três políticas aos casos A–J. Esses testes não usam imagens ou serviços. As condições e as limitações estão no [relatório estratégico](../ESTRATEGIA.md).

Consulte o [ensaio físico](../VALIDACAO_ANDROID.md) e a [interpretação dos diagnósticos](../DIAGNOSTICS.md) para medir o aparelho. Mantenha as capturas de avaliação separadas das usadas para ajustar regiões e limiares.

Progressao avalia sete momentos por combinação de herói e rota, aplicando compras simuladas aos inventários seguintes. Grava progressao.tsv e progressao.txt. Se houver falha, consulte o segundo arquivo para localizar a asserção.

## Revisão 0.20

Execute em cópia descartável. O roteiro substitui arquivos de evidência. Para comparar a V0.19, use as fontes Android de 02fa4b3 com Auditoria20.kt e Independente.kt desta revisão, omitindo Collective20, Cobertura20 e Busca20 do comando do compilador. IndependenteKt sem argumento adicional executa a série inicial e com o argumento final executa a reserva de 12 casos. Os scripts de comparação não usam modelos remotos nem alteram os pesos do aplicativo.

Para auditar os tempos, extraia os três artefatos de uma mesma execução em subpastas resultados, API-29 e API-35. Use `python validacao/resumo_ci.py PASTA > resumo.json`. O script emparelha início e sucesso do PipelineManager pelo processo e conta eventos sem par. A medição cobre somente o processamento registrado no logcat. O script de campo segue o manifesto em VALIDACAO_ANDROID.md.
