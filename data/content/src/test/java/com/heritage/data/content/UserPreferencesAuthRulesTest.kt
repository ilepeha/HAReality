package com.heritage.data.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPreferencesAuthRulesTest {
    @Test
    fun validateInputsRejectsBlankCredentials() {
        val result = LocalAuthRules.validateInputs(username = "", password = "")
        assertTrue(result is AuthResult.Failure)
        assertEquals("Email and password are required.", (result as AuthResult.Failure).message)
    }

    @Test
    fun canLoginRejectsMismatchedCredentials() {
        val result = LocalAuthRules.canLogin(
            storedUsername = "user",
            storedHash = "hash",
            enteredUsername = "user",
            enteredHash = "wrong_hash"
        )
        assertTrue(result is AuthResult.Failure)
        assertEquals("Unable to sign in with provided credentials.", (result as AuthResult.Failure).message)
    }

    @Test
    fun canLoginAcceptsMatchingCredentials() {
        val result = LocalAuthRules.canLogin(
            storedUsername = "user@example.com",
            storedHash = "hash",
            enteredUsername = "user@example.com",
            enteredHash = "hash"
        )

        assertNull(result)
    }

    @Test
    fun validateStrongPasswordRejectsWeakCases() {
        assertEquals(
            "Password needs at least one uppercase letter.",
            LocalAuthRules.validateStrongPassword("password1!")?.message
        )
        assertEquals(
            "Password needs at least one lowercase letter.",
            LocalAuthRules.validateStrongPassword("PASSWORD1!")?.message
        )
        assertEquals(
            "Password needs at least one number.",
            LocalAuthRules.validateStrongPassword("Password!")?.message
        )
        assertEquals(
            "Password needs at least one special character.",
            LocalAuthRules.validateStrongPassword("Password1")?.message
        )
        assertNull(LocalAuthRules.validateStrongPassword("Password1!"))
    }

    @Test
    fun validateNameSupportsInternationalAndRejectsInvalid() {
        assertEquals(
            "First name must be at least 2 characters.",
            LocalAuthRules.validateName("First name", "A", required = true)?.message
        )
        assertEquals(
            "Please enter a valid Last name.",
            LocalAuthRules.validateName("Last name", "1234", required = true)?.message
        )
        assertNull(LocalAuthRules.validateName("First name", "Élodie", required = true))
        assertNull(LocalAuthRules.validateName("Last name", "İnanç", required = true))
    }

    @Test
    fun validateBirthDateRejectsFutureAndInvalid() {
        assertEquals(
            "Please enter a valid birth date.",
            LocalAuthRules.validateBirthDate("not-a-date")?.message
        )
        assertEquals(
            "Birth date cannot be in the future.",
            LocalAuthRules.validateBirthDate("2999-01-01")?.message
        )
        assertNull(LocalAuthRules.validateBirthDate(""))
        assertNull(LocalAuthRules.validateBirthDate("1990-05-21"))
        assertNull(LocalAuthRules.validateBirthDate("21/05/1990"))
        assertNull(LocalAuthRules.validateBirthDate("21.05.1990"))
        assertNull(LocalAuthRules.validateBirthDate("05/21/1990"))
    }

    @Test
    fun normalizeEmailTrimsAndLowercases() {
        assertEquals(
            "name@example.com",
            LocalAuthRules.normalizeEmail("  Name@Example.COM  ")
        )
    }

    @Test
    fun normalizeBirthDateInputFormatsPlainDigits() {
        assertEquals("21.05.1990", LocalAuthRules.normalizeBirthDateInput("21051990"))
        assertEquals("21.05.199", LocalAuthRules.normalizeBirthDateInput("2105199"))
        assertEquals("21.05", LocalAuthRules.normalizeBirthDateInput("2105"))
    }
}
