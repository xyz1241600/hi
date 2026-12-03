package com.ndavocab.app

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.ndavocab.app.databinding.ActivityQuizBinding
import org.json.JSONArray

data class QuizQuestion(
    val typeLabel: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

class QuizActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_DAY = "extra_quiz_day"
        const val EXTRA_NDA_SET = "extra_nda_set"
    }

    private lateinit var binding: ActivityQuizBinding
    private lateinit var optionButtons: List<Button>
    private var questions: List<QuizQuestion> = emptyList()
    private var currentIndex = 0
    private var score = 0
    private var answered = false
    private var modeTitle = "Practice Quiz"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(binding.root)

        optionButtons = listOf(binding.btnOpt0, binding.btnOpt1, binding.btnOpt2, binding.btnOpt3)
        binding.btnBackQuiz.setOnClickListener { finish() }
        binding.btnNextQuestion.setOnClickListener {
            if (currentIndex < questions.lastIndex) {
                currentIndex++
                showQuestion()
            } else {
                showSummary()
            }
        }
        startNewQuiz()
    }

    private fun loadAllVerifiedQuiz(): List<QuizQuestion> {
        val jsonStr = assets.open("quiz_data.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonStr)
        val out = mutableListOf<QuizQuestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("opts")
            out.add(
                QuizQuestion(
                    typeLabel = "${obj.getString("cat")} • ${obj.getString("exam")}",
                    prompt = obj.getString("prompt"),
                    options = List(optsArr.length()) { idx -> optsArr.getString(idx) },
                    correctIndex = obj.getInt("ans"),
                    explanation = obj.getString("exp")
                )
            )
        }
        return out
    }

    private fun startNewQuiz() {
        val allQuiz = loadAllVerifiedQuiz()
        val plan = VocabRepository.getPlan(this)
        val day = intent.getIntExtra(EXTRA_DAY, 0)
        val ndaSet = intent.getIntExtra(EXTRA_NDA_SET, 0)

        questions = when {
            ndaSet in 1..plan.ndaSets.size -> {
                modeTitle = "NDA Probable Set $ndaSet (50 Qs)"
                VocabRepository.markSetDone(this, ndaSet)
                plan.ndaSets[ndaSet - 1].mapNotNull { idx -> allQuiz.getOrNull(idx) }
            }
            day in 1..90 -> {
                modeTitle = "Day $day Complete English Quiz"
                VocabRepository.markDayDone(this, day)
                plan.dayQuiz[day - 1].mapNotNull { idx -> allQuiz.getOrNull(idx) }
            }
            else -> {
                modeTitle = "Random 50-Q NDA & CDS Quiz"
                allQuiz.shuffled().take(50)
            }
        }
        currentIndex = 0
        score = 0
        showQuestion()
    }

    private fun showQuestion() {
        answered = false
        val q = questions[currentIndex]
        binding.tvQuizProgress.text = "$modeTitle • Q ${currentIndex + 1}/${questions.size}"
        binding.tvQuizScore.text = "Score: $score"
        binding.tvQuizType.text = q.typeLabel
        binding.tvQuizQuestion.text = q.prompt
        binding.tvQuizExplanation.visibility = View.GONE
        binding.btnNextQuestion.visibility = View.GONE

        optionButtons.forEachIndexed { idx, btn ->
            btn.text = q.options.getOrElse(idx) { "" }
            btn.setBackgroundColor(Color.TRANSPARENT)
            btn.isEnabled = true
            btn.setOnClickListener { handleAnswer(idx) }
        }
    }

    private fun handleAnswer(selectedIdx: Int) {
        if (answered) return
        answered = true
        val q = questions[currentIndex]
        if (selectedIdx == q.correctIndex) {
            score++
            optionButtons[selectedIdx].setBackgroundColor(Color.parseColor("#DCFCE7"))
        } else {
            optionButtons[selectedIdx].setBackgroundColor(Color.parseColor("#FEE2E2"))
            optionButtons[q.correctIndex].setBackgroundColor(Color.parseColor("#DCFCE7"))
        }
        binding.tvQuizScore.text = "Score: $score"
        binding.tvQuizExplanation.text = q.explanation
        binding.tvQuizExplanation.visibility = View.VISIBLE
        binding.btnNextQuestion.text = if (currentIndex == questions.lastIndex) "Finish Quiz" else "Next Question"
        binding.btnNextQuestion.visibility = View.VISIBLE
    }

    private fun showSummary() {
        AlertDialog.Builder(this)
            .setTitle("$modeTitle Complete!")
            .setMessage("Score: $score / ${questions.size}\n\nMade by Shiv Shankar ♥ MRPSS Pvt. Ltd.")
            .setCancelable(false)
            .setPositiveButton("Practice Again") { _, _ -> startNewQuiz() }
            .setNegativeButton("Back") { _, _ -> finish() }
            .show()
    }
}
