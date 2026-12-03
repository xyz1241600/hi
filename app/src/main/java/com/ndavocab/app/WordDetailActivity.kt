package com.ndavocab.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.chip.Chip
import com.ndavocab.app.databinding.ActivityWordDetailBinding

class WordDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "extra_vocab_id"
    }

    private lateinit var binding: ActivityWordDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWordDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val id = intent.getStringExtra(EXTRA_ID)
        val entry = id?.let { VocabRepository.findById(this, it) }
        if (entry == null) {
            finish()
            return
        }

        binding.tvDetailMeta.text = "${entry.category} • ${entry.pos} • ${entry.examTag}"
        binding.tvDetailTerm.text = entry.term
        binding.tvDetailMeaning.text = entry.meaning
        binding.tvDetailExample.text = "\"${entry.example}\""

        updateBookmarkButton(VocabRepository.getBookmarks(this).contains(entry.id))
        binding.btnBookmark.setOnClickListener {
            val saved = VocabRepository.toggleBookmark(this, entry.id)
            updateBookmarkButton(saved)
        }

        populateChips(binding.cgSynonyms, entry.synonyms, R.color.syn_bg, R.color.syn_text)
        populateChips(binding.cgAntonyms, entry.antonyms, R.color.ant_bg, R.color.ant_text)

        binding.btnBackDetail.setOnClickListener { finish() }
    }

    private fun updateBookmarkButton(saved: Boolean) {
        binding.btnBookmark.text = if (saved) "Saved ★" else "Save ☆"
    }

    private fun populateChips(
        group: com.google.android.material.chip.ChipGroup,
        words: List<String>,
        bgRes: Int,
        textRes: Int
    ) {
        group.removeAllViews()
        for (word in words) {
            val chip = Chip(this).apply {
                text = word
                setChipBackgroundColorResource(bgRes)
                setTextColor(ContextCompat.getColor(this@WordDetailActivity, textRes))
                setOnClickListener {
                    val linked = VocabRepository.findByTermIgnoreCase(this@WordDetailActivity, word)
                    if (linked != null) {
                        val intent = Intent(this@WordDetailActivity, WordDetailActivity::class.java)
                        intent.putExtra(EXTRA_ID, linked.id)
                        startActivity(intent)
                    } else {
                        Toast.makeText(
                            this@WordDetailActivity,
                            "$word (related term)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            group.addView(chip)
        }
    }
}
