package com.checkpoint.games

import kotlin.math.max

/** Tiny on-device 12 -> 8 -> 1 neural ranker. Weights are learned from the current user's feedback. */
object GenreRecommender {
    private val vocabulary = listOf("RPG", "Экшен", "Рогалик", "Приключение", "Метроидвания", "Тактика", "Souls-like", "Детектив", "Симулятор", "Платформер", "Стратегия", "Инди")
    private const val hidden = 8

    fun score(candidate: Game, examples: List<Pair<Game, Float>>): Float {
        if (examples.isEmpty()) return .5f
        val random = java.util.Random(41L)
        val w1 = Array(vocabulary.size) { FloatArray(hidden) { (random.nextFloat() - .5f) * .1f } }
        val b1 = FloatArray(hidden)
        val w2 = FloatArray(hidden) { (random.nextFloat() - .5f) * .1f }
        var b2 = 0f
        val data = examples.map { (game, target) -> features(game) to target.coerceIn(0f, 1f) }
        repeat(120) {
            data.forEach { (x, target) ->
                val z = FloatArray(hidden) { j -> b1[j] + x.indices.sumOf { i -> (x[i] * w1[i][j]).toDouble() }.toFloat() }
                val h = FloatArray(hidden) { j -> max(0f, z[j]) }
                val raw = b2 + h.indices.sumOf { j -> (h[j] * w2[j]).toDouble() }.toFloat()
                val prediction = 1f / (1f + kotlin.math.exp(-raw))
                val error = prediction - target
                val oldW2 = w2.copyOf()
                for (j in h.indices) {
                    w2[j] -= .08f * error * h[j]
                    if (z[j] > 0f) {
                        val grad = error * oldW2[j]
                        b1[j] -= .08f * grad
                        for (i in x.indices) w1[i][j] -= .08f * grad * x[i]
                    }
                }
                b2 -= .08f * error
            }
        }
        val x = features(candidate)
        val h = FloatArray(hidden) { j -> max(0f, b1[j] + x.indices.sumOf { i -> (x[i] * w1[i][j]).toDouble() }.toFloat()) }
        val raw = b2 + h.indices.sumOf { j -> (h[j] * w2[j]).toDouble() }.toFloat()
        return 1f / (1f + kotlin.math.exp(-raw))
    }

    private fun features(game: Game): FloatArray = FloatArray(vocabulary.size) { i -> if (game.genres.any { it.equals(vocabulary[i], true) }) 1f else 0f }
}
