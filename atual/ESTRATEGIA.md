## V0.22

[SME 22.0, ensaios comparativos e divergências](V022.md). A seguir, histórico.

> Histórico da V0.19. Consulte [o relatório da V0.21](V021.md) e [a validação Android](TEST_REPORT.md) para os resultados atuais.

# Qualidade estratégica da política SME 19.2

**O que foi demonstrado** — o motor distingue ameaças de pesos diferentes, considera equipamento e contexto aliado e preserva restrições de compra nos casos executados. Não há evidência de impacto em vitórias nem de superioridade geral da política. Os testes são cenários controlados de engenharia, sem partidas reais anotadas por especialistas independentes.

## Cenários de referência

[Entradas executáveis](validacao/Cenarios.kt) · [Saídas, justificativas e utilidade](evidencias/cenarios_A_J.tsv) · [Asserções Kotlin](android-app/app/src/test/java/com/mlbb/assistant/StrategicMemoryTest.kt)

A primeira referência fixa usa o primeiro equipamento da build jogada de maior frequência do grupo all. A segunda conta votos por classe, explosão mágica, regeneração ou compra de armadura e resolve empates por ordem alfabética. Ambas são comparadores limitados. O SME usa o mesmo catálogo. Os nomes abaixo são resultados separados por caso.

| Caso e objetivo | Fixa | Contagem | SME | Interpretação |
|---|---|---|---|---|
| A. Priorizar ameaça econômica | Windtalker | Blade Armor | Valkyrie's Shield | Eudora tem 12.000 de ouro e nível 14. Layla tem 5.000 e nível 9. Os outros quatro estão em 2.000 e nível 7. A urgência favorece proteção mágica |
| B. Enfrentar cura | Windtalker | Sea Halberd | Sea Halberd | Estes e Floryn fornecem sinais de sustentação, sem aplicador aliado observado |
| C. Duas defesas físicas | Windtalker | Malefic Roar | Malefic Roar | É a armadura observada de Tigreal e Atlas que ativa a resposta |
| D. Preservar a função de Gusion | Genius Wand | Blade Armor | Holy Crystal | O comprador mantém dano mágico diante dos quatro atiradores com pouca vantagem |
| E. Ameaça mágica fraca | Windtalker | Valkyrie's Shield | Berserker's Fury | Layla mantém o caminho ofensivo diante de Eudora com pouca economia |
| F. Mesma ameaça, vantagem alta | Windtalker | Valkyrie's Shield | Valkyrie's Shield | A prioridade muda sem exigir vários magos e ignora o bônus de continuidade |
| G. Possível cobertura aliada | Windtalker | Sea Halberd | Berserker's Fury | Nana com Glowing Wand reduz a necessidade de duplicar anti-cura. Não se presume aplicação permanente |
| H. Compra inimiga | Windtalker | Sem voto → Malefic Roar | Berserker's Fury → Malefic Roar | Tigreal adquire Blade Armor. A proteção física observada altera o resultado |
| I. Inventário incompleto | Windtalker | Sem voto | Berserker's Fury provisório | A consulta manual admite estudo por perfil sem autorizar compra. Ao vivo, sem adversário ou sem herói próprio, o painel aguarda leitura |
| J. Invariância à ordem | Windtalker | Blade Armor | Valkyrie's Shield | Inverter os cinco adversários de A mantém a decisão. É uma verificação da mesma situação, não outra partida |

Na calibração, a primeira versão mantinha Sea Halberd em G. A versão atual considera oportunidade de aplicação e redundância. Ao restringir o bônus prioritário à vantagem relativa, a resposta de H passou temporariamente a Malefic Gun. Ambos oferecem penetração. A política final passou a considerar o ganho condicional de Breaker de Malefic Roar com base na defesa adicional dos itens em vez de escolher somente pela categoria. Essas escolhas foram calibradas com os próprios casos de referência. É necessário avaliar novos casos sem ajustar a política durante a medição.

## Como a decisão é calculada

1. O catálogo normaliza aliases e separa itens elegíveis dos componentes. A memória de cada partida consolida sinais por jogador. A comparação usa contas locais com campos ausentes mantidos desconhecidos.
2. A prioridade começa em 1. Soma diferenças limitadas de ouro relativo, nível, abates menos mortes, itens ofensivos, matchup comunitário disponível e mobilidade. O intervalo é 0,25 a 5. O limiar de urgência é 3. Esses coeficientes são hipóteses de utilidade, não probabilidades. O perfil admite sinais simultâneos e só ativa o bônus de controle com explosão entre heróis distintos com evidência positiva de sinergia no recorte.
3. Os seis pesos iniciais de 25, 25, 20, 15, 10 e 5 pontos correspondem a afinidade, composição, prioridade, build, economia e cobertura aliada. O primeiro fator combina perfil e posição nas builds. A necessidade coletiva usa potência ponderada. A prioridade acrescenta resposta à vantagem acima do patamar neutro. O motor usa o máximo entre ganho marginal normalizado e sinergia de ataques em vez de somar ambos. Para reduzir redundância, anti-cura sofre desconto quando há aplicador plausível. Há ajustes de urgência, passiva sem alvo observado e defesa adquirida. O resultado não é uma porcentagem.
4. Combat132 compara o inventário antes e depois, retirando os índices de componentes alocados pela receita. Sem nível próprio, o ganho numérico não entra. A comparação entre caminhos usa ataques, eventos não condicionais, vida efetiva e recarga quando disponíveis. A busca retém até 24 caminhos por profundidade, com desconto das posições futuras. Um candidato com menor utilidade imediata pode vencer por sua rota. Não é uma busca global exaustiva.
5. A continuidade vale até dois pontos no primeiro passo, se o histórico ainda for compatível. A urgência ignora o bônus. Uma alteração de inventário próprio confirmado remove a preferência anterior. A mesma entrada completa, incluindo o contexto de continuidade, é determinística.
6. Recipe131 aloca cada ocorrência de componente no máximo uma vez. Com seis slots, a evolução precisa consumir algum componente. O saldo confirmado determina se cabe comprar agora. O componente só aparece quando a receita fornece uma ação acessível. Com a loja fechada o saldo é desconhecido. A interface não expõe o restante da busca.

## Limites e próximos critérios

A classificação ainda é sensível aos pesos, à qualidade do catálogo e à identificação dos jogadores. As mesmas evidências podem contribuir para pressão coletiva e urgência. Aplicação de anti-cura, alcance real, interrupções de combos, posicionamento, efeitos de equipe e sobrevivência efetiva não são medidos no jogo. O índice por habilidade usa etiquetas, não um grafo exaustivo de interações. Buffs e ativações não observadas não devem ser lidos como fatos. A descrição de Breaker vem de uma fonte comunitária. O termo é uma hipótese em caso de acerto, sem afirmar que a passiva está ativa.

Para validação externa, congele o catálogo e a política, separe partidas inéditas por sessão e peça avaliações cegas de pelo menos dois revisores para compra viável, função, ameaça dominante, oportunidade e justificativa. Registre divergências e abstenções, inclusive quando a ordem fixa for preferível. Não use o conjunto A–J como teste independente de eficácia.

## Progressão com inventário atualizado

O [ensaio de progressão](validacao/Progressao.kt) percorreu 163 combinações de herói e rota do catálogo, abrangendo os 133 heróis. Para cada uma, foram montados sete estados dos minutos 2 a 20 com quatro aliados, cinco adversários e saldos de teste. As compras viáveis atualizam o inventário seguinte, removendo as ocorrências de componentes consumidas. Os inventários adversários fazem rodízio dos 55 equipamentos finais elegíveis, inclusive combinações artificiais para testar cobertura. A inclusão de um item não certifica a exatidão de sua passiva.

Em [1.141 estados](evidencias/progressao.tsv), houve 47 objetivos diferentes, nenhuma abstenção e 1.114 compras simuladas, das quais 359 foram componentes. Nos outros 27 estados havia objetivo sem compra imediata. Não houve erro nas asserções de elegibilidade e não repetição de objetivos e alternativas imediatas, disponibilidade de espaço e custo das ações executadas. Os valores de saldo são entradas independentes e a viabilidade foi reconferida usando o mesmo motor de receitas. O teste não é uma auditoria independente dos preços nem das regras do jogo. [Resumo](evidencias/progressao.txt).
