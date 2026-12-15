# Catálogo opcional de estatísticas e ensaio local

O APK de teste contém a base comunitária de 23/11/2026. O arquivo [estatisticas-2026-12-14.tsv](estatisticas-2026-12-14.tsv) atualiza somente registros C, Y e builds B do tipo played e guide. A data mostrada após a importação se refere à atualização das estatísticas. Os atributos, receitas, habilidades, descrições e a build curada de Barats foram preservados. O mapeamento visual continua o do APK. Não há certificação de patch.

A origem é [statistics.json](https://github.com/achedon12/mlbb/blob/f87524ba1b0af913142fd9f88c5251838326c019/src/data/game/statistics.json) com [sincronização de 14/12/2026](https://github.com/achedon12/mlbb/blob/f87524ba1b0af913142fd9f88c5251838326c019/src/data/game/sync.json). São mantidas a [atribuição e licença CC BY-SA dos dados derivados](../updates/v0_13/DATA_ATTRIBUTION.md). O SHA-256 do TSV é `4a6016102e4463a8504eaecdddaa5ca1fb41d9cf3c687ece8d140699b1db8129`.

## Importação

Primeiro teste o catálogo original. Depois, em cada edição, abra as configurações, escolha **Importar catálogo TSV**, selecione o arquivo e aguarde a confirmação. Force a parada nas configurações do Android e reabra. Registre o catálogo em cada ensaio. **Restaurar catálogo anterior** permite desfazer a importação após reiniciar o app. A leitura no JVM foi verificada. O seletor de arquivos e a persistência no celular aguardam ensaio.

## Reprodução

Na raiz do ZIP materializado, com GRADLE_HOME apontando para uma distribuição do Gradle 8.9, rode os comandos abaixo. No checkout Git, passe a pasta materializada no lugar do ponto. A primeira etapa exige rede e confere o identificador Git do arquivo obtido. O arquivo de destino precisa ser novo.

```bash
python3 validacao/atualizar_estatisticas.py . /tmp/catalogo-reproduzido.tsv
cmp /tmp/catalogo-reproduzido.tsv validacao/estatisticas-2026-12-14.tsv
bash validacao/rodar_jvm.sh .
python3 -m pytest -q validacao
```

O ensaio JVM chama o leitor e o motor usados no Android. Para cada herói inclui três situações artificiais de regressão, com inventário desconhecido, saldo zero e seis componentes iguais. Verifica rótulos, elegibilidade de compra imediata e consumo de componentes com seis posições ocupadas. O inimigo é o próximo nome na ordem alfabética com Blade Armor. Esta amostra não cobre todas as combinações nem avalia qualidade tática ou precisão visual. Tempos incluem aquecimento de JVM e excluem projeção, OCR e painel.

## Divergências conferidas

- [Vale no MLBB.io](https://mlbb.io/en/hero/vale) traz 15 e [MLBBmeta](https://mlbbmeta.com/hero/Vale/) traz 50 para defesa mágica final. Não há consenso.
- [Zetian no MLBBmeta](https://mlbbmeta.com/hero/zetian/) traz 165 de ataque físico final. [MLBB.io](https://mlbb.io/en/hero/zetian) não confirmou esse campo.
- [MLBB Hub](https://mlbbhub.com/patch-notes) identifica 2.2.23 no servidor original e separa o servidor avançado. [MLBBDex](https://mlbbdex.com/en/items/lantern-of-hope) rotula a página de Lantern of Hope como 2.2.32 e a associa a Floryn. O [guia oficial](https://www.mobilelegends.com/en/hero) não forneceu dados estáticos suficientes para reconciliar essas versões. Não transpor mudanças do servidor avançado para partidas públicas.
