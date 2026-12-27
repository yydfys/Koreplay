package com.github.tvbox.osc.mobile.ext.audio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.tvbox.osc.mobile.ext.audio.data.AudioPlayback
import com.github.tvbox.osc.mobile.ext.audio.data.AudioStore
import com.github.tvbox.osc.mobile.ext.audio.AudioFullscreen
import com.github.tvbox.osc.mobile.reading.ui.ReadingCover
import com.github.tvbox.osc.mobile.reading.ui.ReadingFullscreen
import com.github.tvbox.osc.mobile.reading.ui.readableName
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * 听书悬浮播放条。
 *
 * - 退出播放页/切到任何 tab 都还在（宿主在根布局里挂一次，不属于某个 tab）
 * - 可以按住拖到屏幕任意位置，松手后位置记在 [AudioStore] 里
 * - 播放页打开、或小说/漫画阅读页打开时自动隐藏，不去挡正文
 * - 关闭（×）走 [AudioPlayback.stop]，会话清空后这条自然消失，再进播放页也不会有残留
 */
@Composable
internal fun AudioFloatBar(navInset: Dp = 0.dp, hidden: Boolean = false, onOpen: () -> Unit) {
    if (hidden) return
    if (!AudioPlayback.alive) return
    if (ReadingFullscreen.anyActive()) return

    val book = AudioPlayback.item ?: return
    val chapter = AudioPlayback.chapter
    val playing = AudioPlayback.playing
    val progress = if (AudioPlayback.duration > 0L) {
        (AudioPlayback.position.toFloat() / AudioPlayback.duration).coerceIn(0f, 1f)
    } else 0f

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val barWidth = 236.dp
        val barWidthPx = with(density) { barWidth.toPx() }
        val marginPx = with(density) { 8.dp.toPx() }
        val topLimit = with(density) { 72.dp.toPx() }
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val barHeightPx = with(density) { 64.dp.toPx() }
        val bottomLimit = (maxH - barHeightPx - with(density) { navInset.toPx() } - marginPx)
            .coerceAtLeast(topLimit)

        val maxX = (maxW - barWidthPx - marginPx).coerceAtLeast(0f)
        val spanY = (bottomLimit - topLimit).coerceAtLeast(1f)

        // 位置本身就是 Compose 状态：拖的时候改它，松手写进 AudioStore。
        // 以前用「拖拽中的偏移量」+ 组合期读出来的静止位置，pointerInput 的闭包会一直抓着
        // 第一次组合时的旧位置，所以第二次拖动会先跳回原点。改成直接维护坐标就没这问题了。
        var pos by remember(maxX, spanY, topLimit) {
            mutableStateOf(
                Offset(
                    AudioStore.floatX() * maxX,
                    topLimit + AudioStore.floatY() * spanY,
                ),
            )
        }
        var dragging by remember { mutableStateOf(false) }
        // 按钮默认显示，4 秒没动就收起来；点一下悬浮条再出来，再点一下进播放页
        var buttonsVisible by remember { mutableStateOf(true) }
        var idleKey by remember { mutableStateOf(0) }
        LaunchedEffect(buttonsVisible, idleKey) {
            if (buttonsVisible) {
                delay(4000)
                buttonsVisible = false
            }
        }

        Surface(
            modifier = Modifier
                .width(barWidth)
                .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }
                .clip(RoundedCornerShape(16.dp))
                .pointerInput(maxX, spanY, topLimit, bottomLimit) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = {
                            dragging = false
                            AudioStore.setFloatPos(
                                (pos.x / maxX.coerceAtLeast(1f)).coerceIn(0f, 1f),
                                ((pos.y - topLimit) / spanY).coerceIn(0f, 1f),
                            )
                        },
                        onDragCancel = {
                            dragging = false
                            AudioStore.setFloatPos(
                                (pos.x / maxX.coerceAtLeast(1f)).coerceIn(0f, 1f),
                                ((pos.y - topLimit) / spanY).coerceIn(0f, 1f),
                            )
                        },
                        onDrag = { change, delta ->
                            change.consume()
                            pos = Offset(
                                (pos.x + delta.x).coerceIn(0f, maxX),
                                (pos.y + delta.y).coerceIn(topLimit, bottomLimit),
                            )
                        },
                    )
                }
                .pointerInput(buttonsVisible) {
                    detectTapGestures {
                        if (buttonsVisible) onOpen() else {
                            buttonsVisible = true
                            idleKey += 1
                        }
                    }
                },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 10.dp,
        ) {
            Column {
                Box(
                    Modifier.fillMaxWidth().height(2.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                ) {
                    Box(
                        Modifier.fillMaxWidth(progress).fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(start = 8.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReadingCover(book.cover, Modifier.size(38.dp), radius = 8.dp, title = book.name)
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(
                            text = readableName(book.name, "未知书名"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = chapter?.let {
                                readableName(it.name, "第 ${AudioPlayback.chapterIndex + 1} 章")
                            }.orEmpty(),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (buttonsVisible) {
                        IconButton(
                            onClick = {
                                AudioPlayback.toggle()
                                idleKey += 1
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (playing) "暂停" else "继续播放",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { AudioPlayback.stop() }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "关闭播放",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
