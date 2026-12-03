package com.ndavocab.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.GZIPInputStream

data class VocabEntry(
    val id: String,
    val term: String,
    val category: String,
    val pos: String,
    val examTag: String,
    val meaning: String,
    val example: String,
    val synonyms: List<String>,
    val antonyms: List<String>
)

data class PyqBlock(
    val exam: String,
    val qnum: Int,
    val cat: String,
    val text: String
)

data class PlanData(
    val dayVocab: List<List<Int>>,
    val dayQuiz: List<List<Int>>,
    val ndaSets: List<List<Int>>
)

object VocabRepository {
    private const val PREFS = "nda_vocab_prefs"
    private const val KEY_BOOKMARKS = "bookmarks"
    private const val KEY_WIDGET_INDEX = "widget_index"
    private const val KEY_DONE_DAYS = "done_days_90"
    private const val KEY_DONE_SETS = "done_nda_sets"

    private var cached: List<VocabEntry>? = null
    private var cachedPyq: List<PyqBlock>? = null
    private var cachedPlan: PlanData? = null

    fun getAll(context: Context): List<VocabEntry> {
        cached?.let { return it }
        val jsonStr = context.assets.open("vocab_data.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonStr)
        val list = mutableListOf<VocabEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                VocabEntry(
                    id = obj.getString("id"),
                    term = obj.getString("term"),
                    category = obj.getString("category"),
                    pos = obj.getString("pos"),
                    examTag = obj.getString("examTag"),
                    meaning = obj.getString("meaning"),
                    example = obj.getString("example"),
                    synonyms = obj.getJSONArray("synonyms").let { a -> List(a.length()) { idx -> a.getString(idx) } },
                    antonyms = obj.getJSONArray("antonyms").let { a -> List(a.length()) { idx -> a.getString(idx) } }
                )
            )
        }
        cached = list
        return list
    }

    fun getPlan(context: Context): PlanData {
        cachedPlan?.let { return it }
        val jsonStr = try { context.assets.open("plan_90_and_sets.json").bufferedReader().use { it.readText() } } catch (_: Exception) { "{\"dayVocab\":[],\"dayQuiz\":[],\"ndaSets\":[]}" }
        val obj = JSONObject(jsonStr)
        fun parseNested(key: String): List<List<Int>> {
            val a = obj.getJSONArray(key)
            return List(a.length()) { i ->
                val inner = a.getJSONArray(i)
                List(inner.length()) { j -> inner.getInt(j) }
            }
        }
        val pd = PlanData(parseNested("dayVocab"), parseNested("dayQuiz"), parseNested("ndaSets"))
        cachedPlan = pd
        return pd
    }

    fun getAll49Pyqs(context: Context): List<PyqBlock> {
        cachedPyq?.let { return it }
        val list = mutableListOf<PyqBlock>()
        try {
            val jsonStr = GZIPInputStream(context.assets.open("pyq_49.json.gz")).bufferedReader().use { it.readText() }
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(PyqBlock(o.getString("e"), o.getInt("q"), o.getString("c"), o.getString("t")))
            }
        } catch (_: Exception) {}
        cachedPyq = list
        return list
    }

    fun findById(context: Context, id: String): VocabEntry? = getAll(context).firstOrNull { it.id == id }

    fun findByTermIgnoreCase(context: Context, term: String): VocabEntry? = getAll(context).firstOrNull { it.term.equals(term, true) }

    fun getBookmarks(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_BOOKMARKS, emptySet()) ?: emptySet()

    fun toggleBookmark(context: Context, id: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = (prefs.getStringSet(KEY_BOOKMARKS, emptySet()) ?: emptySet()).toMutableSet()
        val added = if (current.contains(id)) { current.remove(id); false } else { current.add(id); true }
        prefs.edit().putStringSet(KEY_BOOKMARKS, current).apply()
        return added
    }

    fun getDoneDays(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_DONE_DAYS, emptySet()) ?: emptySet()

    fun markDayDone(context: Context, day: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cur = (prefs.getStringSet(KEY_DONE_DAYS, emptySet()) ?: emptySet()).toMutableSet()
        cur.add(day.toString())
        prefs.edit().putStringSet(KEY_DONE_DAYS, cur).apply()
    }

    fun getDoneSets(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_DONE_SETS, emptySet()) ?: emptySet()

    fun markSetDone(context: Context, setNum: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cur = (prefs.getStringSet(KEY_DONE_SETS, emptySet()) ?: emptySet()).toMutableSet()
        cur.add(setNum.toString())
        prefs.edit().putStringSet(KEY_DONE_SETS, cur).apply()
    }

    fun getWidgetIndex(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_WIDGET_INDEX, 0)

    fun advanceWidgetIndex(context: Context, total: Int): Int {
        val next = (getWidgetIndex(context) + 1) % total.coerceAtLeast(1)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_WIDGET_INDEX, next).apply()
        return next
    }
}
