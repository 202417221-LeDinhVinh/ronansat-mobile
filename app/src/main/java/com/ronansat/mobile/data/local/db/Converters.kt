package com.ronansat.mobile.data.local.db

import androidx.room.TypeConverter
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import org.json.JSONArray
import org.json.JSONObject

/**
 * Room type converters for enums and JSON-backed choice lists.
 * Syllabus: Ch9 Persistence
 */
class Converters {

    @TypeConverter
    fun sectionToString(value: Section?): String? = value?.name

    @TypeConverter
    fun stringToSection(value: String?): Section? = value?.let { Section.valueOf(it) }

    @TypeConverter
    fun domainToString(value: Domain?): String? = value?.name

    @TypeConverter
    fun stringToDomain(value: String?): Domain? = value?.let { Domain.valueOf(it) }

    @TypeConverter
    fun difficultyToString(value: Difficulty?): String? = value?.name

    @TypeConverter
    fun stringToDifficulty(value: String?): Difficulty? = value?.let { Difficulty.valueOf(it) }

    @TypeConverter
    fun questionTypeToString(value: QuestionType?): String? = value?.name

    @TypeConverter
    fun stringToQuestionType(value: String?): QuestionType? = value?.let { QuestionType.valueOf(it) }

    @TypeConverter
    fun choicesToJson(choices: List<com.ronansat.mobile.domain.model.AnswerChoice>?): String? {
        if (choices == null) return null
        val array = JSONArray()
        choices.forEach { choice ->
            array.put(JSONObject().apply {
                put("label", choice.label)
                put("text", choice.text)
            })
        }
        return array.toString()
    }

    @TypeConverter
    fun jsonToChoices(value: String?): List<com.ronansat.mobile.domain.model.AnswerChoice>? {
        if (value.isNullOrBlank()) return null
        val array = JSONArray(value)
        val result = mutableListOf<com.ronansat.mobile.domain.model.AnswerChoice>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            result += com.ronansat.mobile.domain.model.AnswerChoice(
                label = obj.getString("label"),
                text = obj.getString("text"),
            )
        }
        return result
    }
}
