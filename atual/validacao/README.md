# Reprodução do SME

Execute na raiz da árvore materializada. O pacote do Gradle 8.9 inclui o compilador Kotlin usado pelo ensaio independente. O diretório de evidências deve aceitar gravação. Faça uma cópia se quiser preservar os tempos originais.

```bash
python3 -m pytest -q tools/tests validacao
python3 tools/audit_visual_catalog.py android-app/app/src/main/assets
GRADLE_HOME=/caminho/gradle-8.9 bash validacao/rodar_jvm.sh .
```

RegressaoBase verifica três condições de compra por herói. Perfis gera os índices em TSV e testa igualdade depois de reabrir o cache em 134 composições. Cenarios aplica três políticas aos casos A–J. Esses testes não usam imagens ou serviços. As condições e as limitações estão no [relatório estratégico](../V021.md).

Consulte o [ensaio físico](../VALIDACAO_ANDROID.md) e a [interpretação dos diagnósticos](../DIAGNOSTICS.md) para medir o aparelho. Mantenha as capturas de avaliação separadas das usadas para ajustar regiões e limiares.

Progressao avalia sete momentos por combinação de herói e rota, aplicando compras simuladas aos inventários seguintes. Grava progressao.tsv e progressao.txt. Se houver falha, consulte o segundo arquivo para localizar a asserção.

## Revisão 0.20

Execute em cópia descartável. O roteiro substitui arquivos de evidência. Para comparar a V0.19, use as fontes Android de 02fa4b3 com Auditoria20.kt e Independente.kt desta revisão, omitindo Collective20, Cobertura20 e Busca20 do comando do compilador. IndependenteKt sem argumento adicional executa a série inicial e com o argumento final executa a reserva de 12 casos. Os scripts de comparação não usam modelos remotos nem alteram os pesos do aplicativo.

Para auditar os tempos, extraia os três artefatos de uma mesma execução em subpastas resultados, API-29 e API-35. Use `python validacao/resumo_ci.py PASTA > resumo.json`. O script emparelha início e sucesso do PipelineManager pelo processo e conta eventos sem par. A medição cobre somente o processamento registrado no logcat. O script de campo segue o manifesto em VALIDACAO_ANDROID.md.

## Revisão 0.21

Use a raiz do clone e uma cópia das evidências para não substituir medições. O primeiro comando desta página executa os testes Python. O segundo verifica os descritores da base antiga. Execute também `python3 validacao/visual21.py` para incluir Dori. O terceiro compila e executa os ensaios offline. Matriz21 registra cada condição em matriz.tsv. Qualquer false exige investigação mesmo que o processo tenha retornado sucesso. Efeitos21 mede a remoção de efeitos em 134 situações. Tempos21 informa microssegundos. A regressão de 399 casos lê deliberadamente o TSV original.

Com as revisões 02fa4b3, 8fbe8f7 e e3a53f1 disponíveis em um clone Git, execute `GRADLE_HOME=/caminho/gradle-8.9 bash validacao/versoes21.sh`. Os três arquivos reserva são gerados com as mesmas entradas. As colunas finais listam fixa, contagem e política, primeiro os itens e depois os acertos. Para obter tempos de abertura da Activity quando houver registro, rode `python3 validacao/telas21.py PASTA` na mesma estrutura de artefatos de resumo_ci.py.

## V0.22

As saídas atuais de rodar_jvm.sh ficam em evidencias/v22. Para comparar as quatro revisões use um clone Git completo da branch codex/buildmaster-v022 e execute `GRADLE_HOME=/caminho/gradle-8.9 bash validacao/versoes22.sh`. Cada revisão usa os próprios dados. O ZIP materializado contém os resultados e não inclui o banco de objetos Git. Consulte [V022](../V022.md). Para uma sessão exportada use `python3 validacao/relatorio22.py teste.zip`.
