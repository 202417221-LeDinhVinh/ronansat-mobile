package com.ronansat.mobile.ui.about

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.ronansat.mobile.databinding.ItemConceptBinding
import com.ronansat.mobile.util.KotlinBasics

/**
 * Lists the Kotlin concept demos on the About screen.
 * Syllabus: Ch4 App structure
 */
class ConceptAdapter(
    private val concepts: List<KotlinBasics.Concept>,
) : RecyclerView.Adapter<ConceptAdapter.ConceptHolder>() {

    class ConceptHolder(val binding: ItemConceptBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConceptHolder =
        ConceptHolder(ItemConceptBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = concepts.size

    override fun onBindViewHolder(holder: ConceptHolder, position: Int) {
        val concept = concepts[position]
        val binding = holder.binding
        binding.conceptChapter.text = "Ch${concept.chapter}"
        binding.conceptTitle.text = concept.title
        binding.conceptCode.text = concept.code
        binding.conceptOutput.text = concept.output
    }
}
