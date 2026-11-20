package com.ronansat.mobile.data.local.db

import androidx.room.ColumnInfo

/**
 * Row returned by the wrong-answer join query.
 * Syllabus: Ch9 Persistence
 */
data class WrongAnswerRow(
    @ColumnInfo(name = "attemptId") val attemptId: Long,
    @ColumnInfo(name = "questionId") val questionId: String,
    @ColumnInfo(name = "answer") val answer: String?,
    @ColumnInfo(name = "correct") val correct: Boolean,
    @ColumnInfo(name = "flagged") val flagged: Boolean,
    @ColumnInfo(name = "section") val section: String,
    @ColumnInfo(name = "domain") val domain: String,
    @ColumnInfo(name = "skill") val skill: String,
    @ColumnInfo(name = "difficulty") val difficulty: String,
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "prompt") val prompt: String,
    @ColumnInfo(name = "correctAnswer") val correctAnswer: String,
    @ColumnInfo(name = "explanation") val explanation: String,
    @ColumnInfo(name = "passage") val passage: String?,
    @ColumnInfo(name = "choices") val choices: String?,
    @ColumnInfo(name = "imageUrl") val imageUrl: String?,
) {
    fun toQuestion(): com.ronansat.mobile.domain.model.Question =
        com.ronansat.mobile.domain.model.Question(
            id = questionId,
            section = com.ronansat.mobile.domain.model.Section.valueOf(section),
            domain = com.ronansat.mobile.domain.model.Domain.valueOf(domain),
            skill = skill,
            difficulty = com.ronansat.mobile.domain.model.Difficulty.valueOf(difficulty),
            type = com.ronansat.mobile.domain.model.QuestionType.valueOf(type),
            prompt = prompt,
            correctAnswer = correctAnswer,
            explanation = explanation,
            passage = passage,
            choices = choices?.let { json ->
                val array = org.json.JSONArray(json)
                (0 until array.length()).map { i ->
                    val o = array.getJSONObject(i)
                    com.ronansat.mobile.domain.model.AnswerChoice(o.getString("label"), o.getString("text"))
                }
            },
            imageUrl = imageUrl,
        )
}
