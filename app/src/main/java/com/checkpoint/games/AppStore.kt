package com.checkpoint.games

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.WeekFields

data class SavedState(val reviews: List<Review>, val likes: Set<String>, val skips: Set<String>)

/** Local-only JSON persistence. Review text and game metadata stay inside app-private preferences. */
object AppStore {
    private const val PREFS = "checkpoint_local_v1"
    private const val STATE = "state"

    fun load(context: Context): SavedState {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(STATE, null)
            ?: return SavedState(emptyList(), emptySet(), emptySet())
        return runCatching {
            val root = JSONObject(raw)
            val reviews = root.optJSONArray("reviews").toList().map { item ->
                val o = item as JSONObject
                val shots = o.optJSONArray("screenshots").toList().map { it.toString() }
                Review(o.getJSONObject("game").toGame(), o.optInt("score", 8), o.optString("text"), shots)
            }
            val sameWeek = root.optString("week") == weekStamp()
            SavedState(reviews, root.optJSONArray("likes").toList().map { it.toString() }.toSet(), if(sameWeek) root.optJSONArray("skips").toList().map { it.toString() }.toSet() else emptySet())
        }.getOrElse { SavedState(emptyList(), emptySet(), emptySet()) }
    }

    fun save(context: Context, reviews: List<Review>, likes: Set<String>, skips: Set<String>) {
        val root = JSONObject().put("reviews", JSONArray().apply { reviews.forEach { r -> put(JSONObject().put("game", r.game.toJson()).put("score", r.score).put("text", r.text).put("screenshots", JSONArray(r.screenshots))) } })
            .put("likes", JSONArray(likes.toList())).put("skips", JSONArray(skips.toList())).put("week", weekStamp())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(STATE, root.toString()).apply()
    }

    private fun Game.toJson() = JSONObject().put("title", title).put("genres", JSONArray(genres)).put("year", year).put("image", image).put("pitch", pitch)
    private fun JSONObject.toGame() = Game(optString("title"), getJSONArray("genres").toList().map { it.toString() }, optString("year"), optString("image"), optString("pitch"))
    private fun JSONArray?.toList(): List<Any> = if (this == null) emptyList() else (0 until length()).map { get(it) }
    private fun weekStamp(): String { val now = LocalDate.now(); val fields = WeekFields.ISO; return "%d-%02d".format(now.get(fields.weekBasedYear()), now.get(fields.weekOfWeekBasedYear())) }
}
