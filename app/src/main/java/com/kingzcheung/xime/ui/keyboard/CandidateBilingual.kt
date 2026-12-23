package com.kingzcheung.xime.ui.keyboard

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.settings.BilingualTranslationSource
import com.kingzcheung.xime.settings.BilingualTranslationTarget
import kotlin.math.abs

/** 在候选上向上滑过至少这么远（或两倍系统触摸阈值，取较大者）才上屏译文；向下、横滑都不触发。 */
internal const val CANDIDATE_TRANSLATION_SWIPE_DP = 18f

/** 整次上划的位移是否算一次“上划输入译文”：主方向向上、过门槛，且不能被横滑带偏。 */
internal fun translationSwipeCommitted(totalDx: Float, totalDy: Float, thresholdPx: Float): Boolean =
    thresholdPx > 0f && totalDy <= -thresholdPx && abs(totalDx) <= abs(totalDy) * 0.8f

/**
 * 双栏候选的私有手势：只接管纵向拖动，不碰横向滚动、点按和长按。
 *
 * [withCandidateTranslationSwipeUp] 需要在候选的 combinedClickable **之后**（里层）挂上，
 * 这样竖向越过阈值时先于点按和候选栏外层手势消费移动；松手时消耗抬起并调用 [onSwipeUp]，
 * 避免同一次上划又被当成点击中文。横向越过阈值则立刻退出且不消费，候选行照常滚动。
 */
internal fun Modifier.withCandidateTranslationSwipeUp(
    enabled: Boolean,
    onSwipeUp: () -> Unit,
): Modifier = if (!enabled) this else pointerInput(Unit) {
    val threshold = maxOf(viewConfiguration.touchSlop * 2f, CANDIDATE_TRANSLATION_SWIPE_DP.dp.toPx())
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var dragging = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            val dx = change.position.x - down.position.x
            val dy = change.position.y - down.position.y
            if (!change.pressed) {
                if (dragging && !change.isConsumed) {
                    change.consume()
                    if (translationSwipeCommitted(dx, dy, threshold)) onSwipeUp()
                }
                break
            }
            if (dragging) {
                change.consume()
                continue
            }
            // 纵向主导才启动；系统触摸阈值以内仍留给点击/长按。
            if (!change.isConsumed && abs(dy) > viewConfiguration.touchSlop && abs(dy) >= abs(dx)) {
                dragging = true
                change.consume()
                continue
            }
            // 先横向过阈值：这是候选行滚动，交还给 LazyRow（以及外层的拉展手势）。
            if (change.isConsumed || abs(dx) > viewConfiguration.touchSlop) return@awaitEachGesture
        }
    }
}

/** 设置页、恢复备份等改了开关时，不重启键盘也让双栏模式跟着切换。 */
@Composable
internal fun rememberBilingualInputEnabled(): Boolean {
    val context = LocalContext.current
    val preferences = remember(context) { SettingsPreferences.getPrefsPublic(context) }
    var enabled by remember(preferences) { mutableStateOf(SettingsPreferences.isBilingualInputEnabled(context)) }
    DisposableEffect(preferences) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == SettingsPreferences.KEY_BILINGUAL_INPUT) {
                enabled = SettingsPreferences.isBilingualInputEnabled(context)
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return enabled
}

/** 设置页改了译文来源（离线词典 / 插件翻译 / 词典+插件）时，让已打开的键盘立即按新方案取译文。 */
@Composable
internal fun rememberBilingualTranslationSource(): BilingualTranslationSource {
    val context = LocalContext.current
    val preferences = remember(context) { SettingsPreferences.getPrefsPublic(context) }
    var source by remember(preferences) { mutableStateOf(SettingsPreferences.bilingualTranslationSource(context)) }
    DisposableEffect(preferences) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == SettingsPreferences.KEY_BILINGUAL_TRANSLATION_SOURCE) {
                source = SettingsPreferences.bilingualTranslationSource(context)
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return source
}

/** 翻译类型：中文原文译成哪种语言；切换后旧语言的模型缓存不会串到新语言。 */
@Composable
internal fun rememberBilingualTranslationTarget(): BilingualTranslationTarget {
    val context = LocalContext.current
    val preferences = remember(context) { SettingsPreferences.getPrefsPublic(context) }
    var target by remember(preferences) { mutableStateOf(SettingsPreferences.bilingualTranslationTarget(context)) }
    DisposableEffect(preferences) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == SettingsPreferences.KEY_BILINGUAL_TRANSLATION_TARGET) {
                target = SettingsPreferences.bilingualTranslationTarget(context)
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return target
}

/** 模型翻译启动延迟（0–1000 毫秒，可设置）：设置页改动后已打开的键盘也立即按新延迟计时。 */
@Composable
internal fun rememberBilingualTranslationDelayMs(): Int {
    val context = LocalContext.current
    val preferences = remember(context) { SettingsPreferences.getPrefsPublic(context) }
    var delayMs by remember(preferences) { mutableStateOf(SettingsPreferences.bilingualTranslationDelayMs(context)) }
    DisposableEffect(preferences) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == SettingsPreferences.KEY_BILINGUAL_TRANSLATION_DELAY_MS) {
                delayMs = SettingsPreferences.bilingualTranslationDelayMs(context)
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return delayMs
}
