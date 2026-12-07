package com.cpsc411a.projectapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountInputValidatorTest {
    @Test
    fun validRegistrationTrimsAndNormalizesIdentity() {
        val result = AccountInputValidator.validateRegistration(
            displayNameInput = "  Study Tester ",
            usernameInput = " Study.Tester ",
            emailInput = " STUDY@example.com ",
            password = "strong-pass-1",
            confirmation = "strong-pass-1"
        )

        assertNull(result.error)
        assertEquals("Study Tester", result.displayName)
        assertEquals("study.tester", result.username)
        assertEquals("study@example.com", result.email)
    }

    @Test
    fun rejectsInvalidNameUsernameAndEmail() {
        assertEquals(
            "Enter your name.",
            registration(displayName = " ").error
        )
        assertEquals(
            "Username must be 3-30 letters, numbers, dots, dashes, or underscores.",
            registration(username = "ab").error
        )
        assertEquals(
            "Enter a valid email address.",
            registration(email = "not-an-email").error
        )
    }

    @Test
    fun rejectsShortOrMismatchedPasswords() {
        assertEquals(
            "Use a password with at least 8 characters.",
            registration(password = "short", confirmation = "short").error
        )
        assertEquals(
            "Passwords do not match.",
            registration(password = "long-enough", confirmation = "different").error
        )
    }

    @Test
    fun loginRequiresUsernameAndPasswordAndNormalizesUsername() {
        assertEquals(
            "Enter your username and password.",
            AccountInputValidator.validateLogin("  ", "secret")
        )
        assertEquals(
            "Enter your username and password.",
            AccountInputValidator.validateLogin("studytester", "")
        )
        assertNull(AccountInputValidator.validateLogin(" STUDYTESTER ", "secret"))
        assertEquals("studytester", AccountInputValidator.normalizeLogin(" STUDYTESTER "))
    }

    @Test
    fun profileRequiresNameAndValidUsername() {
        assertEquals(
            "Enter your name.",
            AccountInputValidator.validateProfile(" ", "valid-user")
        )
        assertEquals(
            "Username must be 3-30 letters, numbers, dots, dashes, or underscores.",
            AccountInputValidator.validateProfile("Tester", "bad username")
        )
        assertNull(AccountInputValidator.validateProfile(" Tester ", " TESTER_1 "))
        assertEquals("tester_1", AccountInputValidator.normalizeUsername(" TESTER_1 "))
    }

    @Test
    fun passwordChangeRequiresCorrectlyConfirmedDifferentPassword() {
        assertEquals(
            "Enter your current password.",
            AccountInputValidator.validatePasswordChange("", "new-password", "new-password")
        )
        assertEquals(
            "Use a new password with at least 8 characters.",
            AccountInputValidator.validatePasswordChange("old-password", "short", "short")
        )
        assertEquals(
            "New passwords do not match.",
            AccountInputValidator.validatePasswordChange(
                "old-password",
                "new-password",
                "other-password"
            )
        )
        assertEquals(
            "Choose a new password different from your current one.",
            AccountInputValidator.validatePasswordChange(
                "same-password",
                "same-password",
                "same-password"
            )
        )
        assertNull(
            AccountInputValidator.validatePasswordChange(
                "old-password",
                "new-password",
                "new-password"
            )
        )
    }

    @Test
    fun accountDeletionRequiresPassword() {
        assertEquals(
            "Enter your password to delete your account.",
            AccountInputValidator.validateAccountDeletion("")
        )
        assertNull(AccountInputValidator.validateAccountDeletion("current-password"))
    }

    private fun registration(
        displayName: String = "Tester",
        username: String = "studytester",
        email: String = "tester@example.com",
        password: String = "strong-pass-1",
        confirmation: String = password
    ) = AccountInputValidator.validateRegistration(
        displayName,
        username,
        email,
        password,
        confirmation
    )
}
