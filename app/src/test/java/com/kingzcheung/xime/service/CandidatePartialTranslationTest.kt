package com.kingzcheung.xime.service

import com.kingzcheung.xime.rime.RimeCandidate
import com.kingzcheung.xime.rime.RimeProcessResult
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 双语上划选词：只有整句选完才清组合；选到一句中的一段时 Rime 还留着后续候选。 */
class CandidatePartialTranslationTest {
    private fun result(postSelectionInput: String, candidates: Array<RimeCandidate> = emptyArray(),
        preedit: String = ""): RimeProcessResult = RimeProcessResult(
        processed = true,
        committedText = "我们",
        inputText = postSelectionInput,
        preeditText = preedit,
        candidates = candidates,
        isAsciiMode = false,
        hasNextPage = false,
        hasPrevPage = false,
    )

    @Test fun selectingFirstWordOfSentenceKeepsRemainingCodeAndCandidates() {
        val partial = result("chifan", arrayOf(RimeCandidate("吃饭", "")))
        assertTrue("选中我们后，后面的吃饭要继续可选", partial.leavesCompositionAfterSelection())
    }

    @Test fun remainderWithOnlyPreeditStillCountsAsComposing() {
        assertTrue(result("", preedit = "chi'fan").leavesCompositionAfterSelection())
    }

    @Test fun selectingLastWordEndsComposition() {
        assertFalse(result("").leavesCompositionAfterSelection())
    }

    @Test fun consecutiveEnglishTranslationsGetOneWordSpace() {
        assertTrue(needsTranslationWordSpace("we", "eat"))
        assertTrue(needsTranslationWordSpace("Hello.", "world"))
        assertFalse(needsTranslationWordSpace("we ", "eat"))
        assertFalse(needsTranslationWordSpace("", "we"))
        assertFalse(needsTranslationWordSpace("你", "eat"))
        assertFalse(needsTranslationWordSpace("we", ", please"))
    }
}
