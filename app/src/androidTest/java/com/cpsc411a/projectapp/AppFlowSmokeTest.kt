package com.cpsc411a.projectapp

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.cpsc411a.projectapp.ui.theme.ProjectappTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.UUID

class AppFlowSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun registeringAccountOpensDiscovery() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences("local_auth", Context.MODE_PRIVATE)
        val previousEmail = preferences.getString("email", null)
        preferences.edit().remove("email").commit()

        val username = "ui${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val email = "$username@example.com"

        try {
            composeRule.setContent {
                ProjectappTheme {
                    App()
                }
            }

            composeRule.onNodeWithText("Create a new account").performClick()
            composeRule.onNodeWithText("Your name").performTextInput("UI Tester")
            composeRule.onNodeWithText("Username").performTextInput(username)
            composeRule.onNodeWithText("Email").performTextInput(email)
            composeRule.onNodeWithText("Password").performTextInput("test-password-2026")
            composeRule.onNodeWithText("Confirm password")
                .performTextInput("test-password-2026")
            composeRule.onNodeWithText("Create account").performClick()

            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Signed in as $email")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Discover Study Spots").performClick()
            composeRule.onNodeWithText("Study Spots Near You").assertIsDisplayed()
            composeRule.onNodeWithText("Search spots").assertIsDisplayed()
        } finally {
            restoreEmail(preferences, previousEmail)
        }
    }

    @Test
    fun registeredUserCanNavigateFromHomeToFavorites() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences("local_auth", Context.MODE_PRIVATE)
        val previousEmail = preferences.getString("email", null)
        val username = "nav${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val email = "$username@example.com"
        assertTrue(
            LocalAccountRepository(AppDatabase.getInstance(context).localAccountDao())
                .createAccount(
                    "Navigation Tester",
                    email,
                    username,
                    "test-password-2026".toCharArray()
                )
        )
        preferences.edit().putString("email", email).commit()

        try {
            composeRule.setContent {
                ProjectappTheme {
                    App()
                }
            }

            @Test
            fun homeControlsRemainReachableAtLargeFontScale() {
                composeRule.setContent {
                    val density = LocalDensity.current
                    CompositionLocalProvider(
                        LocalDensity provides Density(density.density, fontScale = 1.8f)
                    ) {
                        ProjectappTheme {
                            com.cpsc411a.projectapp.screens.HomeScreenContent(
                                onDiscoverClick = {},
                                onFavoritesClick = {}
                            )
                        }
                    }
                }

                composeRule.onNodeWithText("StudySpot").assertIsDisplayed()
                composeRule.onNodeWithText("Sign out").performScrollTo().assertIsDisplayed()
            }

            composeRule.onNodeWithText("Favorites").performClick()
            composeRule.onNodeWithText("Favorite Study Spots").assertIsDisplayed()
            composeRule.onNodeWithText("Go back").performClick()
            composeRule.onNodeWithText("Discover Study Spots").assertIsDisplayed()
        } finally {
            restoreEmail(preferences, previousEmail)
        }
    }

    private fun restoreEmail(
        preferences: android.content.SharedPreferences,
        email: String?
    ) {
        val editor = preferences.edit()
        if (email == null) editor.remove("email") else editor.putString("email", email)
        editor.commit()
    }
}
