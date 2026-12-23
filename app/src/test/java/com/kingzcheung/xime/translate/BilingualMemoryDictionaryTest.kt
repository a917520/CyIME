package com.kingzcheung.xime.translate

import com.kingzcheung.xime.settings.BilingualTranslationTarget
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * 在线翻译自学习词库：按语言方向 + 模型区分记录、在线返回即记录（learn）、
 * 持久化、导入导出合并、修改/删除；「自动」选择跟随当前在线接口。
 */
class BilingualMemoryDictionaryTest {
    @get:Rule val temp = TemporaryFolder()

    @Before fun reset() = BilingualMemoryDictionary.resetForTest()
    @After fun clean() = BilingualMemoryDictionary.resetForTest()

    private fun memoryFile(): File = temp.newFile("memory.tsv")

    @Test fun learnRecordsImmediatelyWithLanguageAndModel() {
        val file = memoryFile()
        BilingualMemoryDictionary.learnInto(file, "我们", "we", "zh>en", "spark")
        BilingualMemoryDictionary.learnInto(file, "我们", "私たち", "zh>ja", "spark")
        BilingualMemoryDictionary.learnInto(file, "我们", "we two", "zh>en", "openai|https://api.test/v1|gpt-x")
        BilingualMemoryDictionary.setSelectedModelForTest("spark")
        assertEquals("we", BilingualMemoryDictionary.lookup("我们", BilingualTranslationTarget.ENGLISH))
        assertEquals("私たち", BilingualMemoryDictionary.lookup("我们", BilingualTranslationTarget.JAPANESE))
        assertNull("韩语方向没记录", BilingualMemoryDictionary.lookup("我们", BilingualTranslationTarget.KOREAN))
        BilingualMemoryDictionary.setSelectedModelForTest("openai|https://api.test/v1|gpt-x")
        assertEquals("同词同方向按模型区分", "we two",
            BilingualMemoryDictionary.lookup("我们", BilingualTranslationTarget.ENGLISH))
    }

    @Test fun autoSelectionFollowsCurrentProviderKey() {
        val file = memoryFile()
        BilingualMemoryDictionary.learnInto(file, "泥", "mud", "zh>en", "spark")
        BilingualMemoryDictionary.setProviderKeyForTest("spark")
        assertEquals("mud", BilingualMemoryDictionary.lookup("泥", BilingualTranslationTarget.ENGLISH))
        // 接口换成别的：自动选择不再命中 spark 的记录。
        BilingualMemoryDictionary.setProviderKeyForTest("openai|https://api.test/v1|gpt-x")
        assertNull(BilingualMemoryDictionary.lookup("泥", BilingualTranslationTarget.ENGLISH))
        // 接口还没解析出来时同样不命中（不乱猜）。
        BilingualMemoryDictionary.setProviderKeyForTest(null)
        assertNull(BilingualMemoryDictionary.lookup("泥", BilingualTranslationTarget.ENGLISH))
    }

    @Test fun persistedEntriesReloadFromFile() {
        val file = memoryFile()
        BilingualMemoryDictionary.learnInto(file, "你好", "hello", "zh>en", "its")
        BilingualMemoryDictionary.resetForTest()
        BilingualMemoryDictionary.loadForTest(file)
        BilingualMemoryDictionary.setSelectedModelForTest("its")
        assertEquals("hello", BilingualMemoryDictionary.lookup("你好", BilingualTranslationTarget.ENGLISH))
        assertEquals(listOf("its"), BilingualMemoryDictionary.distinctModels())
        assertTrue(BilingualMemoryDictionary.hasEntries)
    }

    @Test fun learnSanitizesAndSkipsInvalidEntries() {
        val file = memoryFile()
        BilingualMemoryDictionary.learnInto(file, "  你\t好 ", " hello world ", "zh>en", " spark ")
        BilingualMemoryDictionary.setSelectedModelForTest(" spark ".trim())
        assertEquals("hello world", BilingualMemoryDictionary.lookup("你 好", BilingualTranslationTarget.ENGLISH))
        // 空译文、未知语言方向不入库。
        BilingualMemoryDictionary.learnInto(file, "词", "", "zh>en", "spark")
        BilingualMemoryDictionary.learnInto(file, "词", "x", "zh>fr", "spark")
        BilingualMemoryDictionary.learnInto(file, "同语", "x", "zh>zh", "spark")
        BilingualMemoryDictionary.learnInto(file, "", "x", "zh>en", "spark")
        assertNull(BilingualMemoryDictionary.lookup("词", BilingualTranslationTarget.ENGLISH))
        assertFalse(BilingualMemoryDictionary.exportText().contains("zh>fr"))
        assertFalse(BilingualMemoryDictionary.exportText().contains("同语"))
    }

    @Test fun importMergesByLanguageAndModelAndSkipsBadLines() {
        val file = memoryFile()
        BilingualMemoryDictionary.learnInto(file, "泥", "mud", "zh>en", "spark")
        val merged = BilingualMemoryDictionary.importTextInto(file,
            "# 注释\n你\tyou\tzh>en\tspark\n泥\tmud2\tzh>en\tspark\n坏行没有制表符\n泥\tx\tzh>zh\tspark\n")
        assertEquals(2, merged)
        BilingualMemoryDictionary.setSelectedModelForTest("spark")
        assertEquals("you", BilingualMemoryDictionary.lookup("你", BilingualTranslationTarget.ENGLISH))
        assertEquals("同一条目（同语言同模型）导入覆盖旧译文", "mud2",
            BilingualMemoryDictionary.lookup("泥", BilingualTranslationTarget.ENGLISH))
        // 再导入相同内容：没有新增。
        assertEquals(0, BilingualMemoryDictionary.importTextInto(file, "你\tyou\tzh>en\tspark\n"))
    }

    @Test fun exportTextRoundTripsThroughImport() {
        val first = temp.newFile("memory-export.tsv")
        BilingualMemoryDictionary.learnInto(first, "你", "you", "zh>en", "spark")
        BilingualMemoryDictionary.learnInto(first, "你", "あなた", "zh>ja", "spark")
        val exported = BilingualMemoryDictionary.exportText()
        assertTrue(exported.contains("你\tyou\tzh>en\tspark"))
        assertTrue(exported.contains("你\tあなた\tzh>ja\tspark"))
        BilingualMemoryDictionary.resetForTest()
        val second = temp.newFile("memory-import.tsv")
        BilingualMemoryDictionary.importTextInto(second, exported)
        BilingualMemoryDictionary.setSelectedModelForTest("spark")
        assertEquals("you", BilingualMemoryDictionary.lookup("你", BilingualTranslationTarget.ENGLISH))
        assertEquals("あなた", BilingualMemoryDictionary.lookup("你", BilingualTranslationTarget.JAPANESE))
    }

    @Test fun updateAndDeletePersistAndReload() {
        val file = memoryFile()
        BilingualMemoryDictionary.learnInto(file, "泥", "mud", "zh>en", "spark")
        val entry = BilingualMemoryDictionary.entriesSnapshot().single()
        // 修改译文并持久化。
        assertTrue(BilingualMemoryDictionary.updateTranslationInto(file, entry, " silt "))
        assertEquals("silt", BilingualMemoryDictionary.entriesSnapshot().single().translation)
        // 空译文不改。
        assertFalse(BilingualMemoryDictionary.updateTranslationInto(file, entry, "  "))
        // 重载后仍是修改后的值。
        BilingualMemoryDictionary.resetForTest()
        BilingualMemoryDictionary.loadForTest(file)
        BilingualMemoryDictionary.setSelectedModelForTest("spark")
        assertEquals("silt", BilingualMemoryDictionary.lookup("泥", BilingualTranslationTarget.ENGLISH))
        // 删除后持久化，重载不再出现。
        val reloaded = BilingualMemoryDictionary.entriesSnapshot().single()
        assertTrue(BilingualMemoryDictionary.deleteInto(file, reloaded))
        assertFalse(BilingualMemoryDictionary.hasEntries)
        BilingualMemoryDictionary.resetForTest()
        BilingualMemoryDictionary.loadForTest(file)
        assertFalse(BilingualMemoryDictionary.hasEntries)
    }

    @Test fun managementFiltersByModelFirstThenSearchesWords() {
        val file = memoryFile()
        BilingualMemoryDictionary.learnInto(file, "你", "you", "zh>en", "spark")
        BilingualMemoryDictionary.learnInto(file, "泥", "mud", "zh>en", "spark")
        BilingualMemoryDictionary.learnInto(file, "你", "you", "zh>en", "its")
        val all = BilingualMemoryDictionary.entriesSnapshot()
        assertEquals(setOf("spark", "its"), BilingualMemoryDictionary.distinctModels().toSet())
        // 先按模型过滤：spark 词库只有它自己的两条，不混入 its 的记录。
        assertEquals(setOf("你", "泥"),
            filterMemoryEntries(all, "spark", "").map { it.original }.toSet())
        assertEquals(listOf("its"), filterMemoryEntries(all, "its", "").map { it.model }.distinct())
        // 再按原文/译文搜索（忽略大小写）。
        assertEquals(listOf("泥"), filterMemoryEntries(all, "spark", "mud").map { it.original })
        assertEquals(listOf("泥"), filterMemoryEntries(all, "spark", "MU").map { it.original })
        assertEquals(listOf("你"), filterMemoryEntries(all, "spark", "你").map { it.original })
        assertTrue(filterMemoryEntries(all, "spark", "不存在").isEmpty())
        // 别的模型的匹配词不混进来。
        assertTrue(filterMemoryEntries(all, "its", "mud").isEmpty())
    }

    @Test fun updateEntryChangesOriginalTranslationAndLanguageAndPersists() {
        val file = memoryFile()
        BilingualMemoryDictionary.learnInto(file, "泥", "mud", "zh>en", "spark")
        val entry = BilingualMemoryDictionary.entriesSnapshot().single()
        assertTrue(BilingualMemoryDictionary.updateEntryInto(file, entry, " 泥巴 ", " silt ", "zh>ja"))
        val updated = BilingualMemoryDictionary.entriesSnapshot().single()
        assertEquals("泥巴", updated.original)
        assertEquals("silt", updated.translation)
        assertEquals("zh>ja", updated.language)
        assertEquals("spark", updated.model)
        // 原文语言和译文语言不能相同；原文/译文不能为空。
        assertFalse(BilingualMemoryDictionary.updateEntryInto(file, updated, "泥巴", "silt", "zh>zh"))
        assertFalse(BilingualMemoryDictionary.updateEntryInto(file, updated, " ", "silt", "zh>en"))
        assertFalse(BilingualMemoryDictionary.updateEntryInto(file, updated, "泥巴", " ", "zh>en"))
        // 换了原文/语言方向后旧键移除，重载后仍只有新词条。
        BilingualMemoryDictionary.resetForTest()
        BilingualMemoryDictionary.loadForTest(file)
        BilingualMemoryDictionary.setSelectedModelForTest("spark")
        assertEquals(1, BilingualMemoryDictionary.entriesSnapshot().size)
        assertEquals("silt", BilingualMemoryDictionary.lookup("泥巴", BilingualTranslationTarget.JAPANESE))
        assertNull(BilingualMemoryDictionary.lookup("泥", BilingualTranslationTarget.ENGLISH))
    }

    @Test fun customEntriesAddMultipleRowsWithSelectedLanguagePairs() {
        val file = memoryFile()
        BilingualMemoryDictionary.learnInto(file, "你", "you", "zh>en", "spark")
        val drafts = listOf(
            BilingualMemoryDictionary.MemoryEntry("苹果", "apple", "zh>en", "ignored"),
            BilingualMemoryDictionary.MemoryEntry("书", "本", "zh>ja", "ignored"),
            BilingualMemoryDictionary.MemoryEntry("hello", "你好", "en>zh", "ignored"),
            BilingualMemoryDictionary.MemoryEntry("bad", "bad", "en>en", "ignored"),
            BilingualMemoryDictionary.MemoryEntry("", "x", "zh>en", "ignored"),
            BilingualMemoryDictionary.MemoryEntry("空译", "", "zh>en", "ignored"),
        )
        val added = BilingualMemoryDictionary.addCustomEntriesInto(file, "spark", drafts)
        assertEquals(3, added)
        assertEquals(4, BilingualMemoryDictionary.entriesSnapshot().size)
        val all = BilingualMemoryDictionary.entriesSnapshot()
        assertTrue(all.any { it.original == "苹果" && it.translation == "apple" && it.model == "spark" })
        assertTrue(all.any { it.original == "书" && it.translation == "本" && it.language == "zh>ja" })
        assertTrue(all.any { it.original == "hello" && it.translation == "你好" && it.language == "en>zh" })
        assertFalse(all.any { it.original == "bad" || it.original == "空译" })
        // 重载后新语言方向和词条还在，中文→日文命中照常。
        BilingualMemoryDictionary.resetForTest()
        BilingualMemoryDictionary.loadForTest(file)
        BilingualMemoryDictionary.setSelectedModelForTest("spark")
        assertEquals("本", BilingualMemoryDictionary.lookup("书", BilingualTranslationTarget.JAPANESE))
        assertEquals("apple", BilingualMemoryDictionary.lookup("苹果", BilingualTranslationTarget.ENGLISH))
        // 可选语言与语言对名称。
        assertTrue(BilingualMemoryDictionary.isValidLanguagePair("zh>en"))
        assertTrue(BilingualMemoryDictionary.isValidLanguagePair("en>zh"))
        assertTrue(BilingualMemoryDictionary.isValidLanguagePair("ja>ko"))
        assertFalse(BilingualMemoryDictionary.isValidLanguagePair("zh>zh"))
        assertFalse(BilingualMemoryDictionary.isValidLanguagePair("zh>fr"))
        assertEquals("中文→English", languagePairDisplayName("zh>en"))
        assertEquals("English→中文", languagePairDisplayName("en>zh"))
        assertEquals("日本語", BilingualMemoryDictionary.languageLabel("ja"))
    }
}
