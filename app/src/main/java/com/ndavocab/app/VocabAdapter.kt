package com.ndavocab.app

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.ndavocab.app.databinding.ItemVocabBinding

class VocabAdapter(
    private val onClick: (VocabEntry) -> Unit
) : RecyclerView.Adapter<VocabAdapter.Holder>() {

    private var items: List<VocabEntry> = emptyList()

    fun submitList(newItems: List<VocabEntry>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemVocabBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(items[position])
    }

    inner class Holder(private val binding: ItemVocabBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(entry: VocabEntry) {
            binding.tvTerm.text = entry.term
            binding.tvBadge.text = "${entry.category} • ${entry.examTag}"
            binding.tvMeaning.text = entry.meaning
            val syn = entry.synonyms.take(3).joinToString(", ")
            val ant = entry.antonyms.take(2).joinToString(", ")
            binding.tvQuickSynAnt.text = "Syn: $syn  |  Ant: $ant"
            binding.root.setOnClickListener { onClick(entry) }
        }
    }
}
