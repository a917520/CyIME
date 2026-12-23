package com.kingzcheung.xime.translate

import com.kingzcheung.xime.settings.BilingualTranslationSource
import com.kingzcheung.xime.settings.BilingualTranslationTarget
import com.kingzcheung.xime.settings.CandidateTranslationOrigin
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** 双栏插件译文的缓存、清理、优先级与展开候选的补译规则；不依赖网络或原生模型。 */
class CandidateModelTranslationTest {
    @get:Rule val temp = TemporaryFolder()

    @Before fun clearBefore() {
        CandidateModelTranslation.clear()
        BilingualMemoryDictionary.resetForTest()
    }

    @After fun clearAfter() {
        CandidateModelTranslation.clear()
        BilingualMemoryDictionary.resetForTest()
    }

    @Test fun pluginTranslationIsCachedPerTargetAndText() {
        CandidateModelTranslation.put("你好", BilingualTranslationTarget.ENGLISH, "Hello\nworld")
        assertEquals("Hello world", CandidateModelTranslation.peek("你好", BilingualTranslationTarget.ENGLISH))
        assertNull("日文目标不能拿到英文缓存", CandidateModelTranslation.peek("你好", BilingualTranslationTarget.JAPANESE))
        assertNull("别的候选不能拿到这条译文", CandidateModelTranslation.peek("拟好", BilingualTranslationTarget.ENGLISH))
        assertEquals(CandidateTranslationOrigin.PLUGIN to "Hello world",
            resolveBilingualTranslation("你好", BilingualTranslationSource.PLUGIN, BilingualTranslationTarget.ENGLISH))
    }

    @Test fun pluginOnlyDoesNotUseDictionaryAndHybridFallsBackToPlugin() {
        CandidateModelTranslation.put("拟好", BilingualTranslationTarget.ENGLISH, "plan well")
        val fromPluginOnly = resolveBilingualTranslations(
            listOf("你好", "拟好"), BilingualTranslationSource.PLUGIN, BilingualTranslationTarget.ENGLISH)
        assertEquals(listOf("", "plan well"), fromPluginOnly)
        val hybrid = resolveBilingualTranslations(
            listOf("拟好"), BilingualTranslationSource.DICTIONARY_AND_PLUGIN, BilingualTranslationTarget.ENGLISH)
        assertEquals(listOf("plan well"), hybrid)
        assertEquals(listOf(""), resolveBilingualTranslations(
            listOf("拟好"), BilingualTranslationSource.DICTIONARY, BilingualTranslationTarget.ENGLISH))
    }

    @Test fun modelOutputIsTrimmedToSingleLineAndEmptyIsRejected() {
        assertEquals("we eat", cleanCandidateModelTranslation("  we\n eat  "))
        assertNull(cleanCandidateModelTranslation(" \n\t "))
        assertTrue(BilingualTranslationTarget.entries.map { it.code }.containsAll(listOf("en", "ja", "ko")))
    }

    @Test fun modelAddedSentenceDotIsNotShownOrCommitted() {
        assertEquals("Come and play the king", cleanCandidateModelTranslation("Come and play the king."))
        assertEquals("你好", cleanCandidateModelTranslation("你好。"))
        assertEquals("What?", cleanCandidateModelTranslation("What?"))
        assertEquals("U.S.", cleanCandidateModelTranslation("U.S."))
        assertEquals("Hello...", cleanCandidateModelTranslation("Hello..."))
    }

    @Test fun memoryDictionaryTakesPriorityOverDictionaryAndPluginCache() {
        val file = temp.newFile("memory.tsv")
        file.writeText("# 头\n我们\twe two\tzh>en\topenai|https://api.test/v1|gpt-x\n")
        BilingualMemoryDictionary.loadForTest(file)
        BilingualMemoryDictionary.setSelectedModelForTest("openai|https://api.test/v1|gpt-x")
        BilingualMemoryDictionary.setProviderKeyForTest("openai|https://api.test/v1|gpt-x")
        CandidateModelTranslation.put("我们", BilingualTranslationTarget.ENGLISH, "we")
        // 记忆词库最优先：即使词典/缓存里有别的译文，也用记忆里的。
        assertEquals(CandidateTranslationOrigin.MEMORY to "we two",
            resolveBilingualTranslation("我们", BilingualTranslationSource.DICTIONARY_AND_PLUGIN, BilingualTranslationTarget.ENGLISH))
        assertEquals(listOf("we two"), resolveBilingualTranslations(
            listOf("我们"), BilingualTranslationSource.DICTIONARY, BilingualTranslationTarget.ENGLISH))
    }

    @Test fun memoryLookupFallsBackWhenModelNotSelectedOrDisabled() {
        val file = temp.newFile("memory.tsv")
        file.writeText("我们\twe two\tzh>en\tspark\n")
        BilingualMemoryDictionary.loadForTest(file)
        // 「自动」但当前接口不是 spark：记忆不命中，落到插件缓存。
        BilingualMemoryDictionary.setProviderKeyForTest("openai|https://api.test/v1|gpt-x")
        CandidateModelTranslation.put("我们", BilingualTranslationTarget.ENGLISH, "we")
        assertEquals(CandidateTranslationOrigin.PLUGIN to "we",
            resolveBilingualTranslation("我们", BilingualTranslationSource.PLUGIN, BilingualTranslationTarget.ENGLISH))
        // 选了 spark 的记录：命中记忆。
        BilingualMemoryDictionary.setSelectedModelForTest("spark")
        assertEquals(CandidateTranslationOrigin.MEMORY to "we two",
            resolveBilingualTranslation("我们", BilingualTranslationSource.PLUGIN, BilingualTranslationTarget.ENGLISH))
        // 关掉自学习词库：回到插件缓存。
        BilingualMemoryDictionary.enabled = false
        assertEquals(CandidateTranslationOrigin.PLUGIN to "we",
            resolveBilingualTranslation("我们", BilingualTranslationSource.PLUGIN, BilingualTranslationTarget.ENGLISH))
    }

    @Test fun expandedCandidatesTranslateOnlyTheFirstConfiguredWords() {
        assertEquals(0..19, expandedTranslationWordRange(total = 100, limit = 20))
        assertEquals(0..4, expandedTranslationWordRange(total = 5, limit = 20))
        assertNull(expandedTranslationWordRange(total = 0, limit = 20))
        assertNull(expandedTranslationWordRange(total = 10, limit = 0))
        assertEquals(20, DEFAULT_EXPANDED_TRANSLATION_LIMIT)
    }

    @Test fun liveTranslationWaitsForTheDebounceAfterKeyRelease() {
        assertEquals(300L, LIVE_TRANSLATION_DEBOUNCE_MS)
    }

    @Test fun providerModelKeyDistinguishesOnlineModels() {
        assertEquals("openai|https://api.test/v1|gpt-4o-mini",
            providerModelKey(OnlineTranslateProvider.OpenAi("https://api.test/v1", "gpt-4o-mini", "key")))
        assertEquals("spark", providerModelKey(OnlineTranslateProvider.Spark("pw")))
        assertEquals("its", providerModelKey(OnlineTranslateProvider.XunfeiIts("id", "key", "secret")))
        assertEquals(OFFLINE_MODEL_KEY, providerModelKey(OnlineTranslateProvider.None))
        assertEquals(OFFLINE_MODEL_KEY, providerModelKey(OnlineTranslateProvider.Incomplete("没填")))
        assertEquals("离线翻译模型", modelDisplayName(OFFLINE_MODEL_KEY))
        assertEquals("讯飞星火", modelDisplayName("spark"))
        assertTrue(modelDisplayName("openai|https://api.test/v1|gpt-4o-mini").contains("gpt-4o-mini"))
        assertEquals("https://api.test/v1", modelLink("openai|https://api.test/v1|gpt-4o-mini"))
        assertEquals(ClipboardTranslator.SPARK_URL, modelLink("spark"))
        assertEquals(ClipboardTranslator.ITS_URL, modelLink("its"))
        assertNull(modelLink(OFFLINE_MODEL_KEY))
        assertNull(modelLink("custom"))
    }
}
