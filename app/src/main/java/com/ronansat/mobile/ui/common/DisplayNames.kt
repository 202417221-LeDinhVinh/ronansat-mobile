package com.ronansat.mobile.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ronansat.mobile.R
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Section

/**
 * Localised display names for the public SAT taxonomy. Every screen uses these so copy stays
 * in strings.xml and sentence case is enforced in one place.
 * Syllabus: Ch5 Basic GUI (resources over hardcoded copy)
 */
@Composable
fun Section.displayName(): String = when (this) {
    Section.READING_WRITING -> stringResource(R.string.section_reading_writing)
    Section.MATH -> stringResource(R.string.section_math)
}

@Composable
fun Domain.displayName(): String = when (this) {
    Domain.INFORMATION_AND_IDEAS -> stringResource(R.string.domain_information_and_ideas)
    Domain.CRAFT_AND_STRUCTURE -> stringResource(R.string.domain_craft_and_structure)
    Domain.EXPRESSION_OF_IDEAS -> stringResource(R.string.domain_expression_of_ideas)
    Domain.STANDARD_ENGLISH_CONVENTIONS -> stringResource(R.string.domain_standard_english_conventions)
    Domain.ALGEBRA -> stringResource(R.string.domain_algebra)
    Domain.ADVANCED_MATH -> stringResource(R.string.domain_advanced_math)
    Domain.PROBLEM_SOLVING_AND_DATA_ANALYSIS -> stringResource(R.string.domain_problem_solving_and_data_analysis)
    Domain.GEOMETRY_AND_TRIGONOMETRY -> stringResource(R.string.domain_geometry_and_trigonometry)
}

@Composable
fun Difficulty.displayName(): String = when (this) {
    Difficulty.EASY -> stringResource(R.string.difficulty_easy)
    Difficulty.MEDIUM -> stringResource(R.string.difficulty_medium)
    Difficulty.HARD -> stringResource(R.string.difficulty_hard)
}
