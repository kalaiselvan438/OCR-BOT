package com.wharf.rummybot

class CardParser {
    private val suitMap = mapOf(
        '♠' to "S", '♥' to "H", '♦' to "D", '♣' to "C",
        'S' to "S", 'H' to "H", 'D' to "D", 'C' to "C"
    )
    private val rankPattern = Regex("""(10|[2-9]|J|Q|K|A)""")

    fun parse(raw: String): String? {
        val suitChar = raw.firstOrNull { it in suitMap.keys } ?: return null
        val rank = rankPattern.find(raw)?.value ?: return null
        return suitMap[suitChar] + rank
    }

    fun parseHand(lines: List<String>): List<String> {
        val out = mutableListOf<String>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val s = parse(trimmed) ?: continue
            if (s !in out) out.add(s)
            if (out.size == 13) break
        }
        return out
    }
}
