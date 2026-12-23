package com.kingzcheung.xime.ui.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 双栏候选的上划判定：向上、够远、纵向主导才上屏译文；其他方向留给候选滚动/点按或直接取消。 */
class CandidateBilingualSwipeTest {
    private val threshold = 36f

    @Test fun `an upward drag past the threshold commits the translation`() {
        assertTrue(translationSwipeCommitted(totalDx = 0f, totalDy = -50f, thresholdPx = threshold))
        assertTrue(translationSwipeCommitted(totalDx = 16f, totalDy = -50f, thresholdPx = threshold))
    }

    @Test fun `short upward drags stay taps or long presses`() {
        assertFalse(translationSwipeCommitted(totalDx = 0f, totalDy = -35f, thresholdPx = threshold))
        assertFalse(translationSwipeCommitted(totalDx = 0f, totalDy = -1f, thresholdPx = threshold))
    }

    @Test fun `downward horizontal and diagonally sideways drags never commit`() {
        assertFalse(translationSwipeCommitted(totalDx = 0f, totalDy = 60f, thresholdPx = threshold))
        assertFalse(translationSwipeCommitted(totalDx = 80f, totalDy = -40f, thresholdPx = threshold))
        assertFalse(translationSwipeCommitted(totalDx = 50f, totalDy = -50f, thresholdPx = threshold))
    }

    @Test fun `a missing threshold disables the gesture`() {
        assertFalse(translationSwipeCommitted(totalDx = 0f, totalDy = -100f, thresholdPx = 0f))
        assertFalse(translationSwipeCommitted(totalDx = 0f, totalDy = -100f, thresholdPx = Float.NaN))
    }

    @Test fun `bilingual translations survive candidate bar state construction and never replace comments`() {
        val state = CandidateBarState.from(
            candidates = listOf("你好", "拟好"),
            candidateComments = listOf("ni hao", "ni hao"),
            inputText = "nihao",
            isComposing = true,
            associationCandidates = emptyList(),
            isShowingRecentClipboard = false,
            hasNextPage = false,
            translations = listOf("hello", ""),
        ) as CandidateBarState.ChineseCandidates
        assertEquals(listOf("hello", ""), state.translations)
        assertEquals(listOf("ni hao", "ni hao"), state.comments)
    }
}
