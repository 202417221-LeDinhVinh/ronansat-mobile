package com.ronansat.mobile.domain.model

import androidx.annotation.StringRes
import com.ronansat.mobile.R

/**
 * The eight public SAT content domains, each belonging to one [Section].
 * Syllabus: Ch3 Classes and objects
 */
enum class Domain(
    val section: Section,
    @StringRes val labelRes: Int,
) {
    INFORMATION_AND_IDEAS(Section.READING_WRITING, R.string.domain_information_and_ideas),
    CRAFT_AND_STRUCTURE(Section.READING_WRITING, R.string.domain_craft_and_structure),
    EXPRESSION_OF_IDEAS(Section.READING_WRITING, R.string.domain_expression_of_ideas),
    STANDARD_ENGLISH_CONVENTIONS(Section.READING_WRITING, R.string.domain_standard_english_conventions),
    ALGEBRA(Section.MATH, R.string.domain_algebra),
    ADVANCED_MATH(Section.MATH, R.string.domain_advanced_math),
    PROBLEM_SOLVING_AND_DATA_ANALYSIS(Section.MATH, R.string.domain_problem_solving_and_data_analysis),
    GEOMETRY_AND_TRIGONOMETRY(Section.MATH, R.string.domain_geometry_and_trigonometry),
}
