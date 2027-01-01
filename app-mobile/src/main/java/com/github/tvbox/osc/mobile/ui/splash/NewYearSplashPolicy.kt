package com.github.tvbox.osc.mobile.ui.splash

import androidx.compose.runtime.compositionLocalOf
import java.time.LocalDate
import java.time.Month

/**
 * 标记当前是否正在播放开屏动画，供首页等延迟弹出非关键引导窗（如开源信封、Star 提示），
 * 避免弹窗打断开屏视觉体验。
 */
internal val LocalStartupSplashActive = compositionLocalOf { false }

/**
 * 元旦限定开屏动画展示策略。
 *
 * 仅在公历 1 月 1 日当天展示，过了当天（1 月 2 日及之后）自动关闭、不占用任何启动开销；
 * 同一应用进程会话内只自动播放一次，横竖屏切换或切回前台不会重复打断。
 */
internal object NewYearSplashPolicy {

    @Volatile
    private var playedInSession: Boolean = false

    /** 仅在每年 1 月 1 日（元旦当天）返回 true。 */
    fun isNewYearsDay(date: LocalDate = LocalDate.now()): Boolean =
        date.month == Month.JANUARY && date.dayOfMonth == 1

    /** 获取庆祝年份（例如 2027）。 */
    fun celebrationYear(date: LocalDate = LocalDate.now()): Int = date.year

    /**
     * 判断当前冷启动是否应该显示元旦开屏动画。
     *
     * @param date 当前本地日期，默认取设备系统日期
     * @param forcePreview 仅用于 Debug 预览调试
     */
    fun shouldShowSplash(
        date: LocalDate = LocalDate.now(),
        forcePreview: Boolean = false,
    ): Boolean {
        if (forcePreview) return true
        if (playedInSession) return false
        return isNewYearsDay(date)
    }

    /** 记录本次进程会话已触发过元旦开屏。 */
    fun markShownInSession() {
        playedInSession = true
    }

    internal fun resetSessionForTest() {
        playedInSession = false
    }
}
