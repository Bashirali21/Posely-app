package com.posely.data.templates.domain.model

/**
 * Orders the For you feed so the same style never shows twice in a row, the same style comes back only after
 * several others, and two styles of one look family (both black-and-white, both red...) are not neighbours.
 *
 * The input is in rank order, best first, and may hold several variants of a style. Ranking is kept as far as
 * those rules allow: a second variant of a style is treated as ranking about half a list later than the first,
 * so the feed shows every style once before most of them repeat. The result is always the same for the same input.
 */
fun List<Template>.spreadStyles(): List<Template> {
    if (size < 3) return this
    fun style(t: Template) = t.styleId ?: t.id
    val styleOrder = map(::style).distinct()
    val seen = HashMap<String, Int>()
    // Priority: position of the style in the ranking, pushed back by half a list for each repeat of that style.
    val pending = mapIndexed { index, t ->
        val pass = seen.merge(style(t), 1, Int::plus)!! - 1
        Triple(t, styleOrder.indexOf(style(t)) + pass * styleOrder.size / 2.0, index)
    }.sortedWith(compareBy({ it.second }, { it.third })).map { it.first }.toMutableList()

    val gap = (styleOrder.size - 2).coerceIn(1, MIN_STYLE_GAP)
    val result = ArrayList<Template>(size)
    while (pending.isNotEmpty()) {
        val recentStyles = result.takeLast(gap).map(::style).toSet()
        val last = result.lastOrNull()
        fun sameGroup(t: Template) = last != null && t.groupId != null && t.groupId == last.groupId
        val pick = pending.firstOrNull { style(it) !in recentStyles && !sameGroup(it) }
            ?: pending.firstOrNull { style(it) !in recentStyles }
            ?: pending.firstOrNull { style(it) != last?.let(::style) }
            ?: pending.first()
        pending.remove(pick)
        result.add(pick)
    }
    return repair(result, gap)
}

/** Weighted count of rule breaks: same style back to back (worst), same look family back to back, style back too soon. */
private fun penalty(list: List<Template>, gap: Int): Int {
    var total = 0
    fun style(t: Template) = t.styleId ?: t.id
    for (i in 1 until list.size) {
        if (style(list[i]) == style(list[i - 1])) total += 100
        if (list[i].groupId != null && list[i].groupId == list[i - 1].groupId) total += 10
        for (k in 2..gap) if (i - k >= 0 && style(list[i]) == style(list[i - k])) total += 1
    }
    return total
}

/**
 * The greedy pass can strand two similar items at the end. This moves an offending item to the nearest place
 * that lowers the penalty, until nothing improves, so the tail obeys the same rules as the start.
 */
private fun repair(list: List<Template>, gap: Int): List<Template> {
    var current = list
    var best = penalty(current, gap)
    var improved = true
    var rounds = 0
    while (improved && best > 0 && rounds++ < current.size * 2) {
        improved = false
        for (i in current.indices.reversed()) {
            val without = current.toMutableList().also { it.removeAt(i) }
            var bestList: List<Template>? = null
            var bestScore = best
            var bestDistance = Int.MAX_VALUE
            for (j in 0..without.size) {
                if (j == i) continue
                val candidate = without.toMutableList().also { it.add(j, current[i]) }
                val score = penalty(candidate, gap)
                val distance = kotlin.math.abs(j - i)
                if (score < bestScore || (score == bestScore && bestList != null && distance < bestDistance)) {
                    bestScore = score; bestList = candidate; bestDistance = distance
                }
            }
            if (bestList != null && bestScore < best) {
                current = bestList; best = bestScore; improved = true
            }
        }
    }
    return current
}

private const val MIN_STYLE_GAP = 6

/**
 * The whole For you feed: the ranked For you templates first (spread so no style or look repeats back to back),
 * then every other template of the catalog in random order, so the feed never runs out. The same [seed] gives
 * the same order, so the grid does not jump while it is on screen. Before "for_you" is published the feed is
 * simply every template shuffled.
 */
fun TemplateCatalog.forYouFeed(seed: Long): List<Template> {
    // Hand-picked templates (pin = 1, 2, 3...) lead in exactly that order; the rest follow in the spread order.
    val (pinnedAll, others) = forYouTemplates().partition { it.pin != null }
    val pinned = pinnedAll.sortedBy { it.pin }
    val spread = others.spreadStyles().toMutableList()
    val lastStyle = pinned.lastOrNull()?.let { it.styleId ?: it.id }
    if (lastStyle != null && spread.isNotEmpty() && (spread[0].styleId ?: spread[0].id) == lastStyle) {
        val swapAt = spread.indexOfFirst { (it.styleId ?: it.id) != lastStyle }
        if (swapAt > 0) spread.add(0, spread.removeAt(swapAt))
    }
    val ranked = pinned + spread
    val taken = ranked.mapTo(HashSet()) { it.id }
    val rest = categories.flatMap { it.templates }.filter { taken.add(it.id) }
    return ranked + rest.shuffled(kotlin.random.Random(seed))
}
