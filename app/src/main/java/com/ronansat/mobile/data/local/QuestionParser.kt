package com.ronansat.mobile.data.local

import android.content.Context
import com.ronansat.mobile.domain.model.AnswerChoice
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads the bundled question JSON into [Question] objects.
 * Syllabus: Ch3 Classes and objects
 */
object QuestionParser {

    private const val READING_ASSET = "questions_rw.json"
    private const val MATH_ASSET = "questions_math.json"

    /**
     * Loads and combines the reading/writing and math asset files.
     * Syllabus: Ch4 App structure
     */
    fun loadFromAssets(context: Context): List<Question> =
        listOf(READING_ASSET, MATH_ASSET).flatMap { assetName ->
            val json = context.assets.open(assetName).bufferedReader().use { it.readText() }
            parse(json)
        }

    /**
     * Parses a JSON array of questions, failing with the question id on malformed data.
     * Syllabus: Ch1 Kotlin basics
     */
    fun parse(json: String): List<Question> {
        val array = JSONArray(json)
        val questions = mutableListOf<Question>()
        for (index in 0 until array.length()) {
            questions += parseQuestion(array.getJSONObject(index))
        }
        return questions
    }

    private fun parseQuestion(json: JSONObject): Question {
        val id = json.optString("id", "unknown")
        try {
            val choices = if (json.isNull("choices")) {
                null
            } else {
                val choiceArray = json.getJSONArray("choices")
                (0 until choiceArray.length()).map { index ->
                    val choice = choiceArray.getJSONObject(index)
                    AnswerChoice(
                        label = choice.getString("label"),
                        text = choice.getString("text"),
                    )
                }
            }
            return Question(
                id = id,
                section = Section.valueOf(json.getString("section")),
                domain = Domain.valueOf(json.getString("domain")),
                skill = json.getString("skill"),
                difficulty = Difficulty.valueOf(json.getString("difficulty")),
                type = QuestionType.valueOf(json.getString("type")),
                prompt = json.getString("prompt"),
                correctAnswer = json.getString("correctAnswer"),
                explanation = json.getString("explanation"),
                passage = json.optNullableString("passage"),
                choices = choices,
                imageUrl = json.optNullableString("imageUrl"),
            )
        } catch (exception: Exception) {
            throw IllegalArgumentException(
                "Invalid question '$id': ${exception.message}",
                exception,
            )
        }
    }

    private fun JSONObject.optNullableString(name: String): String? =
        if (!has(name) || isNull(name)) null else getString(name)
}
