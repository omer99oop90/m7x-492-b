package com.example.gameformywords.ui.screens

import com.example.gameformywords.ui.utils.StarRatingCalculator
import org.junit.Assert.*
import org.junit.Test

class ChoiceGameViewModelTest {

    @Test
    fun testTimeFormatting() {
        val seconds = 65
        val mins = seconds / 60
        val secs = seconds % 60
        val formatted = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
        assertEquals("01:05", formatted)
    }

    @Test
    fun testGameStateDefaultValues() {
        val state = ChoiceGameState()
        assertEquals(0, state.currentQuestionIndex)
        assertEquals(0, state.totalQuestions)
        assertEquals("", state.questionText)
        assertTrue(state.options.isEmpty())
        assertNull(state.selectedOption)
        assertNull(state.isCorrect)
    }

    @Test
    fun testStarRatingCalculator_threeStarsOnZeroErrorsWithinIdealTime() {
        val stars = StarRatingCalculator.calculateStars(
            gameType = StarRatingCalculator.GameType.CHOICE,
            numberOfWords = 5,
            errors = 0,
            timeTakenSeconds = 40,
            difficulty = "BEGINNER"
        )
        assertEquals(3, stars)
    }

    @Test
    fun testStarRatingCalculator_oneStarWhenTooManyErrorsEvenIfFast() {
        val stars = StarRatingCalculator.calculateStars(
            gameType = StarRatingCalculator.GameType.CHOICE,
            numberOfWords = 5,
            errors = 5,
            timeTakenSeconds = 10,
            difficulty = "BEGINNER"
        )
        assertEquals(1, stars)
    }

    @Test
    fun testStarRatingCalculator_twoStarsOnModerateErrorsWithinAllowedTime() {
        val stars = StarRatingCalculator.calculateStars(
            gameType = StarRatingCalculator.GameType.CHOICE,
            numberOfWords = 5,
            errors = 2,
            timeTakenSeconds = 60,
            difficulty = "BEGINNER"
        )
        assertEquals(2, stars)
    }
}
