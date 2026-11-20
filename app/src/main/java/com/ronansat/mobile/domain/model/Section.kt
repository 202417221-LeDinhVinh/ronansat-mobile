package com.ronansat.mobile.domain.model

import androidx.annotation.StringRes
import com.ronansat.mobile.R

/**
 * The two scored sections of the SAT.
 * Syllabus: Ch3 Classes and objects
 */
enum class Section(@StringRes val labelRes: Int) {
    READING_WRITING(R.string.section_reading_writing),
    MATH(R.string.section_math),
}
