package com.kingzcheung.xime.ui.render

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.ui.keyboard.CandidateBar
import com.kingzcheung.xime.ui.keyboard.CandidateBarCallbacks
import com.kingzcheung.xime.ui.keyboard.CandidateBarState
import com.kingzcheung.xime.ui.keyboard.CandidateBarVisuals
import com.kingzcheung.xime.ui.keyboard.LocalLearnedCandidates
import com.kingzcheung.xime.ui.keyboard.LocalLearnedMarkPen
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import com.kingzcheung.xime.settings.CandidateCommentMode
import com.kingzcheung.xime.settings.SettingsPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/**
 * 双语双栏候选：译文单独占上方一行，点按和上划走两条互不串线的回调。
 * 这些是 Robolectric 的真实 Compose 排版 + 注入触摸事件测试，也是双栏外观的截图基准。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "zh-rCN-w600dp-h900dp-hdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CandidateBilingualBarTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        KeyboardThemes.initFromConfig(app)
        // 用户在设备上开了候选注释：无译文候选旁的注释在双栏里仍要显示。
        SettingsPreferences.setCandidateCommentMode(app, CandidateCommentMode.SHOW)
    }

    private val words = listOf("我们", "外卖", "外面", "完美", "文明", "拟好")
    private val notes = listOf("wo men", "wai mai", "wai mian", "wan mei", "wen ming", "ni hao")
    private val english = listOf("we", "takeout", "outside", "perfect", "civilization", "")
    private val visuals = CandidateBarVisuals(
        backgroundColor = Color(0xFFF3F4F8),
        textColor = Color(0xFF1A1C22),
        dividerColor = Color(0xFFD1D5DB),
        accentColor = Color(0xFF3B5BDB),
        selectedTextColor = Color(0xFF3557C8),
    )

    private fun showBar(
        candidates: List<String> = words,
        comments: List<String> = notes,
        translations: List<String> = english,
        picked: MutableList<Int>,
        translated: MutableList<Int>,
        onLongPress: ((Int) -> Unit)? = null,
        learned: Set<String> = emptySet(),
        pen: Boolean = false,
    ) {
        rule.setContent {
            MaterialTheme {
                Box(Modifier.testTag("bilingual-bar").width(520.dp).height(44.dp)) {
                    CompositionLocalProvider(
                        LocalLearnedCandidates provides learned,
                        LocalLearnedMarkPen provides pen,
                    ) {
                        CandidateBar(
                            state = CandidateBarState.ChineseCandidates(
                                candidates = candidates,
                                comments = comments,
                                inputText = "women waimai waimian wanmei wenming nihao",
                                translations = translations,
                                hasMore = true,
                            ),
                            callbacks = CandidateBarCallbacks(
                                onCandidateSelect = { picked += it },
                                onCandidateTranslationSelect = { translated += it },
                                onCandidateLongPress = onLongPress,
                                onShowMoreCandidates = {},
                            ),
                            visuals = visuals,
                            showPreeditPreview = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `translation sits above Chinese and tap versus swipe up go to different outputs`() {
        val picked = mutableListOf<Int>()
        val translated = mutableListOf<Int>()
        showBar(picked = picked, translated = translated)
        saveReference()

        val translation = rule.onNodeWithTag("candidate-translation:0", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val primary = rule.onNodeWithTag("candidate-primary:0", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("译文应在上方：$translation / $primary", translation.center.y < primary.center.y)
        assertTrue("两行不能重叠：$translation / $primary", translation.bottom <= primary.top + 1f)
        rule.onNodeWithTag("bar-candidate-bilingual:0", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("we", useUnmergedTree = true).assertExists()
        // 双栏模式下注释（拼音/释义小字）让位给独立译文，不抢显示。
        rule.onNodeWithText("wo men", useUnmergedTree = true).assertDoesNotExist()

        val item = rule.onNodeWithTag("bar-candidate:0", useUnmergedTree = true)
        item.performClick()
        rule.runOnIdle {
            assertEquals(listOf(0), picked)
            assertTrue("点按不能上屏译文", translated.isEmpty())
        }

        // 大于「18dp 与两倍系统 touchSlop 取大」的门槛，走完整的位移。
        val travel = with(rule.density) { 50.dp.toPx() }
        item.performTouchInput {
            swipe(start = center, end = center + Offset(0f, -travel), durationMillis = 300)
        }
        rule.runOnIdle {
            assertEquals(listOf(0), translated)
            assertEquals("上划不能又触发点按中文", listOf(0), picked)
        }
    }

    @Test
    fun `candidate without a complete translation stays single line and never guesses`() {
        val picked = mutableListOf<Int>()
        val translated = mutableListOf<Int>()
        showBar(candidates = listOf("拟好"), comments = listOf("ni hao"), translations = listOf(""),
            picked = picked, translated = translated)
        rule.onNodeWithTag("candidate-translation:0", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("bar-candidate-bilingual:0", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("candidate-primary:0", useUnmergedTree = true).assertDoesNotExist()

        val item = rule.onNodeWithTag("bar-candidate:0", useUnmergedTree = true)
        item.performClick()
        rule.runOnIdle { assertEquals(listOf(0), picked) }
        val travel = with(rule.density) { 28.dp.toPx() }
        item.performTouchInput { swipe(center, center + Offset(0f, -travel), durationMillis = 300) }
        rule.runOnIdle { assertTrue("没有译文时上划不能上屏任何英文", translated.isEmpty()) }
    }

    @Test
    fun `bilingual learned dot stays at top-right of primary instead of becoming inline punctuation`() {
        val picked = mutableListOf<Int>()
        val translated = mutableListOf<Int>()
        showBar(candidates = listOf("来玩王者", "来玩玩"), comments = listOf("lai wan wang zhe", "lai wan wan"),
            translations = listOf("Come and play the king", "Come to play"), picked = picked, translated = translated,
            learned = setOf("来玩王者"))
        val primary = rule.onNodeWithTag("candidate-primary:0", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val mark = rule.onNodeWithTag("candidate-learned:0", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("学习点在字顶右上角，不能沉到字行中间：$mark / $primary", mark.center.y < primary.center.y)
        assertTrue("学习点要在主输入右边且不压字：$mark / $primary", mark.left >= primary.right - 0.5f)
    }

    @Test
    fun `mixed row aligns primary layer and puts separated padding bubbles only on translated cells`() {
        val picked = mutableListOf<Int>()
        val translated = mutableListOf<Int>()
        showBar(candidates = listOf("你", "尼", "泥", "腻"), comments = listOf("ni-you", "ni-ni", "ni-mud", "ni-ni2"),
            translations = listOf("you", "", "mud", ""), picked = picked, translated = translated)

        val primaries = (0..3).map {
            rule.onNodeWithTag("candidate-primary:$it", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        }
        for (i in 1..3) {
            assertTrue("有无译文的主输入上层/下层应对齐：${primaries[0]} vs ${primaries[i]}",
                abs(primaries[0].center.y - primaries[i].center.y) <= 0.5f)
        }
        rule.onNodeWithTag("bar-candidate-bilingual:1", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("candidate-translation:1", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("candidate-translation-bubble:1", useUnmergedTree = true).assertDoesNotExist()
        // 用户设置的注释只出现在没有译文的下层候选旁；有译文的候选不再重复显示普通注释。
        rule.onNodeWithText("ni-ni", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("ni-ni2", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("ni-you", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText("ni-mud", useUnmergedTree = true).assertDoesNotExist()

        val bubble0 = rule.onNodeWithTag("candidate-translation-bubble:0", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInWindow
        val bubble2 = rule.onNodeWithTag("candidate-translation-bubble:2", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInWindow
        val text2 = rule.onNodeWithTag("candidate-translation:2", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInWindow
        assertTrue("译文气泡之间应有间隔：$bubble0 / $bubble2", bubble0.right < bubble2.left)
        assertTrue("气泡背景应比译文文字宽出左右内边距：$bubble2 / $text2", bubble2.width > text2.width)
        assertTrue("气泡背景应比译文文字高，不能切掉下伸部：$bubble2 / $text2", bubble2.height > text2.height)

        // 气泡内边距处的像素必须被气泡背景着色，不能和候选栏底色相同。
        val bitmap = renderBarBitmap()
        val bar = rule.onNodeWithTag("bilingual-bar").fetchSemanticsNode().boundsInWindow
        val bubbleX = (bubble2.left - bar.left + 2f).toInt().coerceIn(0, bitmap.width - 1)
        val bubbleY = (bubble2.center.y - bar.top).toInt().coerceIn(0, bitmap.height - 1)
        val bubblePixel = bitmap.getPixel(bubbleX, bubbleY)
        val backgroundPixel = bitmap.getPixel(4, bitmap.height / 2)
        assertTrue("气泡应有独立背景色：bubble=${Integer.toHexString(bubblePixel)} bg=${Integer.toHexString(backgroundPixel)}",
            bubblePixel != backgroundPixel)

        // 选中整格的底色与第一个候选的译文气泡必须是两种不同的颜色，不能融成一块。
        val item0 = rule.onNodeWithTag("bar-candidate:0", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val fillX = (bubble0.left - bar.left + 4f).toInt().coerceIn(0, bitmap.width - 1)
        val centerY = (bubble0.center.y - bar.top).toInt().coerceIn(0, bitmap.height - 1)
        val selectedHighlightX = (item0.left - bar.left + with(rule.density) { 4.dp.toPx() }).toInt()
            .coerceIn(0, bitmap.width - 1)
        val selectedBubblePixel = bitmap.getPixel(fillX, centerY)
        val selectedHighlightPixel = bitmap.getPixel(selectedHighlightX, centerY)
        assertTrue("开头选中底色与气泡应明确分开：bubble=${Integer.toHexString(selectedBubblePixel)} selection=${Integer.toHexString(selectedHighlightPixel)}",
            selectedBubblePixel != selectedHighlightPixel)
    }

    @Test
    fun `horizontal drag on a bilingual candidate scrolls without committing either language`() {
        val picked = mutableListOf<Int>()
        val translated = mutableListOf<Int>()
        val many = List(14) { words[it % words.size] }
        val manyNotes = List(14) { notes[it % notes.size] }
        val manyEnglish = List(14) { english[it % english.size] }
        showBar(candidates = many, comments = manyNotes, translations = manyEnglish,
            picked = picked, translated = translated)
        val travel = with(rule.density) { 100.dp.toPx() }
        rule.onNodeWithTag("bar-candidate:0", useUnmergedTree = true).performTouchInput {
            swipe(start = center, end = center + Offset(-travel, 0f), durationMillis = 300)
        }
        rule.waitForIdle()
        rule.runOnIdle {
            assertTrue("横滑不能选中中文：$picked", picked.isEmpty())
            assertTrue("横滑不能上屏译文：$translated", translated.isEmpty())
        }
    }

    private fun saveReference() {
        val dir = System.getenv("CYIME_RENDER_OUT") ?: return
        val barBitmap = renderBarBitmap()
        File(dir).mkdirs()
        File(dir, "candidate-bilingual-bar.png").outputStream().use { barBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun renderBarBitmap(): Bitmap {
        val root = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        val bounds = rule.onNodeWithTag("bilingual-bar").fetchSemanticsNode().boundsInWindow
        rule.runOnIdle { root.draw(Canvas(bitmap)) }
        return Bitmap.createBitmap(bitmap, bounds.left.toInt(), bounds.top.toInt(), bounds.width.toInt(), bounds.height.toInt())
    }
}
