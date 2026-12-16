## 0.22.0 • SME 22.0 e validação de campo

- Priorização de barragens e picos mágicos, penalidade de conflitos e simulação condicional.
- Cobertura por jogador, atualização seletiva de OCR, novos controles de painel e arte inicial.
- Diário privado, anotação, prévia, ZIP local e análise offline.
- Cálculo incremental do resumo do catálogo após falha de memória na API 29.
- [Relatório](V022.md) e [protocolo físico](CAMPO22.md).

## 0.21.0 • Buildmaster Mobile

- Início com arte original, grade responsiva, consentimento separado e biblioteca pesquisável. Controles de tamanho, lado e opacidade do painel.
- Conhecimento suplementar, Dori parcial, 28 referências de formas e regras versionadas para os 102 registros de equipamento.
- Ameaças combinadas, proteção aliada, novas opções durante o planejamento e duas ativações manuais no simulador.
- Reutilização restrita a entradas OCR idênticas, proteção de coordenadas duplicadas e validação de estados contraditórios.
- Verificação de capturas em emulador, distribuição de fontes materializadas e opção de certificado de validação em execução manual.
- [Resultados e limitações](V021.md) · [Ensaios Android](TEST_REPORT.md)

# Mudanças da V0.20.0

- 16aaf19 introduziu os perfis das duas equipes, a prioridade contínua, o inventário projetado por nó, GZIP e execução concorrente de leitura visual com OCR.
- 8fbe8f7 ampliou o catálogo de padrões, diferenciou rotas pelo primeiro objetivo, reaproveitou projeções econômicas, alternou a leitura de relógio e acrescentou medição de decisões exibidas.
- A revisão de validação acrescenta novos confrontos reservados, comparação exata em conjuntos reduzidos e avaliação por posição. [Resultados e pendências](V020.md).

# 0.19.0 • Mudanças e correções

## Retomada da validação 0.19.0

O avaliador separa herói automático, manual e sem origem declarada. Desconta vazios corretos da detecção de equipamentos, contabiliza falsos positivos e informa classes sem amostra e associações sem anotação de dono. O APK permanece o da execução 49545021725.


A branch parte de 8de8df9, posterior à referência de995d6. O histórico da V0.18 permanece preservado. Nenhum serviço externo foi alterado.

- d5c2b45 recuperou a árvore materializada e separou os documentos históricos.
- 2e11f32 unificou a compilação offline, retirou caminhos de análise remota, permissões de rede e rotinas de implantação da árvore ativa.
- 93bd802 integrou conhecimento local, análise coletiva, reavaliação de compras, cache persistente e painel reduzido.
- 7f2ccd8 refinou o cálculo de pressão, defesa e ganho marginal. O fluxo de teste em modo avião foi adaptado às restrições de broadcast do Android.
- 6d20657 tratou OCR lento observado no emulador. A conferência de bordas limita o reaproveitamento de rótulos a telas visualmente estáveis. Resultados de valores e inventários atrasados são descartados.
- f5a184c evitou a abertura de uma segunda instância quando o próprio aplicativo fornece a imagem autorizada. O estado ocupado do leitor passou a ser informado separadamente das exceções.

Confira as [limitações abertas](TEST_REPORT.md) antes de instalar.
