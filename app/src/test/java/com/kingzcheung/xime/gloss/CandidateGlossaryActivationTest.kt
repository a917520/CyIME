package com.kingzcheung.xime.gloss

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.settings.CandidateCommentContent
import com.kingzcheung.xime.settings.CandidateCommentMode
import com.kingzcheung.xime.settings.SettingsPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 双栏输入可以单独加载词典，但不能把旧的候选注释/Shift 功能一起打开。 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class CandidateGlossaryActivationTest {
    @Test
    fun `bilingual only load stays invisible to comment and shift gloss modes until they are enabled`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val file = CandidateGlossary.file(app)
        val directory = file.parentFile!!
        val hadDirectory = directory.exists()
        val previous = if (file.isFile) file.readBytes() else null
        try {
            directory.mkdirs()
            file.writeText("你好\thello\n电脑\tcomputer\n")
            dropSelection(app)
            SettingsPreferences.setBilingualInputEnabled(app, true)
            CandidateGlossary.prepare(app)
            await { CandidateGlossary.hasDictionary }

            assertEquals(listOf("hello", "computer"), CandidateGlossary.translations(listOf("你好", "电脑")))
            assertFalse("只开双栏不能把候选注释切到释义", CandidateGlossary.isLoaded)

            // 词典已经在内存里，再把候选注释切到释义要立刻生效（无需重读文件）。
            val revision = CandidateGlossary.revision
            SettingsPreferences.setCandidateCommentContent(app, CandidateCommentContent.GLOSS)
            SettingsPreferences.setCandidateCommentMode(app, CandidateCommentMode.SHOW)
            CandidateGlossary.prepare(app)
            assertTrue(CandidateGlossary.isLoaded)
            assertTrue("候选注释相关的界面靠 revision 重组", CandidateGlossary.revision > revision)

            // 关掉候选注释、只留双栏时，旧的释义/Shift 功能要回到关闭，双栏词典还在。
            SettingsPreferences.setCandidateCommentContent(app, CandidateCommentContent.PINYIN)
            CandidateGlossary.prepare(app)
            assertFalse(CandidateGlossary.isLoaded)
            assertTrue(CandidateGlossary.hasDictionary)
            assertEquals("hello", CandidateGlossary.englishFor("你好"))
        } finally {
            dropSelection(app)
            if (previous == null) file.delete() else file.writeBytes(previous)
            if (!hadDirectory) directory.delete()
        }
    }

    private fun dropSelection(app: Application) {
        SettingsPreferences.setBilingualInputEnabled(app, false)
        SettingsPreferences.setCandidateCommentContent(app, CandidateCommentContent.PINYIN)
        SettingsPreferences.setCandidateCommentMode(app, CandidateCommentMode.SHOW)
        CandidateGlossary.prepare(app)
        await { !CandidateGlossary.hasDictionary }
    }

    private fun await(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition() && System.currentTimeMillis() < deadline) Thread.sleep(10)
        assertTrue("词典加载/释放超时", condition())
    }
}
