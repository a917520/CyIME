package com.kingzcheung.xime.ui.render

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.settings.BilingualTranslationSource
import com.kingzcheung.xime.settings.BilingualTranslationTarget
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.settings.BilingualInputSettingsContent
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import com.kingzcheung.xime.translate.BilingualMemoryDictionary
import com.kingzcheung.xime.translate.ClipboardTranslator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 双栏设置页：三种翻译方案可点，翻译类型是「原文 → 译文」两个框并可选目标语言。 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "zh-rCN-w600dp-h900dp-hdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BilingualSettingsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Before fun setUp() {
        KeyboardThemes.initFromConfig(app)
        SettingsPreferences.setBilingualInputEnabled(app, true)
        SettingsPreferences.setBilingualTranslationSource(app, BilingualTranslationSource.DICTIONARY)
        SettingsPreferences.setBilingualTranslationTarget(app, BilingualTranslationTarget.ENGLISH)
        SettingsPreferences.setBilingualMemoryEnabled(app, true)
        BilingualMemoryDictionary.resetForTest()
    }

    @After fun tearDown() {
        BilingualMemoryDictionary.resetForTest()
        BilingualMemoryDictionary.file(app).delete()
        SettingsPreferences.bilingualMemoryAliases(app).keys.forEach {
            SettingsPreferences.setBilingualMemoryAlias(app, it, "")
        }
    }

    @Test fun settingsShowThreeSchemesAndSourceToTargetSelector() {
        rule.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) { BilingualInputSettingsContent() }
            }
        }
        rule.waitForIdle()
        BilingualTranslationSource.entries.forEach {
            rule.onNodeWithTag("bilingual-source:${it.name}").assertExists()
        }
        rule.onNodeWithText("翻译类型").assertExists()
        rule.onNodeWithText("原文").assertExists()
        rule.onNodeWithText("中文").assertExists()
        rule.onNodeWithText("译文").assertExists()
        rule.onNodeWithText("English").assertExists()
        rule.onNodeWithText("展开候选翻译词数").assertExists()
        rule.onNodeWithTag("bilingual-expanded-limit-slider").assertExists()
        rule.onNodeWithText("翻译启动延迟").assertExists()
        rule.onNodeWithTag("bilingual-translation-delay-slider").assertExists()
        rule.onNodeWithText("在线翻译自学习词库").assertExists()
        rule.onNodeWithTag("bilingual-memory-model").assertExists()
        rule.onNodeWithTag("bilingual-memory-manage").assertExists()
    }

    @Test fun choosingNonEnglishTargetKeepsAnEngineThatCanTranslateIt() {
        rule.setContent { MaterialTheme { BilingualInputSettingsContent() } }
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-translation-target").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-translation-target:KOREAN").performClick()
        rule.waitForIdle()
        assertEquals(BilingualTranslationTarget.KOREAN, SettingsPreferences.bilingualTranslationTarget(app))
        assertEquals(BilingualTranslationSource.PLUGIN, SettingsPreferences.bilingualTranslationSource(app))
        rule.onNodeWithText("한국어").assertExists()
    }

    @Test fun memoryManagementShowsModelsFirstThenSearchableWords() {
        val file = BilingualMemoryDictionary.file(app)
        file.parentFile?.mkdirs()
        file.writeText(
            "# 头\n你\tyou\tzh>en\tspark\n泥\tmud\tzh>en\tspark\n你\tyou\tzh>en\tits\n")
        BilingualMemoryDictionary.loadForTest(file)
        rule.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) { BilingualInputSettingsContent() }
            }
        }
        rule.waitForIdle()
        rule.runOnIdle {
            assertEquals(3, BilingualMemoryDictionary.entriesSnapshot().size)
            assertEquals(setOf("spark", "its"), BilingualMemoryDictionary.distinctModels().toSet())
        }
        rule.onNodeWithTag("bilingual-memory-manage").performScrollTo().performClick()
        rule.waitForIdle()
        // 第一层只列模型，不直接显示具体词。
        rule.onNodeWithText("关闭").assertExists()
        rule.onNodeWithText("还没有记录", substring = true).assertDoesNotExist()
        rule.onNodeWithText("先选择模型词库，点击后进入该模型的具体词", substring = true).assertExists()
        rule.onNodeWithTag("bilingual-memory-model-row:spark", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("bilingual-memory-model-row:its", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("bilingual-memory-entries", useUnmergedTree = true).assertDoesNotExist()
        // 模型名下面显示实际模型与接口链接。
        rule.onNodeWithText("模型：讯飞星火").assertExists()
        rule.onNodeWithText("链接：${ClipboardTranslator.SPARK_URL}").assertExists()
        // 右下角「改名」只改显示别名：模型标识/词条归属/学习路径不变。
        rule.onNodeWithTag("bilingual-memory-rename:spark", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-rename-value", useUnmergedTree = true)
            .performTextReplacement("我的星火")
        rule.onNodeWithTag("bilingual-memory-rename-save").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("我的星火").assertExists()
        rule.onNodeWithText("模型：讯飞星火").assertExists()
        rule.onNodeWithText("链接：${ClipboardTranslator.SPARK_URL}").assertExists()
        rule.runOnIdle {
            assertEquals("我的星火", SettingsPreferences.bilingualMemoryAlias(app, "spark"))
            assertEquals(null, SettingsPreferences.bilingualMemoryAlias(app, "its"))
            // 词条仍属于原来的 spark 模型标识：学习路径/查询不受改名影响。
            assertEquals(setOf("spark", "its"), BilingualMemoryDictionary.distinctModels().toSet())
            BilingualMemoryDictionary.setSelectedModelForTest("spark")
            assertEquals("you", BilingualMemoryDictionary.lookup("你", BilingualTranslationTarget.ENGLISH))
        }
        // 点击模型词库后才显示该模型的具体词。
        rule.onNodeWithTag("bilingual-memory-model-row:spark", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("我的星火").assertExists()
        rule.onNodeWithTag("bilingual-memory-search", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("bilingual-memory-entries", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("你 → you").assertExists()
        rule.onNodeWithText("泥 → mud").assertExists()
        // 模型词汇列表里不再重复显示模型相关信息。
        rule.onNodeWithText("讯飞星火", substring = true).assertDoesNotExist()
        // 搜索过滤原文/译文。
        rule.onNodeWithTag("bilingual-memory-search", useUnmergedTree = true).performTextInput("mud")
        rule.waitForIdle()
        rule.onNodeWithText("泥 → mud").assertExists()
        rule.onNodeWithText("你 → you").assertDoesNotExist()
        // 编辑单条词条：原文和译文都能改，原文语言/译文语言都能选（不是多行添加弹窗）。
        rule.onNodeWithText("泥 → mud").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-edit-original").performTextReplacement("mud")
        rule.onNodeWithTag("bilingual-memory-edit-translation").performTextReplacement("泥巴")
        rule.onNodeWithTag("bilingual-memory-edit-source-language").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-edit-source-language:en").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-edit-target-language").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-edit-target-language:zh").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-edit-save").performClick()
        rule.waitForIdle()
        rule.runOnIdle {
            val all = BilingualMemoryDictionary.entriesSnapshot()
            assertTrue(all.any {
                it.original == "mud" && it.translation == "泥巴" &&
                    it.language == "en>zh" && it.model == "spark"
            })
            assertEquals(0, all.count { it.original == "泥" && it.model == "spark" })
            assertEquals("词条换了原文/语言方向后仍属于 spark 模型", 3, all.size)
        }
        // 词汇列表的「添加自定义词汇」按钮：多行手动添加弹窗（只有新增用多行）。
        rule.onNodeWithTag("bilingual-memory-add").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-add-original:0").performTextInput("苹果")
        rule.onNodeWithTag("bilingual-memory-add-translation:0").performTextInput("apple")
        rule.onNodeWithTag("bilingual-memory-add-row").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-add-original:1").performTextInput("书")
        rule.onNodeWithTag("bilingual-memory-add-translation:1").performTextInput("本")
        rule.onNodeWithTag("bilingual-memory-add-target-language:1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-add-target-language:1:ja").performClick()
        rule.waitForIdle()
        // 图形按钮再加一行，再用删除按钮去掉它。
        rule.onNodeWithTag("bilingual-memory-add-row").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-add-remove:2").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bilingual-memory-add-original:2").assertDoesNotExist()
        rule.onNodeWithTag("bilingual-memory-add-save").performClick()
        rule.waitForIdle()
        rule.runOnIdle {
            val all = BilingualMemoryDictionary.entriesSnapshot()
            assertTrue(all.any {
                it.original == "苹果" && it.translation == "apple" &&
                    it.language == "zh>en" && it.model == "spark"
            })
            assertTrue(all.any {
                it.original == "书" && it.translation == "本" &&
                    it.language == "zh>ja" && it.model == "spark"
            })
            assertEquals(5, all.size)
        }
    }
}
