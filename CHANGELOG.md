# 0.19.0 • Mudanças e correções

A branch parte de 8de8df9, posterior à referência de995d6. O histórico da V0.18 permanece preservado. Nenhum serviço externo foi alterado.

- d5c2b45 recuperou a árvore materializada e separou os documentos históricos.
- 2e11f32 unificou a compilação offline, retirou caminhos de análise remota, permissões de rede e rotinas de implantação da árvore ativa.
- 93bd802 integrou conhecimento local, análise coletiva, reavaliação de compras, cache persistente e painel reduzido.
- 7f2ccd8 refinou o cálculo de pressão, defesa e ganho marginal. O fluxo de teste em modo avião foi adaptado às restrições de broadcast do Android.
- 6d20657 tratou OCR lento observado no emulador. A conferência de bordas limita o reaproveitamento de rótulos a telas visualmente estáveis. Resultados de valores e inventários atrasados são descartados.
- f5a184c evitou a abertura de uma segunda instância quando o próprio aplicativo fornece a imagem autorizada. O estado ocupado do leitor passou a ser informado separadamente das exceções.

Confira as [limitações abertas](TEST_REPORT.md) antes de instalar.
