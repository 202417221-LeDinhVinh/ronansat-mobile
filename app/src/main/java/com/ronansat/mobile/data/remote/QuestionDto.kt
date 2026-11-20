package com.ronansat.mobile.data.remote

import com.ronansat.mobile.data.local.db.QuestionEntity
import com.ronansat.mobile.domain.model.AnswerChoice
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import com.squareup.moshi.JsonClass

/**
 * Wire representation of a remote question. Moshi generates the adapter at build time.
 * Syllabus: Ch11 Internet
 */
@JsonClass(generateAdapter = true)
data class QuestionDto(
    val id: String,
    val section: String,
    val domain: String,
    val skill: String,
    val difficulty: String,
    val type: String,
    val prompt: String,
    val correctAnswer: String,
    val explanation: String,
    val passage: String? = null,
    val choices: List<ChoiceDto>? = null,
    val imageUrl: String? = null,
)

/** One answer option in the wire payload. Syllabus: Ch11 Internet */
@JsonClass(generateAdapter = true)
data class ChoiceDto(
    val label: String,
    val text: String,
)

/**
 * Maps a validated DTO to the Room entity used by the offline-first cache.
 * Syllabus: Ch11 Internet
 * Syllabus: Ch9 Persistence
 */
fun QuestionDto.toEntity(): QuestionEntity = QuestionEntity(
    id = id,
    section = Section.valueOf(section),
    domain = Domain.valueOf(domain),
    skill = skill,
    difficulty = Difficulty.valueOf(difficulty),
    type = QuestionType.valueOf(type),
    prompt = prompt,
    correctAnswer = correctAnswer,
    explanation = explanation,
    passage = passage,
    choices = choices?.map { AnswerChoice(it.label, it.text) },
    imageUrl = imageUrl,
)

/** Rejects malformed remote rows before they can replace good cached data. Syllabus: Ch11 Internet */
fun QuestionDto.validate() {
    require(id.isNotBlank()) { "Question id is blank" }
    require(prompt.isNotBlank()) { "Question $id has no prompt" }
    Section.valueOf(section)
    Domain.valueOf(domain)
    Difficulty.valueOf(difficulty)
    QuestionType.valueOf(type)
}
