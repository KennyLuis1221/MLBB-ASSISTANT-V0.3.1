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
