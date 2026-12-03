package com.ndavocab.app

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.ndavocab.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: VocabAdapter
    private var allEntries: List<VocabEntry> = emptyList()
    private var currentFilter = "ALL"
    private var currentDayFilter = 0
    private var searchQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        allEntries = VocabRepository.getAll(this)
        val plan = VocabRepository.getPlan(this)
        binding.tvSubtitle.text = "${allEntries.size} Words • ${plan.ndaSets.size}x50 NDA Sets • Made by Shiv Shankar ♥ MRPSS Pvt. Ltd."

        adapter = VocabAdapter { entry ->
            val i = Intent(this, WordDetailActivity::class.java)
            i.putExtra(WordDetailActivity.EXTRA_ID, entry.id)
            startActivity(i)
        }
        binding.recyclerVocab.layoutManager = LinearLayoutManager(this)
        binding.recyclerVocab.adapter = adapter

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim() ?: ""
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val chipMap = mapOf(
            binding.chipAll to "ALL",
            binding.chipWord to "WORD",
            binding.chipIdiom to "IDIOM",
            binding.chipForeign to "FOREIGN",
            binding.chipConfusable to "CONFUSABLE",
            binding.chipSaved to "SAVED"
        )
        chipMap.forEach { (chip, tag) ->
            chip.setOnClickListener {
                currentFilter = tag
                currentDayFilter = 0
                applyFilter()
            }
        }

        binding.btnStartQuiz.text = "90-Day / 50-Q Sets"
        binding.btnStartQuiz.setOnClickListener { showStudyAndSetMenu() }
        applyFilter()
    }

    private fun showStudyAndSetMenu() {
        val plan = VocabRepository.getPlan(this)
        val doneDays = VocabRepository.getDoneDays(this)
        val doneSets = VocabRepository.getDoneSets(this)
        val options = arrayOf(
            "📅 90-Day Complete English Plan (${doneDays.size}/90 Done)",
            "🎯 50-Q NDA Probable Practice Sets (${plan.ndaSets.size} Sets • ${doneSets.size} Done)",
            "🎲 Random 50-Q NDA & CDS Quiz",
            "🔄 Show All Words (${allEntries.size})"
        )
        AlertDialog.Builder(this)
            .setTitle("Shiv Shankar • MRPSS Pvt. Ltd.")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> show90DayPicker()
                    1 -> showNdaSetPicker()
                    2 -> startActivity(Intent(this, QuizActivity::class.java))
                    3 -> { currentDayFilter = 0; currentFilter = "ALL"; applyFilter() }
                }
            }
            .show()
    }

    private fun show90DayPicker() {
        val plan = VocabRepository.getPlan(this)
        val done = VocabRepository.getDoneDays(this)
        val days = (1..90).map { d ->
            val mark = if (done.contains(d.toString())) "✓ " else ""
            val vc = plan.dayVocab[d - 1].size
            val qc = plan.dayQuiz[d - 1].size
            "${mark}Day $d  •  $vc Words + $qc MCQs"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("90-Day Complete English (${done.size}/90)")
            .setItems(days) { _, which ->
                val dayNum = which + 1
                AlertDialog.Builder(this)
                    .setTitle("Day $dayNum — Choose Action")
                    .setPositiveButton("Start Day $dayNum Quiz") { _, _ ->
                        startActivity(Intent(this, QuizActivity::class.java).putExtra(QuizActivity.EXTRA_DAY, dayNum))
                    }
                    .setNegativeButton("Learn Day $dayNum Words") { _, _ ->
                        currentDayFilter = dayNum
                        applyFilter()
                    }
                    .show()
            }
            .show()
    }

    private fun showNdaSetPicker() {
        val plan = VocabRepository.getPlan(this)
        val done = VocabRepository.getDoneSets(this)
        val sets = (1..plan.ndaSets.size).map { s ->
            val mark = if (done.contains(s.toString())) "✓ " else ""
            "${mark}NDA Probable Set $s (50 Qs • Latest Syllabus)"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("50-Q NDA Probable Sets (${done.size}/${plan.ndaSets.size})")
            .setItems(sets) { _, which ->
                startActivity(Intent(this, QuizActivity::class.java).putExtra(QuizActivity.EXTRA_NDA_SET, which + 1))
            }
            .show()
    }

    private fun applyFilter() {
        val bookmarks = VocabRepository.getBookmarks(this)
        val plan = VocabRepository.getPlan(this)
        val baseList = if (currentDayFilter in 1..90) {
            plan.dayVocab[currentDayFilter - 1].mapNotNull { allEntries.getOrNull(it) }
        } else {
            allEntries
        }
        val filtered = baseList.filter { e ->
            val matchesCat = when (currentFilter) {
                "ALL" -> true
                "SAVED" -> bookmarks.contains(e.id)
                else -> e.category.equals(currentFilter, true)
            }
            val matchesQuery = searchQuery.isEmpty() ||
                e.term.contains(searchQuery, true) ||
                e.meaning.contains(searchQuery, true) ||
                e.synonyms.any { it.contains(searchQuery, true) } ||
                e.antonyms.any { it.contains(searchQuery, true) }
            matchesCat && matchesQuery
        }
        adapter.submitList(filtered)
        val prefix = if (currentDayFilter in 1..90) "Day $currentDayFilter • " else ""
        binding.tvCount.text = "${prefix}Showing ${filtered.size} items"
    }
}
