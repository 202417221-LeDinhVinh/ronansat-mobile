package com.ronansat.mobile.ui.nativelab

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.data.local.db.AttemptEntity
import com.ronansat.mobile.databinding.FragmentNativeLabBinding
import com.ronansat.mobile.nativelib.NativeScore
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Benchmarks the JNI implementation against the Kotlin reference in a TableLayout, using the
 * student's real past attempt totals.
 * Syllabus: Ch12 NDK/JNI
 * Syllabus: Ch5 Basic GUI (TableLayout)
 */
class NativeLabFragment : LifecycleLoggingFragment() {

    private var binding: FragmentNativeLabBinding? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentNativeLabBinding.inflate(inflater, container, false)
        binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        b.helloText.text = if (NativeScore.isAvailable) NativeScore.helloFromC() else NativeScore.helloFromKotlin()
        b.nativeNote.text = getString(if (NativeScore.isAvailable) R.string.native_lab_note else R.string.native_lab_unavailable)
        b.iterationsLabel.text = getString(R.string.native_lab_iterations, ITERATIONS)
        if (!NativeScore.isAvailable) {
            renderTable(b.benchmarkTable, computeRows(emptyList()))
        }
        b.runBenchmarkButton.setOnClickListener { refresh() }
        refresh()
    }

    private fun refresh() {
        val b = binding ?: return
        val app = requireActivity().application as RonanSatApp
        viewLifecycleOwner.lifecycleScope.launch {
            val attempts = withContext(app.container.ioDispatcher) {
                app.container.attemptRepository.observeAll().first()
            }
            b.emptyState.visibility = if (attempts.isEmpty()) View.VISIBLE else View.GONE
            val rows = withContext(Dispatchers.Default) { computeRows(attempts) }
            renderTable(b.benchmarkTable, rows)
        }
    }

    private fun computeRows(attempts: List<AttemptEntity>): List<Row> {
        val available = NativeScore.isAvailable
        val cUnavailable = getString(R.string.native_lab_c_unavailable)
        val scores = attempts.map { it.total }
        val values = if (scores.isEmpty()) intArrayOf(0) else scores.toIntArray()

        fun cStat(value: Double): String = if (available) format(value) else cUnavailable

        val statsC = if (available) NativeScore.meanAndStdDev(values) else doubleArrayOf(Double.NaN, Double.NaN)
        val statsK = NativeScore.meanAndStdDevKotlin(values)
        val statsTimeC = if (available) timeNanos { NativeScore.meanAndStdDev(values) } else 0L
        val statsTimeK = if (available) timeNanos { NativeScore.meanAndStdDevKotlin(values) } else 0L

        val rows = mutableListOf<Row>()
        rows += Row(getString(R.string.native_lab_row_mean), cStat(statsC[0]), format(statsK[0]), statsTimeC, statsTimeK)
        rows += Row(getString(R.string.native_lab_row_std_dev), cStat(statsC[1]), format(statsK[1]), statsTimeC, statsTimeK)

        attempts.forEachIndexed { index, attempt ->
            val correct = attempt.correctCount
            val total = attempt.totalCount
            val cScore = if (available) NativeScore.scaleSection(correct, total).toString() else cUnavailable
            val kScore = NativeScore.scaleSectionKotlin(correct, total).toString()
            val cTime = if (available) timeNanos { NativeScore.scaleSection(correct, total) } else 0L
            val kTime = if (available) timeNanos { NativeScore.scaleSectionKotlin(correct, total) } else 0L
            rows += Row(getString(R.string.native_lab_attempt, index + 1), cScore, kScore, cTime, kTime)
        }
        return rows
    }

    private fun renderTable(table: TableLayout, rows: List<Row>) {
        table.removeAllViews()
        val available = NativeScore.isAvailable
        val headers = mutableListOf(
            getString(R.string.native_lab_col_metric),
            getString(R.string.native_lab_col_c),
            getString(R.string.native_lab_col_kotlin),
        )
        if (available) {
            headers += getString(R.string.native_lab_col_time_c)
            headers += getString(R.string.native_lab_col_time_kotlin)
        }
        addRow(table, headers, header = true)
        rows.forEach { row ->
            val cells = mutableListOf(row.label, row.c, row.kotlin)
            if (available) {
                cells += timing(row.cTime)
                cells += timing(row.kTime)
            }
            addRow(table, cells)
        }
    }

    private fun addRow(table: TableLayout, cells: List<String>, header: Boolean = false) {
        val row = TableRow(requireContext())
        val padding = resources.getDimensionPixelSize(R.dimen.space_2)
        cells.forEachIndexed { index, text ->
            val cell = TextView(requireContext())
            cell.text = text
            cell.setTextAppearance(if (header) R.style.TextAppearance_RonanSat_Caption else R.style.TextAppearance_RonanSat_BodyMuted)
            cell.setPadding(padding, padding, padding, padding)
            if (index == 1) cell.maxWidth = resources.getDimensionPixelSize(R.dimen.native_col_c_width)
            if (header) cell.setBackgroundColor(requireContext().getColor(R.color.surface_inset))
            row.addView(cell)
        }
        table.addView(row)
    }

    private fun timing(nanos: Long): String =
        if (nanos == 0L) getString(R.string.native_lab_na) else getString(R.string.native_lab_nanos, nanos)

    private fun format(value: Double): String =
        if (value.isNaN()) getString(R.string.native_lab_na) else "%.1f".format(value)

    private fun <T> timeNanos(block: () -> T): Long {
        var sink: Any? = null
        val start = System.nanoTime()
        repeat(ITERATIONS) { sink = block() }
        val elapsed = System.nanoTime() - start
        if (sink == null) Unit
        return elapsed
    }

    private data class Row(val label: String, val c: String, val kotlin: String, val cTime: Long, val kTime: Long)

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }

    private companion object {
        const val ITERATIONS = 100_000
    }
}
