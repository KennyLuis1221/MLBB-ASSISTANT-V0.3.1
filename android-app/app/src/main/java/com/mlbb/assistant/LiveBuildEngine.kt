package com.mlbb.assistant

/** Recomendações de itens guiadas por evidências observadas.
 * Os pesos são heurísticos, não são 'confiança da IA' ou winrates.
 * Não atribui um item a um herói específico se o reconhecimento não forneceu a linha.
 */
object LiveBuildEngine {
    private val profiles = mapOf(
        "Hanzo" to listOf("Swift Boots", "Demon Hunter Sword", "Corrosion Scythe", "Golden Staff", "Malefic Roar", "Immortality"),
        "Layla" to listOf("Swift Boots", "Berserker's Fury", "Windtalker", "Haas' Claws", "Malefic Roar", "Wind of Nature"),
        "Kagura" to listOf("Arcane Boots", "Genius Wand", "Lightning Truncheon", "Holy Crystal", "Divine Glaive", "Winter Crown"),
        "Tigreal" to listOf("Tough Boots", "Dominance Ice", "Antique Cuirass", "Athena's Shield", "Immortality", "Radiant Armor"),
        "Karrie" to listOf("Swift Boots", "Demon Hunter Sword", "Golden Staff", "Corrosion Scythe", "Wind of Nature", "Immortality"),
        "Claude" to listOf("Swift Boots", "Demon Hunter Sword", "Golden Staff", "Corrosion Scythe", "Wind of Nature", "Malefic Roar"),
        "Eudora" to listOf("Arcane Boots", "Genius Wand", "Holy Crystal", "Lightning Truncheon", "Divine Glaive", "Winter Crown"),
        "Natan" to listOf("Arcane Boots", "Feather of Heaven", "Genius Wand", "Holy Crystal", "Divine Glaive", "Winter Crown"),
        "Karina" to listOf("Arcane Boots", "Starlium Scythe", "Genius Wand", "Holy Crystal", "Divine Glaive", "Winter Crown"),
        "Alpha" to listOf("Tough Boots", "War Axe", "Hunter Strike", "Queen's Wings", "Oracle", "Immortality"),
        "Estes" to listOf("Demon Shoes", "Enchanted Talisman", "Fleeting Time", "Oracle", "Athena's Shield", "Immortality"),
        "Saber" to listOf("Tough Boots", "Hunter Strike", "Blade of Despair", "Malefic Roar", "Endless Battle", "Immortality")
    )
    private val bases = mapOf(
        "magic" to listOf("Arcane Boots", "Genius Wand", "Holy Crystal", "Divine Glaive", "Glowing Wand", "Winter Crown"),
        "tank" to listOf("Tough Boots", "Dominance Ice", "Antique Cuirass", "Athena's Shield", "Radiant Armor", "Immortality"),
        "marksman" to listOf("Swift Boots", "Windtalker", "Berserker's Fury", "Malefic Roar", "Wind of Nature", "Immortality"),
        "fighter" to listOf("Tough Boots", "War Axe", "Hunter Strike", "Queen's Wings", "Oracle", "Immortality"),
        "assassin" to listOf("Tough Boots", "Hunter Strike", "Blade of Despair", "Malefic Roar", "Endless Battle", "Immortality")
    )
    private val magicHeroes = setOf("Aamon", "Alice", "Esmeralda", "Guinevere", "Gusion", "Harith", "Harley", "Joy", "Julian", "Kadita", "Kagura", "Karina", "Kimmy", "Natan", "Selena", "Silvanna")
    private val physicalHeroes = setOf("Bane", "Hanzo", "Lesley", "Roger")

    private val physicalDefense = setOf(
        "Antique Cuirass", "Blade Armor", "Brute Force Breastplate",
        "Dominance Ice", "Immortality", "Queen's Wings", "Thunder Belt"
    )
    private val magicDefense = setOf("Athena's Shield", "Radiant Armor", "Oracle")
    private val healingHeroes = setOf(
        "Estes", "Floryn", "Angela", "Uranus", "Ruby", "Rafaela", "Alucard", "Yu Zhong", "Esmeralda"
    )
    private val magicBurstHeroes = setOf(
        "Eudora", "Aurora", "Kadita", "Gusion", "Harley", "Vale", "Kagura"
    )
    private val antiHealOptions = setOf("Sea Halberd", "Dominance Ice", "Glowing Wand")
    private val severePhysicalHeroes = setOf("Saber", "Hayabusa", "Fanny", "Ling", "Lancelot")
    data class Advice(val item: String?, val reason: String, val context: String, val alternatives: String)

    fun recommend(hero: String?, opponents: List<String>, enemyItems: List<String>,
                  ownedItems: List<String> = emptyList()): Advice {
        val canonical = HeroCatalog.find(hero ?: "")
            ?: return Advice(null,
                "Herói do jogador ainda não confirmado. Escolha seu herói em Dicas de Build.",
                "Sem dados suficientes", "")
        val roles = HeroCatalog.rolesOf(canonical)
        val isMage = canonical in magicHeroes || (canonical !in physicalHeroes && "Mago" in roles && "Atirador" !in roles && "Lutador" !in roles)
        val isTank = "Tanque" in roles
        val isSupport = "Suporte" in roles && "Mago" !in roles
        val isPhysicalCarry = !isTank && !isSupport && !isMage
        val owned = ownedItems.map { it.lowercase() }.toSet()
        val armorEvidence = enemyItems.count { it in physicalDefense }
        val magicDefenseEvidence = enemyItems.count { it in magicDefense }
        val healingEvidence = opponents.count { it in healingHeroes }
        val burstEvidence = opponents.count { it in magicBurstHeroes }
        val physicalThreat = opponents.count { it in severePhysicalHeroes }
        data class Candidate(val item: String, val score: Int, val reason: String)
        val candidates = mutableListOf<Candidate>()
        fun offer(item: String, score: Int, reason: String) {
            if (item.lowercase() !in owned) candidates.add(Candidate(item, score, reason))
        }

        // Risco de erro de classificação: usar sugestões situacionais apenas com evidência.
        if (healingEvidence > 0 && antiHealOptions.none { it.lowercase() in owned }) {
            val anti = if (isMage) "Glowing Wand" else if (isTank || isSupport) "Dominance Ice" else "Sea Halberd"
            offer(anti, 13 + healingEvidence, "Inimigos vistos com potencial de cura: " +
                opponents.filter { it in healingHeroes }.joinToString(", ") + ".")
        }
        if (armorEvidence >= 2 && isPhysicalCarry) {
            offer("Malefic Roar", 18 + armorEvidence,
                "Foram observados $armorEvidence equipamentos ligados à defesa física no lado inimigo.")
        }
        if (magicDefenseEvidence >= 2 && isMage) {
            offer("Divine Glaive", 18 + magicDefenseEvidence,
                "Foram observados $magicDefenseEvidence itens de defesa mágica adversária.")
        }
        if (burstEvidence > 0) {
            if (isMage) offer("Winter Crown", 11 + burstEvidence,
                "Possível ameaça de explosão mágica: " + opponents.filter { it in magicBurstHeroes }.joinToString(", ") + ".")
            else offer("Athena's Shield", 11 + burstEvidence,
                "Possível ameaça de explosão mágica: " + opponents.filter { it in magicBurstHeroes }.joinToString(", ") + ".")
        }
        if (physicalThreat >= 2 && (isTank || isSupport)) {
            offer("Antique Cuirass", 10 + physicalThreat,
                "Múltiplos assassinos físicos identificados. Considerar proteção física.")
        }

        // Opção genérica sempre identificada como tal, nunca como resposta a um item não observado.
        val generic = when {
            isMage -> "Holy Crystal"
            isTank || isSupport -> "Immortality"
            "Atirador" in roles -> "Windtalker"
            "Lutador" in roles -> "War Axe"
            "Assassino" in roles -> "Blade of Despair"
            else -> "Immortality"
        }
        val profile=profiles[canonical]
        val base=profile ?: bases[when { isMage->"magic"; isTank||isSupport->"tank"; "Atirador" in roles->"marksman"; "Lutador" in roles->"fighter"; else->"assassin" }].orEmpty()
        base.forEachIndexed { i, item -> offer(item, maxOf(1,8-i), (if(profile!=null) "Perfil experimental de "+canonical else "Plano geral por classe")+"; patch não validado.") }
        if(owned.size>=6) candidates.clear()
        val ranked = candidates.distinctBy { it.item }.sortedWith(compareByDescending<Candidate> { it.score }.thenBy { it.item })
        val best = ranked.firstOrNull()
        val context = buildList {
            if (armorEvidence > 0) add("Defesa física visível: $armorEvidence")
            if (magicDefenseEvidence > 0) add("Defesa mágica visível: $magicDefenseEvidence")
            if (healingEvidence > 0) add("Cura potencial: $healingEvidence")
            if (burstEvidence > 0) add("Burst mágico potencial: $burstEvidence")
        }.joinToString(" • ").ifBlank { "Ainda sem ameaças confirmadas" }
        val alternatives = ranked.drop(1).take(2).joinToString(" / ") { it.item }
        return Advice(
            item = best?.item,
            reason = (best?.reason ?: "Nenhum item compatível confirmado.") +
                " Sugestão experimental, não compra obrigatória.",
            context = context,
            alternatives = alternatives
        )
    }
}
