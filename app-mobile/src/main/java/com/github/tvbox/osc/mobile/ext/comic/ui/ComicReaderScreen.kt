package com.github.tvbox.osc.mobile.ext.comic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Toc
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import com.github.tvbox.osc.mobile.ext.comic.ComicFullscreen
import com.github.tvbox.osc.mobile.ext.comic.data.ComicDetail
import com.github.tvbox.osc.mobile.ext.comic.data.ComicReaderMode
import com.github.tvbox.osc.mobile.ext.comic.data.ComicRepository
import com.github.tvbox.osc.mobile.ext.comic.data.ComicSource
import com.github.tvbox.osc.mobile.ext.comic.data.ComicStore
import com.github.tvbox.osc.mobile.reading.data.DownloadCenter
import com.github.tvbox.osc.mobile.reading.data.DownloadKind
import com.github.tvbox.osc.mobile.extension.ReadingPushes
import com.github.tvbox.osc.mobile.reading.ui.DownloadCenterScreen
import com.github.tvbox.osc.mobile.reading.ui.ReadingTocDrawer
import com.github.tvbox.osc.mobile.reading.ui.TocEntry
import com.github.tvbox.osc.mobile.reading.data.ReadingDownload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 阅读器：条漫纵向连续滚动 / 页漫左右翻页，双指缩放，点画面切换控件。
 *
 * 加载慢的处理：
 * 1. 章节图片列表带内存缓存（[ComicRepository]），退出去再进来不重复请求；
 * 2. 按设置预加载当前页之后的图片；
 * 3. 顺手预热下一话的图片列表，点「下一话」不用再等一次接口。
 *
 * 顶栏有「目录」和设置入口（阅读模式、预加载页数），底部是上一话 / 下一话。
 */
@Composable
internal fun ComicReaderScreen(
    source: ComicSource?,
    detail: ComicDetail,
    initialChapterIndex: Int,
    initialPage: Int,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val chapterCount = detail.chapters.size
    var chapterIndex by remember(detail.item.id) {
        mutableIntStateOf(initialChapterIndex.coerceIn(0, (chapterCount - 1).coerceAtLeast(0)))
    }
    var pendingPage by remember(detail.item.id) { mutableIntStateOf(initialPage.coerceAtLeast(0)) }
    var pages by remember(detail.item.id) { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember(detail.item.id) { mutableStateOf(true) }
    var error by remember(detail.item.id) { mutableStateOf<String?>(null) }
    var reload by remember(detail.item.id) { mutableIntStateOf(0) }
    var mode by remember { mutableStateOf(ComicStore.readerMode()) }
    var preload by remember { mutableIntStateOf(ComicStore.preloadCount()) }
    var chrome by remember { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    var tocOpen by remember { mutableStateOf(false) }
    var settingOpen by remember { mutableStateOf(false) }
    var shownPage by remember(detail.item.id) { mutableIntStateOf(initialPage.coerceAtLeast(0)) }
    var onShelf by remember(detail.item.id) {
        mutableStateOf(ComicStore.onShelf(detail.item.sourceKey, detail.item.id))
    }
    var manageOpen by remember { mutableStateOf(false) }
    var autoAt by remember(detail.item.id) { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()

    val chapter = detail.chapters.getOrNull(chapterIndex)

    LaunchedEffect(Unit) { DownloadCenter.bind(context) }

    DisposableEffect(Unit) {
        ComicFullscreen.active = true
        onDispose { ComicFullscreen.active = false }
    }

    LaunchedEffect(chapterIndex, reload) {
        val current = detail.chapters.getOrNull(chapterIndex)
        val src = source
        if (current == null || src == null) {
            error = "章节或源不可用"
            loading = false
            return@LaunchedEffect
        }
        error = null
        // 命中缓存直接出图，不闪加载态
        val local = withContext(Dispatchers.IO) {
            runCatching {
                ReadingDownload.localPages(
                    context, ReadingDownload.storageName(detail.item.name, src.key),
                    ReadingDownload.storageName(current.name, current.id),
                )
            }.getOrNull()
        }
        if (local != null) {
            pages = local
            loading = false
            if (local.isNotEmpty()) ReadingPushes.bridge?.opened(src.key, detail.item.id, current.id, 0)
            return@LaunchedEffect
        }
        val cached = ComicRepository.cachedPages(src, current.id)
        if (cached != null && cached.isNotEmpty()) {
            pages = cached
            loading = false
        } else {
            pages = emptyList()
            loading = true
        }
        runCatching { ComicRepository.chapterPages(src, current.id) }
            .onSuccess { list ->
                pages = list
                if (list.isEmpty()) {
                    error = "这一话没有返回图片"
                } else {
                    ReadingPushes.bridge?.opened(src.key, detail.item.id, current.id, 0)
                }
            }
            .onFailure { error = it.message?.takeIf(String::isNotBlank) ?: "图片列表加载失败" }
        loading = false
    }

    // 预热下一话的图片列表
    LaunchedEffect(chapterIndex, pages) {
        val src = source ?: return@LaunchedEffect
        val next = detail.chapters.getOrNull(chapterIndex + 1) ?: return@LaunchedEffect
        if (pages.isEmpty()) return@LaunchedEffect
        ComicRepository.prefetch(src, next.id)
    }

    // 只预取视口后面的几页，长章节不会一次性排队数百个请求。
    LaunchedEffect(pages, preload, shownPage) {
        if (preload <= 0 || pages.isEmpty()) return@LaunchedEffect
        val widthPx = context.resources.displayMetrics.widthPixels
        val loader = context.imageLoader
        val first = (shownPage + 1).coerceAtMost(pages.size)
        pages.subList(first, (first + preload).coerceAtMost(pages.size)).forEach { url ->
            launch {
                loader.execute(ImageRequest.Builder(context).data(url).size(widthPx).build())
            }
        }
    }

    LaunchedEffect(chapterIndex, pages) { zoomed = false }

    val saveProgress: (Int) -> Unit = { page ->
        shownPage = page
        val current = detail.chapters.getOrNull(chapterIndex)
        if (current != null) {
            ComicStore.saveProgress(detail.item, current.id, current.name, chapterIndex, page)
            val permille = if (pages.isEmpty()) 0 else ((page + 1) * 1000 / pages.size).coerceIn(0, 1000)
            ReadingPushes.bridge?.progress(
                source?.key ?: detail.item.sourceKey,
                detail.item.id, current.id, permille, false,
            )
        }
    }

    fun goChapter(delta: Int) {
        val next = chapterIndex + delta
        if (next in detail.chapters.indices) {
            chapterIndex = next
            pendingPage = 0
            shownPage = 0
            zoomed = false
        }
    }

    /** 滑到本话末尾：还有下一话就直接续上，没有了提示一句（1.2 秒内只触发一次，防连跳） */
    fun autoNext() {
        val now = System.currentTimeMillis()
        if (now - autoAt < 1200) return
        autoAt = now
        if (chapterIndex < chapterCount - 1) {
            val current = detail.chapters.getOrNull(chapterIndex)
            if (current != null) {
                ReadingPushes.bridge?.progress(
                    source?.key ?: detail.item.sourceKey,
                    detail.item.id, current.id, 1000, true,
                )
            }
            goChapter(1)
        } else {
            android.widget.Toast.makeText(context, "已经是最新一话，没有更新内容", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun downloadChapter() {
        val current = chapter ?: return
        if (pages.isEmpty()) {
            android.widget.Toast.makeText(context, "图片还没加载好", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val src = source
        if (src == null) {
            android.widget.Toast.makeText(context, "找不到这个漫画源", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        DownloadCenter.enqueue(
            kind = DownloadKind.Comic,
            sourceKey = src.key,
            bookName = detail.item.name,
            chapters = listOf(current.name to current.id),
        )
        android.widget.Toast.makeText(context, "本话已加入下载队列，在「下载」里看进度", android.widget.Toast.LENGTH_SHORT).show()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { chrome = !chrome } },
    ) {
        when {
            loading -> ComicLoading("加载图片…")
            error != null -> ComicError(error!!, onRetry = { reload += 1 })
            pages.isEmpty() -> ComicEmpty("这一话没有图片")
            mode == ComicReaderMode.Webtoon -> WebtoonReader(
                pages = pages,
                targetPage = pendingPage,
                onPage = saveProgress,
                hasNext = chapterIndex < chapterCount - 1,
                onReachEnd = { autoNext() },
                onUserScroll = { chrome = false },
            )
            else -> PagedReader(
                pages = pages,
                targetPage = pendingPage,
                onPage = saveProgress,
                onZoom = { zoomed = it },
                userScrollEnabled = !zoomed,
                hasNext = chapterIndex < chapterCount - 1,
                onReachEnd = { autoNext() },
                onUserScroll = { chrome = false },
            )
        }


        if (chrome) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color(0x00000000))))
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "返回", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = detail.item.name,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = buildString {
                                append(chapter?.name.orEmpty())
                                if (pages.isNotEmpty()) append(" · ").append("${pages.size} 页")
                            },
                            color = Color(0xCCFFFFFF),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = {
                        onShelf = ComicStore.toggleShelf(detail.item)
                        android.widget.Toast.makeText(
                            context,
                            if (onShelf) "已加入书架" else "已移出书架",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }) {
                        Icon(
                            imageVector = if (onShelf) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (onShelf) "移出书架" else "加入书架",
                            tint = if (onShelf) MaterialTheme.colorScheme.primary else Color.White,
                        )
                    }
                    IconButton(onClick = { downloadChapter() }) {
                        Icon(Icons.Outlined.Download, contentDescription = "下载本话", tint = Color.White)
                    }
                }
            }

            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0x00000000), Color(0xCC000000))))
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ChapterButton("上一话", enabled = chapterIndex > 0) { goChapter(-1) }
                Text(
                    text = buildString {
                        append("${chapterIndex + 1}/$chapterCount 话")
                        if (pages.isNotEmpty()) {
                            append("  ·  ")
                            append((shownPage + 1).coerceIn(1, pages.size))
                            append("/")
                            append(pages.size)
                            append(" 页")
                        }
                    },
                    color = Color(0xCCFFFFFF),
                    fontSize = 12.sp,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ComicTool(Icons.Outlined.Toc, "目录") { tocOpen = true }
                    ComicTool(Icons.Outlined.Tune, "设置") { settingOpen = true }
                    ComicTool(Icons.Outlined.Download, "下载") { manageOpen = true }
                }
            }
        }
    }

    if (tocOpen) {
        ReadingTocDrawer(
            title = "目录",
            entries = detail.chapters.mapIndexed { index, chapter -> TocEntry(chapter.name, index.toString()) },
            activeIndex = chapterIndex,
            bottomPadding = 12.dp,
            onDismiss = { tocOpen = false },
            onPick = { index ->
                tocOpen = false
                if (index != chapterIndex) {
                    chapterIndex = index
                    shownPage = 0
                    pendingPage = 0
                    zoomed = false
                }
            },
        )
    }

    if (settingOpen) {
        ComicSettingDialog(
            mode = mode,
            preload = preload,
            onMode = {
                pendingPage = shownPage
                mode = it
                ComicStore.setReaderMode(it)
                zoomed = false
            },
            onPreload = {
                preload = it
                ComicStore.setPreloadCount(it)
            },
            onDismiss = { settingOpen = false },
        )
    }

    if (manageOpen) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            DownloadCenterScreen(bottomPadding = 12.dp, onBack = { manageOpen = false })
        }
    }
}

@Composable
private fun ChapterButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x33FFFFFF))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            color = if (enabled) Color.White else Color(0x55FFFFFF),
            fontSize = 12.sp,
        )
    }
}

/** 底栏小图标按钮（目录 / 设置） */
@Composable
private fun ComicTool(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = Color(0xE6FFFFFF), modifier = Modifier.size(20.dp))
        Text(label, color = Color(0xB3FFFFFF), fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

/** 阅读设置：阅读模式 + 图片预加载页数 */
@Composable
private fun ComicSettingDialog(
    mode: ComicReaderMode,
    preload: Int,
    onMode: (ComicReaderMode) -> Unit,
    onPreload: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(0.94f),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("阅读设置", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)

                Text(
                    text = "阅读模式",
                    modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                    fontSize = 13.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OptionPill("条漫（上下滑）", mode == ComicReaderMode.Webtoon) {
                        onMode(ComicReaderMode.Webtoon)
                    }
                    OptionPill("页漫（左右翻）", mode == ComicReaderMode.Paged) {
                        onMode(ComicReaderMode.Paged)
                    }
                }

                Text(
                    text = "预加载页数（越多越费流量）",
                    modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
                    fontSize = 13.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComicStore.PRELOAD_OPTIONS.forEach { value ->
                        OptionPill(if (value == 0) "关闭" else "$value", preload == value) { onPreload(value) }
                    }
                }

                Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("完成") }
                }
            }
        }
    }
}

@Composable
private fun OptionPill(text: String, active: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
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

/** 条漫：一列图片，滑到底自动进下一话（没有下一话就提示一句） */
@Composable
private fun WebtoonReader(
    pages: List<String>,
    targetPage: Int,
    onPage: (Int) -> Unit,
    hasNext: Boolean,
    onReachEnd: () -> Unit,
    onUserScroll: () -> Unit,
) {
    val listState = rememberLazyListState()
    // 手一滑就把顶栏/底栏收起来（沉浸看漫画，和番茄/快看一致）
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.distinctUntilChanged().collect { moving ->
            if (moving) onUserScroll()
        }
    }
    LaunchedEffect(pages) {
        if (pages.isNotEmpty()) {
            listState.scrollToItem(targetPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
        }
    }
    LaunchedEffect(pages) {
        if (pages.isEmpty()) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }.distinctUntilChanged().collect { page -> onPage(page) }
    }
    // 用户真的滑到底（不能再往下滚）才续下一话：图片还没解码时列表高度是 0，
    // 那种「一进来就已经到底」不算，否则会连环跳章
    LaunchedEffect(pages) {
        if (pages.isEmpty()) return@LaunchedEffect
        var userScrolled = false
        snapshotFlow {
            Triple(listState.isScrollInProgress, listState.canScrollForward, listState.firstVisibleItemIndex)
        }.collect { (progressing, canForward, index) ->
            if (progressing) userScrolled = true
            if (userScrolled && !canForward && index >= pages.size - 1) onReachEnd()
        }
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(pages, key = { index, url -> "$index-$url" }) { _, url ->
            ZoomableImage(
                url = url,
                modifier = Modifier.fillMaxWidth(),
                imageModifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.FillWidth,
            )
        }
        item(key = "chapter_end") {
            ChapterEndFooter(hasNext = hasNext)
        }
    }
}

/** 本话末尾提示条（条漫用） */
@Composable
private fun ChapterEndFooter(hasNext: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (hasNext) "正在进入下一话…" else "已经是最新一话，没有更新内容",
            color = Color(0x99FFFFFF),
            fontSize = 12.sp,
        )
    }
}

/** 页漫：一屏一页，放大后禁用翻页；翻过最后一页自动进下一话 */
@Composable
private fun PagedReader(
    pages: List<String>,
    targetPage: Int,
    onPage: (Int) -> Unit,
    onZoom: (Boolean) -> Unit,
    userScrollEnabled: Boolean,
    hasNext: Boolean,
    onReachEnd: () -> Unit,
    onUserScroll: () -> Unit,
) {
    // 末尾多一页「本话结束」，翻过去就等于滑到底
    val pageCount = pages.size + 1
    val pagerState = rememberPagerState(pageCount = { pageCount })
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }.distinctUntilChanged().collect { moving ->
            if (moving) onUserScroll()
        }
    }
    LaunchedEffect(pages) {
        if (pages.isNotEmpty()) {
            pagerState.scrollToPage(targetPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
        }
    }
    LaunchedEffect(pages) {
        if (pages.isEmpty()) return@LaunchedEffect
        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { page ->
            if (page < pages.size) onPage(page) else onReachEnd()
        }
    }
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = userScrollEnabled,
        beyondViewportPageCount = 2,
    ) { index ->
        if (index < pages.size) {
            ZoomableImage(
                url = pages[index],
                modifier = Modifier.fillMaxSize(),
                imageModifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                onZoomChanged = onZoom,
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (hasNext) "正在进入下一话…" else "已经是最新一话，没有更新内容",
                    color = Color(0x99FFFFFF),
                    fontSize = 13.sp,
                )
            }
        }
    }
}

/**
 * 可缩放图片：只吞双指手势（单指留给列表/翻页），放大后单指拖动改为平移。
 * 解码宽度按屏宽下发（和 ui/image/Pic.kt 一样的单参 size 用法），避免按原图全尺寸解码。
 */
@Composable
private fun ZoomableImage(
    url: String,
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillWidth,
    onZoomChanged: (Boolean) -> Unit = {},
) {
    var scale by remember(url) { mutableStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    val context = LocalContext.current
    val widthPx = context.resources.displayMetrics.widthPixels
    var attempt by remember(url) { mutableIntStateOf(0) }
    var loaded by remember(url, attempt) { mutableStateOf(false) }
    var failed by remember(url, attempt) { mutableStateOf(false) }

    Box(
        modifier
            .clipToBounds()
            .pointerInput(url) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                        if (event.changes.size >= 2) {
                            val next = (scale * event.calculateZoom()).coerceIn(1f, 5f)
                            scale = next
                            offset = if (next > 1.001f) offset + event.calculatePan() else Offset.Zero
                            onZoomChanged(next > 1.001f)
                            event.changes.forEach { it.consume() }
                        } else if (scale > 1.001f) {
                            offset += event.calculatePan()
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
    ) {
        // 未解码时保留占位高度，避免列表把未加载的整话测量成零高度。
        if (!loaded) {
            Box(
                imageModifier.then(if (contentScale == ContentScale.FillWidth) Modifier.height(280.dp) else Modifier)
                    .clickable(enabled = failed) { attempt++ },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (failed) "图片加载失败，点击重试" else "加载中…", color = Color.Gray)
            }
        }
        androidx.compose.runtime.key(url, attempt) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(url).size(widthPx).build(),
                contentDescription = null,
                modifier = imageModifier,
                contentScale = contentScale,
                onSuccess = { loaded = true },
                onError = { failed = true },
            )
        }
    }
}
