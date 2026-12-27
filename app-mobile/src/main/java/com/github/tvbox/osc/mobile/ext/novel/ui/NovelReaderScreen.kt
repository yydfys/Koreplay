package com.github.tvbox.osc.mobile.ext.novel.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Toc
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.github.tvbox.osc.mobile.ext.novel.NovelFullscreen
import com.github.tvbox.osc.mobile.ext.novel.data.NovelBgFit
import com.github.tvbox.osc.mobile.ext.novel.data.NovelContent
import com.github.tvbox.osc.mobile.ext.novel.data.NovelCustomFont
import com.github.tvbox.osc.mobile.ext.novel.data.NovelFont
import com.github.tvbox.osc.mobile.ext.novel.data.NovelFontFamily
import com.github.tvbox.osc.mobile.ext.novel.data.NovelRepository
import com.github.tvbox.osc.mobile.ext.novel.data.NovelStore
import com.github.tvbox.osc.mobile.ext.novel.data.NovelTheme
import com.github.tvbox.osc.mobile.ext.novel.tts.NovelTts
import com.github.tvbox.osc.mobile.reading.data.DownloadCenter
import com.github.tvbox.osc.mobile.reading.data.DownloadKind
import com.github.tvbox.osc.mobile.reading.data.ReadingDetail
import com.github.tvbox.osc.mobile.reading.data.ReadingHttp
import com.github.tvbox.osc.mobile.reading.ui.DownloadCenterScreen
import com.github.tvbox.osc.mobile.reading.ui.ReadingTocDrawer
import com.github.tvbox.osc.mobile.reading.ui.TocEntry
import com.github.tvbox.osc.mobile.reading.data.ReadingSource
import com.github.tvbox.osc.mobile.extension.ReadingPushes
import com.github.tvbox.osc.mobile.reading.data.ReadingDownload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * 小说阅读器：整章正文上下滚动。
 *
 * 交互约定（与番茄/QQ阅读一致）：
 * - 点正文点一下收起顶/底栏，做沉浸阅读；再点一下回来
 * - 顶栏：返回 / 书名+章名 / 书架 / 下载
 * - 底栏：上一章 · 进度 · 下一章 + 目录 / 排版 / 听书
 * - 排版里可以挑字号、行距、字体、背景色，还能从相册选一张背景图
 * - 听书走系统 TTS，念完一章自动续下一章
 * 字号、行距、字体、背景、背景图全部落 [NovelStore]，退出重进保持。
 */
@Composable
internal fun NovelReaderScreen(
    source: ReadingSource?,
    detail: ReadingDetail,
    initialChapterIndex: Int,
    initialOffset: Int,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chapters = detail.chapters
    var chapterIndex by remember(detail.item.id) {
        mutableIntStateOf(initialChapterIndex.coerceIn(0, (chapters.size - 1).coerceAtLeast(0)))
    }
    var pendingOffset by remember(detail.item.id) { mutableIntStateOf(initialOffset.coerceIn(0, 1000)) }
    var restartAtTop by remember(detail.item.id) { mutableStateOf(initialOffset <= 0) }
    var content by remember(detail.item.id) { mutableStateOf<NovelContent?>(null) }
    var loading by remember(detail.item.id) { mutableStateOf(true) }
    var error by remember(detail.item.id) { mutableStateOf<String?>(null) }
    var reload by remember(detail.item.id) { mutableIntStateOf(0) }

    var fontSize by remember { mutableIntStateOf(NovelStore.fontSize()) }
    var lineHeight by remember { mutableFloatStateOf(NovelStore.lineHeight()) }
    var fontKey by remember { mutableStateOf(NovelStore.fontKey()) }
    var customFonts by remember { mutableStateOf(NovelStore.customFonts()) }
    var theme by remember { mutableStateOf(NovelStore.theme()) }
    var bgImage by remember { mutableStateOf(NovelStore.bgImage()) }
    var bgAlpha by remember { mutableFloatStateOf(NovelStore.bgAlpha()) }
    var bgFit by remember { mutableStateOf(NovelStore.bgFit()) }
    var bgUrlOpen by remember { mutableStateOf(false) }
    var fontUrlOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) }
    var ttsTune by remember { mutableStateOf(false) }
    var manageOpen by remember { mutableStateOf(false) }
    var tocOpen by remember { mutableStateOf(false) }
    var settingOpen by remember { mutableStateOf(false) }
    var downloadOpen by remember { mutableStateOf(false) }
    var chrome by remember { mutableStateOf(true) }
    var onShelf by remember(detail.item.id) { mutableStateOf(NovelStore.onShelf(detail.item.sourceKey, detail.item.id)) }

    val fontFamily = remember(fontKey) { NovelFontFamily.of(fontKey) }

    val scroll = rememberScrollState()
    val chapter = chapters.getOrNull(chapterIndex)

    LaunchedEffect(Unit) { DownloadCenter.bind(context) }

    DisposableEffect(Unit) {
        NovelFullscreen.active = true
        onDispose { NovelFullscreen.active = false }
    }

    /** 把一张图存进应用私有目录（相册授权过期也不会变白），返回绝对路径 */
    suspend fun saveBg(loader: suspend () -> ByteArray?): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = loader() ?: return@runCatching null
            if (bytes.isEmpty()) return@runCatching null
            val dir = File(context.filesDir, "novel_bg").apply { mkdirs() }
            val target = File(dir, "custom_${System.currentTimeMillis()}.img")
            target.writeBytes(bytes)
            target.absolutePath
        }.getOrNull()
    }

    fun applyBg(path: String?) {
        if (path == null) {
            Toast.makeText(context, "这张图读不出来，换一张试试", Toast.LENGTH_SHORT).show()
            return
        }
        bgImage = path
        NovelStore.setBgImage(path)
    }

    // 相册选背景图
    val pickBg = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = "正在读取图片…"
            val saved = saveBg {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            busy = null
            applyBg(saved)
        }
    }

    // 本地字体文件（.ttf/.otf）
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = "正在导入字体…"
            val name = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
                    }
                }.getOrNull()
            }
            val path = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "novel_fonts").apply { mkdirs() }
                    val target = File(dir, "font_${System.currentTimeMillis()}.ttf")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (target.length() > 0L) target.absolutePath else null
                }.getOrNull()
            }
            busy = null
            if (path == null) {
                Toast.makeText(context, "这个字体文件读不出来", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val label = (name ?: "自定义字体").substringBeforeLast('.').take(16)
            NovelStore.addCustomFont(label, path)
            customFonts = NovelStore.customFonts()
            fontKey = "custom:$path"
            NovelStore.setFontKey(fontKey)
            Toast.makeText(context, "已导入字体「$label」", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(chapterIndex, reload) {
        val current = chapters.getOrNull(chapterIndex)
        val src = source
        if (current == null || src == null) {
            error = "章节或源不可用"
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        content = null
        runCatching {
            val local = withContext(Dispatchers.IO) {
                val file = ReadingDownload.novelChapterFile(
                    context, ReadingDownload.storageName(detail.item.name, src.key),
                    ReadingDownload.storageName(current.name, current.id),
                )
                if (file.length() > 0) file.readText() else null
            }
            if (local == null) NovelRepository.chapter(src, current.id)
            else NovelContent(current.name, local.substringAfter("\n\n", local))
        }
            .onSuccess {
                content = it
                if (it.text.isBlank()) {
                    error = "这一章没有取到正文"
                } else {
                    ReadingPushes.bridge?.opened(src.key, detail.item.id, current.id, 0)
                }
            }
            .onFailure { error = it.message?.takeIf(String::isNotBlank) ?: "正文加载失败" }
        loading = false
    }

    // 预取下一章正文：翻过去时直接出字，不用再等接口
    LaunchedEffect(chapterIndex) {
        val src = source ?: return@LaunchedEffect
        val next = chapters.getOrNull(chapterIndex + 1) ?: return@LaunchedEffect
        runCatching { NovelRepository.chapter(src, next.id) }
    }

    // 恢复位置：首次进章按记录的百分比滚；之后改字号/行距/字体时按当前阅读位置重新定位
    LaunchedEffect(chapterIndex, content, fontSize, lineHeight, fontKey) {
        if (content == null) return@LaunchedEffect
        val max0 = scroll.maxValue
        val wanted = when {
            restartAtTop -> 0
            pendingOffset > 0 -> pendingOffset
            max0 in 1 until Int.MAX_VALUE -> (scroll.value * 1000L / max0).toInt()
            else -> 0
        }
        if (wanted <= 0) {
            scroll.scrollTo(0)
            restartAtTop = false
            pendingOffset = 0
            return@LaunchedEffect
        }
        val max = withTimeoutOrNull(2500) {
            snapshotFlow { scroll.maxValue }.first { it in 1 until Int.MAX_VALUE }
        } ?: return@LaunchedEffect
        scroll.scrollTo((max * wanted.toLong() / 1000).toInt().coerceIn(0, max))
        restartAtTop = false
        pendingOffset = 0
    }

    // 滑到本章末尾：自动接下一章；最后一章就提示「没有更新内容」（1.5 秒内只触发一次）
    var autoAt by remember(detail.item.id) { mutableStateOf(0L) }
    LaunchedEffect(chapterIndex, content) {
        if (content == null) return@LaunchedEffect
        snapshotFlow { scroll.maxValue > 0 && scroll.value >= scroll.maxValue - 6 }
            .distinctUntilChanged()
            .collect { atEnd ->
                if (!atEnd) return@collect
                val now = System.currentTimeMillis()
                if (now - autoAt < 1500) return@collect
                autoAt = now
                chapters.getOrNull(chapterIndex)?.let { done ->
                    ReadingPushes.bridge?.progress(
                        source?.key ?: detail.item.sourceKey,
                        detail.item.id, done.id, 1000, true,
                    )
                }
                if (chapterIndex < chapters.size - 1) {
                    pendingOffset = 0
                    restartAtTop = true
                    chapterIndex += 1
                } else {
                    Toast.makeText(context, "已经是最新章节，没有更新内容", Toast.LENGTH_SHORT).show()
                }
            }
    }

    // 进度落库（滚动停下来 1.2 秒后写一次）
    LaunchedEffect(chapterIndex, content) {
        if (content == null) return@LaunchedEffect
        snapshotFlow { scroll.value to scroll.maxValue }
            .distinctUntilChanged()
            .collectLatest { (value, max) ->
                if (max == Int.MAX_VALUE) return@collectLatest
                delay(1200)
                val current = chapters.getOrNull(chapterIndex) ?: return@collectLatest
                val offset = if (max > 0) (value * 1000L / max).toInt() else 0
                NovelStore.saveProgress(detail.item, current.id, current.name, chapterIndex, offset)
                ReadingPushes.bridge?.progress(
                    source?.key ?: detail.item.sourceKey,
                    detail.item.id, current.id, offset, false,
                )
            }
    }

    // 听书：整章念完 -> 自动翻下一章继续念
    var ttsAdvance by remember { mutableIntStateOf(0) }
    var ttsAuto by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        NovelTts.onChapterFinished = { ttsAdvance += 1 }
        onDispose {
            NovelTts.onChapterFinished = null
            NovelTts.stop()
        }
    }
    LaunchedEffect(ttsAdvance) {
        if (ttsAdvance == 0) return@LaunchedEffect
        chapters.getOrNull(chapterIndex)?.let { done ->
            ReadingPushes.bridge?.progress(
                source?.key ?: detail.item.sourceKey,
                detail.item.id, done.id, 1000, true,
            )
        }
        if (chapterIndex < chapters.size - 1) {
            pendingOffset = 0
            restartAtTop = true
            chapterIndex += 1
            ttsAuto = true
        } else {
            Toast.makeText(context, "已经是最新一章了", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(chapterIndex, content) {
        if (!ttsAuto) return@LaunchedEffect
        val current = content ?: return@LaunchedEffect
        ttsAuto = false
        if (current.text.isNotBlank()) {
            NovelTts.speak(context, (chapter?.name ?: detail.item.name).trim(), current.text)
        }
    }
    // 听书时正文跟着语音走
    LaunchedEffect(NovelTts.chunkIndex, NovelTts.active) {
        if (!NovelTts.active || NovelTts.paused || NovelTts.chunkCount <= 0) return@LaunchedEffect
        val max = scroll.maxValue
        if (max > 0) {
            val target = (max.toFloat() * NovelTts.chunkIndex / NovelTts.chunkCount).toInt()
            runCatching { scroll.animateScrollTo(target.coerceIn(0, max)) }
        }
    }

    fun goChapter(delta: Int) {
        val next = chapterIndex + delta
        if (next in chapters.indices) {
            pendingOffset = 0
            restartAtTop = true
            chapterIndex = next
        }
    }

    fun startListening() {
        if (NovelTts.active) {
            NovelTts.toggle()
            return
        }
        val current = content
        if (current == null || current.text.isBlank()) {
            Toast.makeText(context, "正文还没加载好，稍等一下", Toast.LENGTH_SHORT).show()
            return
        }
        NovelTts.speak(context, (chapter?.name ?: detail.item.name).trim(), current.text)
        if (!NovelTts.available) {
            Toast.makeText(context, "系统没有可用的语音引擎，装一个「语音合成」再试", Toast.LENGTH_LONG).show()
        }
    }

    fun startDownload(scopeCount: Int) {
        downloadOpen = false
        val src = source ?: return
        val from = chapterIndex
        val to = when (scopeCount) {
            0 -> chapterIndex
            1 -> (chapterIndex + 19).coerceAtMost(chapters.size - 1)
            else -> chapters.size - 1
        }
        if (from > to) return
        val picked = (from..to).map { index ->
            val chapterItem = chapters[index]
            chapterItem.name to chapterItem.id
        }
        DownloadCenter.enqueue(DownloadKind.Novel, src.key, detail.item.name, picked)
        Toast.makeText(
            context,
            "已加入下载队列（${picked.size} 章），进度在顶栏「下载管理」里看",
            Toast.LENGTH_SHORT,
        ).show()
    }

    val themeSpec = theme
    // 有背景图时顶/底栏用不透明底色，正文区才透图
    val barColor = themeSpec.bg
    val pageBg = if (bgImage.isBlank()) themeSpec.bg else themeSpec.bg.copy(alpha = bgAlpha)

    // 手滑正文就收起顶栏/底栏（听书自动滚动时不收，免得控制面板闪掉）
    LaunchedEffect(chapterIndex) {
        snapshotFlow { scroll.isScrollInProgress }.distinctUntilChanged().collect { moving ->
            if (moving && chrome && !NovelTts.active) chrome = false
        }
    }

    Box(Modifier.fillMaxSize().background(themeSpec.bg)) {
        if (bgImage.isNotBlank()) {
            AsyncImage(
                model = File(bgImage),
                contentDescription = null,
                contentScale = bgFit.contentScale,
                modifier = Modifier.fillMaxSize(),
            )
            // 蒙层强度可调：0 图完全露出来，1 等于纯色背景
            Box(Modifier.fillMaxSize().background(pageBg))
        }

        Column(Modifier.fillMaxSize()) {
            // 顶部工具条（点正文可以收起，做沉浸阅读）
            if (chrome) Row(
                Modifier
                    .fillMaxWidth()
                    .background(barColor)
                    .statusBarsPadding()
                    .padding(start = 2.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "返回", tint = themeSpec.fg)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = detail.item.name,
                        color = themeSpec.fg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = chapter?.name.orEmpty(),
                        color = themeSpec.fg.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = {
                    onShelf = NovelStore.toggleShelf(detail.item)
                    Toast.makeText(context, if (onShelf) "已加入书架" else "已移出书架", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(
                        imageVector = if (onShelf) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (onShelf) "移出书架" else "加入书架",
                        tint = if (onShelf) MaterialTheme.colorScheme.primary else themeSpec.fg,
                    )
                }
                IconButton(onClick = { downloadOpen = true }) {
                    Icon(Icons.Outlined.Download, contentDescription = "下载", tint = themeSpec.fg)
                }
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) { detectTapGestures { chrome = !chrome } },
            ) {
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("正文加载中…", color = themeSpec.fg.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                    error != null -> Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = error!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = { reload += 1 }) { Text("重试") }
                    }
                    else -> Column(
                        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = content?.title?.takeIf { it.isNotBlank() } ?: chapter?.name.orEmpty(),
                            color = themeSpec.fg,
                            fontSize = (fontSize + 3).sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = fontFamily,
                            modifier = Modifier.padding(bottom = 14.dp),
                        )
                        Text(
                            text = content?.text.orEmpty(),
                            color = themeSpec.fg,
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize * lineHeight).sp,
                            fontFamily = fontFamily,
                        )
                        Text(
                            text = if (chapterIndex < chapters.size - 1) "— 本章完，继续下滑看下一章 —" else "— 全书完 —",
                            color = themeSpec.fg.copy(alpha = 0.5f),
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 28.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // 下载走 DownloadCenter 排队，这里不再放浮层，进度看「下载管理」
            }

            // 底部工具区：听书面板 + 章节切换 + 目录/排版/听书
            if (chrome) Column(
                Modifier.fillMaxWidth().background(barColor).navigationBarsPadding(),
            ) {
                if (NovelTts.active) TtsPanel(themeSpec) { ttsTune = true }

                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    NavPill("上一章", enabled = chapterIndex > 0, fg = themeSpec.fg) { goChapter(-1) }
                    ChapterCounter(safeIndex = chapterIndex, total = chapters.size, scroll = scroll, fg = themeSpec.fg)
                }

                Row(
                    Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ReaderTool(Icons.Outlined.Toc, "目录", themeSpec.fg) { tocOpen = true }
                    ReaderTool(Icons.Outlined.FormatSize, "排版", themeSpec.fg) { settingOpen = true }
                    ReaderTool(
                        icon = Icons.Outlined.Headphones,
                        label = if (NovelTts.active && !NovelTts.paused) "朗读中" else "听书",
                        fg = themeSpec.fg,
                        active = NovelTts.active,
                    ) { startListening() }
                }
            }
        }
    }

    if (tocOpen) {
        ReadingTocDrawer(
            title = "目录",
            entries = chapters.mapIndexed { index, chapter -> TocEntry(chapter.name, index.toString()) },
            activeIndex = chapterIndex,
            bottomPadding = 12.dp,
            onDismiss = { tocOpen = false },
            onPick = { index ->
                tocOpen = false
                if (index != chapterIndex) {
                    pendingOffset = 0
                    restartAtTop = true
                    chapterIndex = index
                }
            },
        )
    }

    if (settingOpen) {
        NovelSettingDialog(
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontKey = fontKey,
            theme = theme,
            hasBgImage = bgImage.isNotBlank(),
            bgAlpha = bgAlpha,
            bgFit = bgFit,
            customFonts = customFonts,
            onFontSize = { fontSize = it; NovelStore.setFontSize(it) },
            onLineHeight = { lineHeight = it; NovelStore.setLineHeight(it) },
            onFontKey = { fontKey = it; NovelStore.setFontKey(it) },
            onTheme = { theme = it; NovelStore.setTheme(it) },
            onPickBg = { pickBg.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onBgUrl = { bgUrlOpen = true },
            onClearBg = {
                bgImage = ""
                NovelStore.clearBgImage()
            },
            onBgAlpha = { bgAlpha = it; NovelStore.setBgAlpha(it) },
            onBgFit = { bgFit = it; NovelStore.setBgFit(it) },
            onPickFont = { pickFont.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*")) },
            onFontUrl = { fontUrlOpen = true },
            onRemoveFont = { font ->
                NovelStore.removeCustomFont(font.path)
                customFonts = NovelStore.customFonts()
                fontKey = NovelStore.fontKey()
            },
            busy = busy,
            onDismiss = { settingOpen = false },
        )
    }

    if (bgUrlOpen) {
        UrlInputDialog(
            title = "用网络图片做背景",
            hint = "图片直链，例如 https://…/bg.jpg",
            onDismiss = { bgUrlOpen = false },
            onConfirm = { url ->
                bgUrlOpen = false
                scope.launch {
                    busy = "正在下载背景图…"
                    val saved = saveBg { ReadingHttp.bytes(url, timeoutMs = 30000) }
                    busy = null
                    applyBg(saved)
                }
            },
        )
    }

    if (fontUrlOpen) {
        UrlInputDialog(
            title = "从网址导入字体",
            hint = "ttf/otf 直链，例如 https://…/font.ttf",
            onDismiss = { fontUrlOpen = false },
            onConfirm = { url ->
                fontUrlOpen = false
                scope.launch {
                    busy = "正在下载字体…"
                    val path = withContext(Dispatchers.IO) {
                        runCatching {
                            val bytes = ReadingHttp.bytes(url, timeoutMs = 30000)
                            if (bytes.size < 1024) return@runCatching null
                            val dir = File(context.filesDir, "novel_fonts").apply { mkdirs() }
                            val target = File(dir, "font_${System.currentTimeMillis()}.ttf")
                            target.writeBytes(bytes)
                            target.absolutePath
                        }.getOrNull()
                    }
                    busy = null
                    if (path == null) {
                        Toast.makeText(context, "字体下载失败", Toast.LENGTH_SHORT).show()
                    } else {
                        val label = url.substringBefore('?').substringAfterLast('/').substringBeforeLast('.').take(16)
                        NovelStore.addCustomFont(label.ifBlank { "网络字体" }, path)
                        customFonts = NovelStore.customFonts()
                        fontKey = "custom:$path"
                        NovelStore.setFontKey(fontKey)
                        Toast.makeText(context, "字体已导入", Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (ttsTune) {
        TtsSettingDialog(
            onChanged = {
                NovelTts.useEngine(context, NovelStore.ttsEngine())
            },
            onDismiss = { ttsTune = false },
        )
    }

    if (downloadOpen) {
        val remain = chapters.size - chapterIndex
        DownloadDialog(
            chapterName = chapter?.name.orEmpty(),
            canBatch = remain > 20,
            onDismiss = { downloadOpen = false },
            onCurrent = { startDownload(0) },
            onNext20 = { startDownload(1) },
            onAll = { startDownload(2) },
            onManage = {
                downloadOpen = false
                manageOpen = true
            },
        )
    }

    if (manageOpen) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            DownloadCenterScreen(bottomPadding = 12.dp, onBack = { manageOpen = false })
        }
    }
}

/** 听书控制面板：上一段 / 播放暂停 / 下一段 / 倍速 / 关闭 */
@Composable
private fun TtsPanel(theme: NovelTheme, onTune: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Headphones, contentDescription = null, tint = theme.fg.copy(alpha = 0.75f))
        Text(
            text = "听书 " + (NovelTts.chunkIndex + 1) + "/" + NovelTts.chunkCount,
            color = theme.fg.copy(alpha = 0.75f),
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 6.dp).weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = { NovelTts.previousChunk() }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.SkipPrevious, contentDescription = "上一段", tint = theme.fg)
        }
        IconButton(
            onClick = { NovelTts.toggle() },
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(50)).background(theme.fg.copy(alpha = 0.12f)),
        ) {
            Icon(
                imageVector = if (NovelTts.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                contentDescription = if (NovelTts.paused) "继续" else "暂停",
                tint = theme.fg,
            )
        }
        IconButton(onClick = { NovelTts.nextChunk() }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.SkipNext, contentDescription = "下一段", tint = theme.fg)
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(theme.fg.copy(alpha = 0.1f))
                .clickable {
                    val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
                    val index = speeds.indexOfFirst { it >= NovelTts.speed - 0.01f }
                    NovelTts.changeSpeed(speeds[(index + 1) % speeds.size])
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = ("%sx".format(NovelTts.speed)),
                color = theme.fg.copy(alpha = 0.8f),
                fontSize = 11.sp,
            )
        }
        IconButton(onClick = onTune, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.Settings, contentDescription = "听书设置", tint = theme.fg.copy(alpha = 0.8f))
        }
        IconButton(onClick = { NovelTts.stop() }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.Close, contentDescription = "关闭听书", tint = theme.fg.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun ReaderTool(icon: ImageVector, label: String, fg: Color, active: Boolean = false, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) MaterialTheme.colorScheme.primary else fg.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            color = if (active) MaterialTheme.colorScheme.primary else fg.copy(alpha = 0.65f),
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** 下载范围选择 */
@Composable
private fun DownloadDialog(
    chapterName: String,
    canBatch: Boolean,
    onDismiss: () -> Unit,
    onCurrent: () -> Unit,
    onNext20: () -> Unit,
    onAll: () -> Unit,
    onManage: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(0.9f),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("下载到本地", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "保存成 txt，放在 文件管理/Android/data/<包名>/files/novels/",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                )
                DownloadRow("当前章节", chapterName.ifBlank { "本章" }, onCurrent)
                DownloadRow("后续 20 章", "接着当前章往后下 20 章", onNext20, enabled = canBatch)
                DownloadRow("整本下载", "章节多的书会慢一些，别切太早", onAll)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onManage) { Text("下载管理", fontSize = 12.sp) }
                    TextButton(onClick = onDismiss) { Text("取消") }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(title: String, subtitle: String, onClick: () -> Unit, enabled: Boolean = true) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Download,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Column(Modifier.padding(start = 10.dp).weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChapterCounter(safeIndex: Int, total: Int, scroll: androidx.compose.foundation.ScrollState, fg: Color) {
    // derivedStateOf 把滚动像素收敛成整数百分比，正文滚动时只有这一小块重组
    val percent by androidx.compose.runtime.remember(scroll) {
        androidx.compose.runtime.derivedStateOf {
            if (scroll.maxValue <= 0) 0 else (scroll.value * 100 / scroll.maxValue).coerceIn(0, 100)
        }
    }
    Text(
        text = "${safeIndex + 1} / $total · $percent%",
        color = fg.copy(alpha = 0.6f),
        fontSize = 12.sp,
    )
}

@Composable
private fun NavPill(text: String, enabled: Boolean, fg: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(fg.copy(alpha = if (enabled) 0.12f else 0.05f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(text, color = fg.copy(alpha = if (enabled) 1f else 0.35f), fontSize = 12.sp)
    }
}

/** 排版设置：字号 / 行距 / 字体（含导入）/ 背景（纯色、自选图、网络图、可见度、铺放） */
@Composable
private fun NovelSettingDialog(
    fontSize: Int,
    lineHeight: Float,
    fontKey: String,
    theme: NovelTheme,
    hasBgImage: Boolean,
    bgAlpha: Float,
    bgFit: NovelBgFit,
    customFonts: List<NovelCustomFont>,
    onFontSize: (Int) -> Unit,
    onLineHeight: (Float) -> Unit,
    onFontKey: (String) -> Unit,
    onTheme: (NovelTheme) -> Unit,
    onPickBg: () -> Unit,
    onBgUrl: () -> Unit,
    onClearBg: () -> Unit,
    onBgAlpha: (Float) -> Unit,
    onBgFit: (NovelBgFit) -> Unit,
    onPickFont: () -> Unit,
    onFontUrl: () -> Unit,
    onRemoveFont: (NovelCustomFont) -> Unit,
    busy: String?,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = scheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 560.dp),
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                Text("排版", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)

                StepperRow(
                    label = "字号",
                    value = "$fontSize",
                    onMinus = { onFontSize((fontSize - 1).coerceAtLeast(13)) },
                    onPlus = { onFontSize((fontSize + 1).coerceAtMost(34)) },
                    enabledMinus = fontSize > 13,
                    enabledPlus = fontSize < 34,
                )
                StepperRow(
                    label = "行距",
                    value = "%.1f".format(lineHeight),
                    onMinus = { onLineHeight((lineHeight - 0.1f).coerceAtLeast(1.2f)) },
                    onPlus = { onLineHeight((lineHeight + 0.1f).coerceAtMost(2.4f)) },
                    enabledMinus = lineHeight > 1.21f,
                    enabledPlus = lineHeight < 2.39f,
                )

                Text("字体", modifier = Modifier.padding(top = 12.dp, bottom = 6.dp), fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovelFont.entries.forEach { item ->
                        OptionPill(item.label, fontKey == item.key) { onFontKey(item.key) }
                    }
                }
                if (customFonts.isNotEmpty()) {
                    Row(
                        Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        customFonts.forEach { font ->
                            val active = fontKey == "custom:${font.path}"
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) scheme.primary else scheme.surfaceVariant.copy(alpha = 0.45f))
                                    .clickable { onFontKey("custom:${font.path}") }
                                    .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = font.name,
                                    fontSize = 12.sp,
                                    color = if (active) scheme.onPrimary else scheme.onSurface,
                                )
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "删除字体",
                                    tint = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .size(14.dp)
                                        .clickable { onRemoveFont(font) },
                                )
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BgActionPill("导入本地字体", Icons.Outlined.TextFields, onPickFont)
                    BgActionPill("从网址加字体", Icons.Outlined.Link, onFontUrl)
                }

                Text("背景", modifier = Modifier.padding(top = 14.dp, bottom = 6.dp), fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovelTheme.entries.forEach { item ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(item.bg)
                                .clickable { onTheme(item) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = item.label,
                                color = item.fg,
                                fontSize = 12.sp,
                                fontWeight = if (item == theme) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }

                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BgActionPill("相册选图", Icons.Outlined.Image, onPickBg)
                    BgActionPill("网络图片", Icons.Outlined.Link, onBgUrl)
                    if (hasBgImage) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(scheme.errorContainer.copy(alpha = 0.6f))
                                .clickable(onClick = onClearBg)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text("去掉背景图", fontSize = 12.sp)
                        }
                    }
                }

                if (hasBgImage) {
                    Text(
                        text = "背景图可见度：${((1f - bgAlpha) * 100).toInt()}%",
                        modifier = Modifier.padding(top = 12.dp),
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariant,
                    )
                    Slider(
                        value = 1f - bgAlpha,
                        onValueChange = { onBgAlpha((1f - it).coerceIn(0f, 0.95f)) },
                        valueRange = 0f..0.95f,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NovelBgFit.entries.forEach { fit ->
                            OptionPill(fit.label, fit == bgFit) { onBgFit(fit) }
                        }
                    }
                    Text(
                        text = "看不清字就把可见度调低一点，想把图看清就调高",
                        modifier = Modifier.padding(top = 6.dp),
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant,
                    )
                }

                if (busy != null) {
                    Text(
                        text = busy,
                        modifier = Modifier.padding(top = 10.dp),
                        fontSize = 12.sp,
                        color = scheme.primary,
                    )
                }

                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("完成") }
                }
            }
        }
    }
}

@Composable
private fun BgActionPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
        Text(label, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
    }
}

/** 输入一个图片 / 字体直链 */
@Composable
private fun UrlInputDialog(
    title: String,
    hint: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    placeholder = { Text(hint, fontSize = 12.sp) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                )
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    TextButton(
                        onClick = { onConfirm(text.trim()) },
                        enabled = text.trim().startsWith("http"),
                    ) { Text("确定") }
                }
            }
        }
    }
}

/** 听书引擎与语速：默认系统 TTS，也可以换成手机上装的其他引擎 */
@Composable
private fun TtsSettingDialog(onChanged: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val engines = remember { NovelTts.engines(context) }
    var picked by remember { mutableStateOf(NovelStore.ttsEngine()) }
    var speed by remember { mutableFloatStateOf(NovelTts.speed) }
    val scheme = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = scheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 520.dp),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Text("听书设置", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "用的是手机里的语音合成引擎，没装引擎会读不出来",
                    modifier = Modifier.padding(top = 4.dp),
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant,
                )

                Text("语音引擎", modifier = Modifier.padding(top = 12.dp, bottom = 6.dp), fontSize = 13.sp)
                TtsEngineRow(
                    label = "系统默认",
                    caption = "跟手机设置里的语音合成一致",
                    active = picked.isBlank(),
                ) {
                    picked = ""
                    NovelStore.setTtsEngine("")
                    onChanged()
                }
                engines.forEach { engine ->
                    TtsEngineRow(label = engine.label, caption = engine.pkg, active = picked == engine.pkg) {
                        picked = engine.pkg
                        onChanged()
                    }
                }
                if (engines.isEmpty()) {
                    Text(
                        text = "这台手机没查到额外的语音引擎（系统自带的不一定列出来）",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                Text(
                    text = "语速 %.2f×".format(speed),
                    modifier = Modifier.padding(top = 14.dp),
                    fontSize = 13.sp,
                )
                Slider(
                    value = speed,
                    onValueChange = {
                        speed = it
                        NovelTts.changeSpeed(it)
                    },
                    valueRange = 0.5f..2f,
                )

                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("完成") }
                }
            }
        }
    }
}

@Composable
private fun TtsEngineRow(label: String, caption: String, active: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) scheme.primary.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (active) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (active) scheme.primary else scheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Column(Modifier.padding(start = 8.dp).weight(1f)) {
            Text(label, fontSize = 13.sp)
            Text(
                caption,
                fontSize = 10.sp,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    enabledMinus: Boolean,
    enabledPlus: Boolean,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), fontSize = 13.sp)
        StepButton("－", enabledMinus, onMinus)
        Text(
            text = value,
            modifier = Modifier.width(52.dp),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
        StepButton("＋", enabledPlus, onPlus)
    }
}

@Composable
private fun StepButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.6f else 0.2f),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(text, fontSize = 14.sp)
    }
}

@Composable
private fun OptionPill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (active) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
    }
}
