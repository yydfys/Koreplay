package com.github.tvbox.osc.mobile.ext.audio

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.rounded.Headphones
import com.github.tvbox.osc.mobile.ext.audio.data.AudioPlayback
import com.github.tvbox.osc.mobile.ext.audio.data.AudioRepository
import com.github.tvbox.osc.mobile.ext.audio.data.AudioStore
import com.github.tvbox.osc.mobile.ext.audio.ui.AudioFloatBar
import com.github.tvbox.osc.mobile.ext.audio.ui.AudioTabScreen
import com.github.tvbox.osc.mobile.extension.DownloadWorker
import com.github.tvbox.osc.mobile.extension.ExtensionRegistry
import com.github.tvbox.osc.mobile.extension.MobileExtension
import com.github.tvbox.osc.mobile.extension.NavTab
import com.github.tvbox.osc.mobile.extension.RootOverlay
import com.github.tvbox.osc.mobile.reading.data.ReadingDownload

/**
 * 听书扩展入口。类名固定为 `com.github.tvbox.osc.mobile.ext.<插件 id>.PluginEntry`，无参构造。
 *
 * 站源由「特殊源归类」统一管理，导航仅在有可用站源时显示。
 * 全屏时通过 [NavTab.hideNavigation] 收起导航。
 */
class PluginEntry : MobileExtension {

    override fun register(registry: ExtensionRegistry) {
        registry.navTab(
            NavTab(
                id = "audio.main",
                label = "听书",
                icon = Icons.Outlined.Headphones,
                activeIcon = Icons.Rounded.Headphones,
                order = 55,
            ) { bottomPadding ->
                AudioTabScreen(bottomPadding = bottomPadding)
            }.apply { hideNavigation = { AudioFullscreen.active } },
        )
        // 听书悬浮播放条：挂到宿主的根层，切 tab 也不消失；点它跳回听书 tab
        registry.rootOverlay(
            RootOverlay { ctx ->
                AudioFloatBar(
                    navInset = ctx.navInset,
                    hidden = ctx.hidden,
                    onOpen = {
                        AudioPlayback.openRequest = true
                        ctx.openTab("audio.main")
                    },
                )
            },
        )
        // 下载中心下听书：本模块自己解析音轨并落盘
        registry.downloadWorker(
            DownloadWorker("audio") { context, sourceKey, bookName, chapterName, chapterId ->
                val source = AudioStore.sources().firstOrNull { it.key == sourceKey }
                    ?: throw IllegalStateException("找不到听书源")
                val track = AudioRepository.track(source, chapterId)
                ReadingDownload.saveAudioChapter(context, bookName, chapterName, track.url, track.headers)
            },
        )
    }
}
