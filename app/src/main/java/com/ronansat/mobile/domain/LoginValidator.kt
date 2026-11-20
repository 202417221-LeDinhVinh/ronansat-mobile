package com.ronansat.mobile.domain

import com.ronansat.mobile.util.isValidEmail

/**
 * Outcome of validating the login form.
 * Syllabus: Ch3 Classes and objects
 */
data class LoginValidationResult(
    val isNameValid: Boolean,
    val isEmailValid: Boolean,
) {
    val isValid: Boolean
        get() = isNameValid && isEmailValid
}

/**
 * Pure validation rules for the login screen, kept free of Android types so they can be unit tested.
 * Syllabus: Ch2 Kotlin functions
 */
object LoginValidator {

    fun validate(name: String, email: String): LoginValidationResult =
        LoginValidationResult(
            isNameValid = isNameValid(name),
            isEmailValid = isEmailValid(email),
        )

    fun isNameValid(name: String): Boolean = name.isNotBlank()

    fun isEmailValid(email: String): Boolean = email.isValidEmail()
}
