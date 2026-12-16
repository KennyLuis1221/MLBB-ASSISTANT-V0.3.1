# Matriz de qualidade • Buildmaster 0.21

VERDE indica aprovação na prova descrita. AMARELO indica evidência parcial. VERMELHO indica falha, falta de implementação ou bloqueio de validação.

| Dimensão | Estado | Evidência e limite |
|---|---|---|
| Implementação da compra | VERDE | [1.148 estados](evidencias/v21/progressao.txt), cotação, saldo, componentes e espaço no modelo local |
| Planejamento da build | AMARELO | [27 recortes](evidencias/v21/busca.tsv) coincidiram com a busca ampliada. Fora desses recortes há poda e conflitos heurísticos |
| Cobertura do conhecimento | AMARELO | 134 heróis, 564 entradas de habilidade e 102 equipamentos. Dori parcial e uma etapa sem identidade |
| Passivas | AMARELO | [60 itens com efeitos específicos, 54 com diferença de nota, 8 com troca de compra](evidencias/v21/efeitos.tsv). Não há cobertura completa por gatilho |
| Coletivo e prioridades | AMARELO | [Sinais, duplas e trios](evidencias/v21/matriz.tsv) testados. Pesos e disponibilidade de habilidades sem aferição competitiva |
| Simulação matemática | AMARELO | Eventos condicionais, dano, escudo e defesa. Faltam fórmulas e sequências temporais completas |
| Persistência e repetibilidade | VERDE | [1.800 consultas](evidencias/v21/sequencia.txt), reabertura, expiração e invalidação pela versão dos dados |
| Qualidade estratégica | AMARELO | [11 de 12 nos casos novos](V021.md). Empate com 20.1, erro com Layla e regressão histórica com Kagura frente a 19.2 |
| Testes automatizados | VERDE | [35 verificações](evidencias/v21/matriz.tsv), repetição e [suíte Android](TEST_REPORT.md) |
| Integração da captura em emulador | VERDE | [Projeção consentida, OCR controlado, pausa, retomada e encerramento](TEST_REPORT.md) |
| Interface | AMARELO | Grade adaptável, formulários e painel testados. Tradução incompleta, acessibilidade parcial e telas dependentes de mídia pendentes |
| Identificação visual | AMARELO | [133 de 134 retratos e 90 rótulos de itens](evidencias/v21/visual.json). Sem descritor de Dori |
| Precisão visual em partida | VERMELHO | Faltam partidas anotadas, inclusive skins, kits variáveis, slots, ouro e troca de equipamento |
| Desempenho do núcleo | VERDE | [Tempos JVM](evidencias/v21/tempos.tsv) na carga ensaiada. Não incluem câmera, captura ou renderização |
| Ciclo completo em até 1 segundo | VERMELHO | Os ensaios de OCR não demonstraram o prazo. [Resultados](TEST_REPORT.md) |
| Operação física | VERMELHO | Sem smartphone HyperOS, sessão longa, bateria, temperatura, impacto no jogo ou medição de sobreposição no mapa |
| Privacidade do APK | VERDE | [Manifesto do APK](evidencias/v21/apk/permissoes.txt) sem permissões de rede. Serviço privado no manifesto de origem |
| Assinatura para atualizações | AMARELO | [Certificado verificável](evidencias/v21/apk/assinatura.txt). A opção manual de chave persistente requer configuração e ensaio de atualização |
| Uso em partidas públicas | VERMELHO | Permissibilidade da sobreposição não estabelecida. Usar apenas em ambientes autorizados |

Para auditar use o [roteiro de reprodução](validacao/README.md) e o [protocolo de campo](VALIDACAO_ANDROID.md).
