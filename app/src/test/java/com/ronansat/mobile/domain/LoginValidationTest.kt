package com.ronansat.mobile.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginValidationTest {

    @Test
    fun validNameAndEmail() {
        val result = LoginValidator.validate("Ada", "ada@example.com")
        assertTrue(result.isNameValid)
        assertTrue(result.isEmailValid)
        assertTrue(result.isValid)
    }

    @Test
    fun blankNameInvalid() {
        val result = LoginValidator.validate("   ", "ada@example.com")
        assertFalse(result.isNameValid)
        assertFalse(result.isValid)
    }

    @Test
    fun malformedEmailInvalid() {
        val result = LoginValidator.validate("Ada", "not-an-email")
        assertTrue(result.isNameValid)
        assertFalse(result.isEmailValid)
        assertFalse(result.isValid)
    }

    @Test
    fun isValidEmailHelper() {
        assertTrue(LoginValidator.isEmailValid("a@b.co"))
        assertFalse(LoginValidator.isEmailValid(""))
    }
}
