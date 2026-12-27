package com.github.tvbox.osc.mobile.reading.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SwapVert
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

/** 目录里的一行：显示名 + 标识（章节 id / 序号） */
data class TocEntry(val name: String, val tag: String)

/**
 * 目录抽屉（小说 / 漫画 / 听书共用）：从屏幕左侧滑出，
 * 右侧带一条可拖动的滚动条，内容不会被底栏挡住。
 */
@Composable
fun ReadingTocDrawer(
    title: String,
    entries: List<TocEntry>,
    activeIndex: Int,
    bottomPadding: Dp,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
    descending: Boolean = false,
    onToggleDescending: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = true),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(start = 6.dp, top = 8.dp, bottom = bottomPadding + 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.78f).fillMaxHeight(),
                shape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp),
                color = scheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 16.dp,
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "共 ${entries.size} 条",
                                fontSize = 11.sp,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        if (onToggleDescending != null) {
                            IconButton(onClick = onToggleDescending) {
                                Icon(
                                    Icons.Outlined.SwapVert,
                                    contentDescription = "切换顺序",
                                    tint = if (descending) scheme.primary else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "关闭", modifier = Modifier.size(20.dp))
                        }
                    }
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        val listState = rememberLazyListState()
                        LaunchedEffect(entries.size) {
                            if (activeIndex > 2 && entries.isNotEmpty()) {
                                listState.scrollToItem((activeIndex - 2).coerceIn(0, entries.lastIndex))
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(start = 8.dp),
                            state = listState,
                        ) {
                            itemsIndexed(entries) { index, entry ->
                                val active = index == activeIndex
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (active) scheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                                        )
                                        .clickable { onPick(index) }
                                        .padding(start = 10.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = entry.name.ifBlank { "第 ${index + 1} 章" },
                                        modifier = Modifier.weight(1f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (active) scheme.primary else scheme.onSurface,
                                    )
                                    if (active) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = scheme.primary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                            item { Box(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {} }
                        }
                        TocScrollBar(
                            state = listState,
                            total = entries.size,
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 目录右侧的竖向滚动条：拖动滑块可快速跳转（按位置比例直接定位到条目），点轨道也能跳。
 */
@Composable
fun TocScrollBar(state: LazyListState, total: Int, modifier: Modifier = Modifier) {
    if (total <= 0) return
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    BoxWithConstraints(modifier.width(16.dp)) {
        val track = maxHeight
        val info = state.layoutInfo
        val visible = info.visibleItemsInfo.size.coerceAtLeast(1)
        val thumbHeight: Dp = if (total <= visible) {
            track - 4.dp
        } else {
            (track * (visible.toFloat() / total)).coerceAtLeast(36.dp)
        }
        val maxOffset = (track - thumbHeight - 4.dp).coerceAtLeast(0.dp)
        val first = info.visibleItemsInfo.firstOrNull()?.index ?: 0
        val travel = (total - visible).coerceAtLeast(1)
        val progress = (first.toFloat() / travel).coerceIn(0f, 1f)
        fun jumpTo(y: Float) {
            val heightPx = track.value
            if (heightPx <= 0f) return
            val ratio = (y / heightPx).coerceIn(0f, 1f)
            val index = (ratio * (total - 1)).toInt().coerceIn(0, total - 1)
            scope.launch { state.scrollToItem(index) }
        }
        Box(
            Modifier
                .padding(vertical = 2.dp)
                .offset(y = maxOffset * progress)
                .width(5.dp)
                .fillMaxHeight(if (total <= visible) 1f else (thumbHeight.value / track.value).coerceIn(0.06f, 1f))
                .clip(RoundedCornerShape(50))
                .background(scheme.onSurface.copy(alpha = 0.32f)),
        )
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(total, track) {
                    detectTapGestures { offset -> jumpTo(offset.y) }
                }
                .pointerInput(total, track) {
                    var startY = 0f
                    var moved = 0f
                    detectDragGestures(
                        onDragStart = { offset ->
                            startY = offset.y
                            moved = 0f
                            jumpTo(startY)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            moved += dragAmount.y
                            jumpTo((startY + moved).coerceIn(0f, track.value))
                        },
                    )
                },
        )
    }
}
