package com.github.tvbox.osc.mobile.ext.audio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Toc
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.github.tvbox.osc.mobile.ext.audio.AudioFullscreen
import com.github.tvbox.osc.mobile.ext.audio.data.AudioPlayback
import com.github.tvbox.osc.mobile.ext.audio.data.AudioStore
import com.github.tvbox.osc.mobile.reading.ui.ReadingCover
import com.github.tvbox.osc.mobile.reading.ui.readableName

/**
 * 听书播放页：只做界面，播放内核在 [AudioPlayback] 里（全局单例），
 * 所以返回/切 tab 都不会中断播放，重新进来还能接着听。
 */
@Composable
internal fun AudioPlayerScreen(onBack: () -> Unit) {
    val book = AudioPlayback.item
    val chapter = AudioPlayback.chapter
    val chapters = AudioPlayback.chapters
    val playing = AudioPlayback.playing
    val buffering = AudioPlayback.buffering
    val error = AudioPlayback.error
    val position = AudioPlayback.position
    val duration = AudioPlayback.duration

    var tocOpen by remember { mutableStateOf(false) }
    var speedOpen by remember { mutableStateOf(false) }
    var sleepOpen by remember { mutableStateOf(false) }
    var chrome by remember { mutableStateOf(true) }
    var touched by remember { mutableIntStateOf(0) }
    var onShelf by remember(book?.id) {
        mutableStateOf(book?.let { AudioStore.onShelf(it.sourceKey, it.id) } == true)
    }

    // 正在播的时候，控件 4 秒没被点过就自动收起来（暂停时保持常显，免得找不到播放键）
    LaunchedEffect(playing, chrome, touched) {
        if (chrome && playing) {
            kotlinx.coroutines.delay(4000)
            chrome = false
        }
    }

    DisposableEffect(Unit) {
        AudioFullscreen.active = true
        onDispose {
            AudioFullscreen.active = false
            AudioPlayback.saveProgress()
        }
    }

    val screenHeight = LocalConfiguration.current.screenHeightDp
    val coverSize = (screenHeight * 0.34f).coerceIn(160f, 280f).dp

    if (book == null || chapter == null) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "收起")
            }
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    text = "没有正在播放的内容",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures {
                    chrome = !chrome
                    touched += 1
                }
            },
    ) {
        if (chrome) Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 2.dp, end = 2.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "收起播放页")
            }
            Spacer(Modifier.weight(1f))
            // 右上角显示书名（数据来自详情页 / 缓存）
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = readableName(AudioStore.resolveName(book.sourceKey, book.id, book.name), "未知书名"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (chapters.isNotEmpty()) {
                        "${AudioPlayback.chapterIndex + 1}/${chapters.size}"
                    } else "",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = {
                // 关掉播放：会话清空，退出后不会再有悬浮条
                AudioPlayback.stop()
                onBack()
            }) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "关闭播放",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(coverSize)
                    .shadow(18.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                ReadingCover(book?.cover.orEmpty(), Modifier.fillMaxSize(), radius = 24.dp, title = book?.name.orEmpty())
                if (book?.cover.isNullOrBlank()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Toc,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(46.dp),
                        )
                    }
                }
            }
        }

        Text(
            text = chapter?.let { readableName(it.name, "第 ${AudioPlayback.chapterIndex + 1} 章") }
                ?: "没有可播放的章节",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 6.dp),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            TextButton(
                onClick = { AudioPlayback.retry() },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text("重试", fontSize = 12.sp) }
        }

        // 下面是所有播放控件：自动隐藏时整块收起，点一下屏幕再出现
        if (chrome) {
            Spacer(Modifier.height(14.dp))

            SeekBar(
                position = position,
                duration = duration,
                onSeek = { AudioPlayback.seekTo(it) },
            )

        Row(
            Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(timeText(if (duration > 0) position else 0L), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (duration > 0) timeText(duration) else "--:--", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            IconButton(
                onClick = { AudioPlayback.previous() },
                enabled = AudioPlayback.chapterIndex > 0,
            ) {
                Icon(Icons.Outlined.SkipPrevious, contentDescription = "上一章")
            }
            IconButton(onClick = { AudioPlayback.skip(-15_000L) }) {
                Text("-15", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier
                    .padding(horizontal = 16.dp)
                    .size(64.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { AudioPlayback.toggle() },
                contentAlignment = Alignment.Center,
            ) {
                if (buffering && !playing) {
                    CircularProgressIndicator(
                        Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(
                        imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playing) "暂停" else "播放",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            IconButton(onClick = { AudioPlayback.skip(15_000L) }) {
                Text("+15", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = { AudioPlayback.next() },
                enabled = AudioPlayback.chapterIndex < chapters.size - 1,
            ) {
                Icon(Icons.Outlined.SkipNext, contentDescription = "下一章")
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            Pill(
                text = "${trimSpeed(AudioPlayback.speed)}×",
                active = AudioPlayback.speed != 1.0f,
                onClick = { speedOpen = true },
            )
            Spacer(Modifier.width(8.dp))
            Pill(
                text = if (AudioPlayback.sleepMinutes > 0) "${AudioPlayback.sleepMinutes} 分钟后停" else "定时关闭",
                active = AudioPlayback.sleepMinutes > 0,
                onClick = { sleepOpen = true },
            )
            Spacer(Modifier.width(8.dp))
            Pill(text = "目录", active = false, onClick = { tocOpen = true })
            if (book != null) {
                Spacer(Modifier.width(8.dp))
                Pill(
                    text = if (onShelf) "已在书架" else "订阅",
                    active = onShelf,
                    onClick = { onShelf = AudioStore.toggleShelf(book) },
                )
            }
            }
        }

        Spacer(Modifier.height(10.dp).navigationBarsPadding())
        Spacer(Modifier.height(6.dp))
    }

    if (tocOpen) {
        AudioTocDialog(
            chapters = chapters.map { it.name },
            currentIndex = AudioPlayback.chapterIndex,
            onDismiss = { tocOpen = false },
            onPick = { index ->
                tocOpen = false
                AudioPlayback.jumpTo(index)
            },
        )
    }

    if (speedOpen) {
        Dialog(onDismissRequest = { speedOpen = false }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("播放倍速", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioStore.SPEEDS.forEach { item ->
                            Pill(
                                text = "${trimSpeed(item)}×",
                                active = kotlin.math.abs(item - AudioPlayback.speed) < 0.01f,
                                onClick = {
                                    AudioPlayback.changeSpeed(item)
                                    speedOpen = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (sleepOpen) {
        Dialog(onDismissRequest = { sleepOpen = false }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("定时关闭", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 15, 30, 60).forEach { minutes ->
                            Pill(
                                text = if (minutes == 0) "关闭" else "$minutes 分钟",
                                active = AudioPlayback.sleepMinutes == minutes,
                                onClick = {
                                    AudioPlayback.setSleep(minutes)
                                    sleepOpen = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 自己画的进度条：整条 34dp 高都能按住拖动，松手才 seek。
 * 之前用 Material Slider 在「每 400ms 刷新一次进度」的情况下会被外部值反复覆盖，
 * 手指按住也推不动，这里把拖动中的值完全交给本地状态，跟播放进度彻底分开。
 */
@Composable
private fun SeekBar(position: Long, duration: Long, onSeek: (Long) -> Unit) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val total = duration.coerceAtLeast(0L)
    val shown = dragFraction ?: if (total > 0L) (position.toFloat() / total).coerceIn(0f, 1f) else 0f
    val scheme = MaterialTheme.colorScheme

    Box(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 20.dp)
            .pointerInput(total) {
                if (total <= 0L) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    dragFraction = (down.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    drag(down.id) { change ->
                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        change.consume()
                    }
                    dragFraction?.let { onSeek((it * total).toLong()) }
                    dragFraction = null
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50))
                .background(scheme.surfaceVariant.copy(alpha = 0.7f)),
        )
        Box(
            Modifier.fillMaxWidth(shown).height(4.dp).clip(RoundedCornerShape(50))
                .background(scheme.primary),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (shown > 0f) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(scheme.primary),
                )
            }
        }
    }
}

@Composable
private fun Pill(text: String, active: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(50))
            .background(if (active) scheme.primary else scheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            color = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun AudioTocDialog(
    chapters: List<String>,
    currentIndex: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        if (currentIndex in chapters.indices) {
            runCatching { listState.scrollToItem((currentIndex - 3).coerceAtLeast(0)) }
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(0.94f),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    text = "目录 · 共 ${chapters.size} 章",
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp), state = listState) {
                    itemsIndexed(chapters) { index, name ->
                        val active = index == currentIndex
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    else Color.Transparent,
                                )
                                .clickable { onPick(index) }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = name,
                                modifier = Modifier.weight(1f),
                                fontSize = 13.sp,
                                color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (active) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun trimSpeed(value: Float): String =
    if (kotlin.math.abs(value - value.toInt()) < 0.01f) value.toInt().toString()
    else String.format("%.2f", value).trimEnd('0').trimEnd('.')

internal fun timeText(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val total = ms / 1000
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}
