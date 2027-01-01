package com.wharf.rummybot

class RummyEngine {
    private val ranks = listOf("2","3","4","5","6","7","8","9","10","J","Q","K","A")

    private fun rankVal(c: String) = ranks.indexOf(c.dropLast(1)) + 2

    fun isPureSeq(cards: List<String>): Boolean {
        if (cards.size < 3) return false
        if (cards.map { it.last() }.toSet().size != 1) return false
        val v = cards.map { rankVal(it) }.sorted()
        return v.zipWithNext().all { (a, b) -> b == a + 1 } || v == listOf(2, 3, 14)
    }

    fun isSet(cards: List<String>): Boolean {
        if (cards.size !in 3..4) return false
        val r = cards.map { it.dropLast(1) }.toSet()
        val s = cards.map { it.last() }.toSet()
        return r.size == 1 && s.size == cards.size
    }

    private fun subsets(cards: List<String>, n: Int): List<List<String>> {
        val out = mutableListOf<List<String>>()
        fun rec(i: Int, acc: MutableList<String>) {
            if (acc.size == n) { out.add(acc.toList()); return }
            for (j in i until cards.size) {
                acc.add(cards[j]); rec(j + 1, acc); acc.removeAt(acc.size - 1)
            }
        }
        rec(0, mutableListOf())
        return out
    }

    fun bestMelds(hand: List<String>): List<List<String>> {
        var best = emptyList<List<String>>()
        fun dfs(rem: List<String>, acc: MutableList<List<String>>) {
            if (rem.isEmpty()) {
                if (acc.size > best.size) best = acc.toList()
                return
            }
            val first = rem[0]
            val rest = rem.drop(1)
            for (sz in 2..minOf(3, rest.size)) {
                for (comb in subsets(rest, sz)) {
                    val group = listOf(first) + comb
                    if (isPureSeq(group) || isSet(group)) {
                        acc.add(group)
                        dfs(rem.filterNot { it in group }, acc)
                        acc.removeAt(acc.size - 1)
                    }
                }
            }
            dfs(rest, acc)
        }
        dfs(hand, mutableListOf())
        return best
    }

    fun bestDiscard(hand: List<String>): Pair<String, List<List<String>>> {
        var bestCard = hand.first()
        var bestM = emptyList<List<String>>()
        for (c in hand) {
            val h = hand - c
            val m = bestMelds(h)
            if (m.size > bestM.size ||
                (m.size == bestM.size && m.sumOf { it.size } > bestM.sumOf { it.size })) {
                bestCard = c
                bestM = m
            }
        }
        return bestCard to bestM
    }
}
