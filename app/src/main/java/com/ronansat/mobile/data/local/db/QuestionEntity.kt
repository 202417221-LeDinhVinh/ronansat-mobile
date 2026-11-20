package com.ronansat.mobile.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.ronansat.mobile.domain.model.AnswerChoice
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section

/**
 * Room entity mirroring [Question].
 * Syllabus: Ch9 Persistence
 */
@Entity(tableName = "questions")
@TypeConverters(Converters::class)
data class QuestionEntity(
    @PrimaryKey val id: String,
    val section: Section,
    val domain: Domain,
    val skill: String,
    val difficulty: Difficulty,
    val type: QuestionType,
    val prompt: String,
    val correctAnswer: String,
    val explanation: String,
    val passage: String? = null,
    val choices: List<AnswerChoice>? = null,
    val imageUrl: String? = null,
) {
    fun toDomain(): Question = Question(
        id = id,
        section = section,
        domain = domain,
        skill = skill,
        difficulty = difficulty,
        type = type,
        prompt = prompt,
        correctAnswer = correctAnswer,
        explanation = explanation,
        passage = passage,
        choices = choices,
        imageUrl = imageUrl,
    )

    companion object {
        fun fromDomain(question: Question): QuestionEntity = QuestionEntity(
            id = question.id,
            section = question.section,
            domain = question.domain,
            skill = question.skill,
            difficulty = question.difficulty,
            type = question.type,
            prompt = question.prompt,
            correctAnswer = question.correctAnswer,
            explanation = question.explanation,
            passage = question.passage,
            choices = question.choices,
            imageUrl = question.imageUrl,
        )
    }
}
