package com.ronansat.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.ronansat.mobile.domain.model.AnswerChoice
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import com.ronansat.mobile.ui.components.ScoreRing
import com.ronansat.mobile.ui.login.LoginForm
import com.ronansat.mobile.ui.login.LoginUiState
import com.ronansat.mobile.ui.practice.PracticeSetupForm
import com.ronansat.mobile.ui.practice.PracticeSetupUiState
import com.ronansat.mobile.ui.test.TestContent
import com.ronansat.mobile.ui.test.TestUiState
import com.ronansat.mobile.ui.theme.RonanSatTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Compose UI tests for the key interactive flows, replacing the old fragment screenshot tests.
 * Each test follows Arrange-Act-Assert on the stateless screen content.
 * Syllabus: Ch5 Compose UI testing
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ComposeScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun question(id: String) = Question(
        id = id,
        section = Section.MATH,
        domain = Domain.ALGEBRA,
        skill = "skill",
        difficulty = Difficulty.EASY,
        type = QuestionType.MULTIPLE_CHOICE,
        prompt = "Prompt $id",
        correctAnswer = "A",
        explanation = "Explanation",
        choices = listOf(
            AnswerChoice("A", "Choice A"),
            AnswerChoice("B", "Choice B"),
        ),
    )

    @Test
    fun loginForm_emptyFields_disablesContinue() {
        // Arrange: an empty form.
        composeRule.setContent {
            RonanSatTheme {
                LoginForm(
                    state = LoginUiState(),
                    nameError = null,
                    emailError = null,
                    submitEnabled = false,
                    onNameChanged = {},
                    onEmailChanged = {},
                    onRememberMeChanged = {},
                    onSubmit = {},
                )
            }
        }

        // Act + Assert: the headline shows and Continue is disabled.
        composeRule.onNodeWithText("Welcome to RonanSAT").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").assertIsNotEnabled()
    }

    @Test
    fun loginForm_invalidEmail_showsError() {
        // Arrange: an invalid email with its error message.
        composeRule.setContent {
            RonanSatTheme {
                LoginForm(
                    state = LoginUiState(name = "Ada", email = "not-an-email"),
                    nameError = null,
                    emailError = "Enter a valid email.",
                    submitEnabled = false,
                    onNameChanged = {},
                    onEmailChanged = {},
                    onRememberMeChanged = {},
                    onSubmit = {},
                )
            }
        }

        // Assert: the error text is visible and Continue stays disabled.
        composeRule.onNodeWithText("Enter a valid email.").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").assertIsNotEnabled()
    }

    @Test
    fun loginForm_typingName_callsCallback() {
        // Arrange: capture name changes.
        var latest = ""
        composeRule.setContent {
            RonanSatTheme {
                LoginForm(
                    state = LoginUiState(),
                    nameError = null,
                    emailError = null,
                    submitEnabled = false,
                    onNameChanged = { latest = it },
                    onEmailChanged = {},
                    onRememberMeChanged = {},
                    onSubmit = {},
                )
            }
        }

        // Act: type into the name field.
        composeRule.onNodeWithText("Full name").performTextInput("Ada")

        // Assert: the hoisted callback received the text.
        assert(latest == "Ada") { "expected Ada but was $latest" }
    }

    @Test
    fun practiceSetupForm_noMatches_disablesStart() {
        // Arrange: a filter combination that matches nothing.
        composeRule.setContent {
            RonanSatTheme {
                PracticeSetupForm(
                    state = PracticeSetupUiState(canStart = false, matches = 0),
                    onSectionSelected = {},
                    onToggleDomain = {},
                    onDifficultySelected = {},
                    onQuestionCountChanged = {},
                    onTimedChanged = {},
                    onStartTest = {},
                )
            }
        }

        // Assert: the empty message shows and Start is disabled.
        composeRule.onNodeWithText("No questions match this filter.").performScrollTo()
        composeRule.onNodeWithText("No questions match this filter.").assertIsDisplayed()
        composeRule.onNodeWithText("Start test").performScrollTo()
        composeRule.onNodeWithText("Start test").assertIsNotEnabled()
    }

    @Test
    fun practiceSetupForm_matches_enablesStart() {
        // Arrange: a filter combination with matches.
        var started = false
        composeRule.setContent {
            RonanSatTheme {
                PracticeSetupForm(
                    state = PracticeSetupUiState(canStart = true, matches = 12),
                    onSectionSelected = {},
                    onToggleDomain = {},
                    onDifficultySelected = {},
                    onQuestionCountChanged = {},
                    onTimedChanged = {},
                    onStartTest = { started = true },
                )
            }
        }

        // Act: press Start test.
        composeRule.onNodeWithText("Start test").performScrollTo()
        composeRule.onNodeWithText("Start test").assertIsEnabled()
        composeRule.onNodeWithText("Start test").performClick()

        // Assert: the start callback fired.
        assert(started) { "expected Start test to invoke onStartTest" }
    }

    @Test
    fun testContent_selectsChoiceAndFinishes() {
        // Arrange: a single-question last-question test.
        val questions = listOf(question("q1"))
        var selected = ""
        var submitted = false
        composeRule.setContent {
            RonanSatTheme {
                TestContent(
                    state = TestUiState(questions = questions),
                    question = questions[0],
                    showTimer = false,
                    onSelectChoice = { selected = it },
                    onStudentResponseChanged = {},
                    onToggleFlag = {},
                    onPrevious = {},
                    onNext = {},
                    onOpenNavigator = {},
                    onSubmit = { submitted = true },
                )
            }
        }

        // Act: pick choice B, then finish from the last question.
        composeRule.onNodeWithText("Question 1 of 1").assertIsDisplayed()
        composeRule.onNodeWithText("Choice B").performClick()
        composeRule.onNodeWithText("Finish").performClick()

        // Assert: the hoisted callbacks fired with the right values.
        assert(selected == "B") { "expected B but was $selected" }
        assert(submitted) { "expected Finish to invoke onSubmit" }
    }

    @Test
    fun scoreRing_showsScore() {
        // Arrange + Act: render the ring with a score.
        composeRule.setContent {
            RonanSatTheme {
                ScoreRing(score = 1250)
            }
        }

        // Assert: the score number is displayed.
        composeRule.onNodeWithText("1250").assertIsDisplayed()
    }
}
