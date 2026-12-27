package com.github.tvbox.osc.mobile

import androidx.test.platform.app.InstrumentationRegistry
import com.github.tvbox.osc.mobile.ext.audio.data.AudioPlayback
import com.github.tvbox.osc.mobile.ext.audio.data.AudioRepository
import com.github.tvbox.osc.mobile.ext.comic.data.ComicSource
import com.github.tvbox.osc.mobile.ext.comic.data.site.TvBoxApiSite
import com.github.tvbox.osc.mobile.ext.novel.data.NovelRepository
import com.github.tvbox.osc.mobile.extension.MobileExtensions
import com.github.tvbox.osc.mobile.reading.data.*
import com.github.tvbox.osc.mobile.reading.data.site.DrpyReadingSite
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

class ReadingRegressionTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val book = "fixture-" + System.nanoTime()

    private fun awaitState(predicate: () -> Boolean) {
        repeat(150) {
            if (predicate()) return
            Thread.sleep(50)
        }
        assertTrue(predicate())
    }

    @Test fun registry() {
        val registry = MobileExtensions.registry
        assertTrue(MobileExtensions.failures.toString(), MobileExtensions.failures.isEmpty())
        for (kind in listOf("novel", "comic", "audio")) {
            assertEquals(1, registry.navTabs.count { it.id == "$kind.main" })
            assertEquals(1, registry.downloadWorkers.count { it.kind == kind })
        }
        assertTrue(registry.rootOverlays.isNotEmpty())
    }

    @Test fun failedChapterCanRetry() {
        DownloadCenter.init(context)
        DownloadCenter.enqueue(DownloadKind.Novel, book, book, listOf("A" to "1", "B" to "2"))
        val id = DownloadCenter.tasks.first { it.bookName == book }.id
        fun task() = DownloadCenter.tasks.first { it.id == id }
        try {
            repeat(2) {
                if (it > 0) DownloadCenter.resume(id)
                awaitState { task().failed }
                assertEquals(0, task().done)
                assertTrue(task().message.contains("第 1 章"))
            }
            DownloadCenter.cancel(id)
            assertTrue(task().canceled)
        } finally {
            DownloadCenter.remove(id)
        }
    }

    @Test fun storageIsolation() {
        val long = "同名".repeat(80)
        val a = ReadingDownload.storageName(long, "1")
        val b = ReadingDownload.storageName(long, "2")
        assertNotEquals(a, b)
        assertEquals(a, ReadingDownload.safeName(a))
        assertTrue(ReadingDownload.safeName("..").isEmpty())
    }

    @Test fun readingProtocolsAndOfflineFiles() {
        ServerSocket(0, 8, InetAddress.getByName("127.0.0.1")).use { server ->
            val base = "http://127.0.0.1:${server.localPort}"
            thread(isDaemon = true) {
                while (!server.isClosed) {
                    val socket = runCatching { server.accept() }.getOrNull() ?: break
                    socket.use {
                        val input = it.getInputStream().bufferedReader()
                        val path = input.readLine() ?: return@use
                        while (!input.readLine().isNullOrEmpty()) Unit
                        val status = if ("/bad" in path) "503 Error" else "200 OK"
                        val body = when {
                            "play=" !in path -> """{"list":[{"vod_id":"1","vod_name":"Book","vod_play_from":"src","vod_play_url":"One\u0024a#Two\u0024b"}]}"""
                            "/api/comic" in path -> """{"url":"pics://$base/1.jpg&&$base/2.jpg"}"""
                            "/api/audio" in path -> """{"url":"$base/1.mp3"}"""
                            else -> """{"content":"test chapter"}"""
                        }
                        it.getOutputStream().write(("HTTP/1.1 $status\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n" + body).toByteArray())
                    }
                }
            }
            val src = ReadingSource(book, book, "$base/api/novel")
            try {
                runBlocking {
                    assertEquals("Book", DrpyReadingSite.search(src, "Book", 1).items.single().name)
                    val chapters = DrpyReadingSite.detail(src, "1").chapters
                    assertEquals(2, chapters.size)
                    val id = chapters.first().id
                    val novel = NovelRepository.chapter(src, id)
                    assertEquals("test chapter", novel.text)
                    val file = ReadingDownload.saveNovelChapter(context, book, "A", "One", novel.text)
                    assertTrue(file.readText().endsWith(novel.text))
                    assertEquals("$base/1.mp3", AudioRepository.track(src.copy(api = "$base/api/audio"), id).url)
                    val pages = TvBoxApiSite.chapterPages(ComicSource(book, book, "$base/api/comic"), id)
                    assertEquals(2, pages.size)
                    assertTrue(runCatching {
                        ReadingDownload.saveComicChapter(context, book, "A", listOf(pages.first(), "$base/bad"))
                    }.isFailure)
                    assertNull(ReadingDownload.localPages(context, book, "A"))
                    ReadingDownload.saveComicChapter(context, book, "A", pages)
                    assertEquals(2, ReadingDownload.localPages(context, book, "A")?.size)
                }
            } finally {
                ReadingDownload.deleteBook(context, "comic", book)
                ReadingDownload.deleteBook(context, "novel", book)
            }
        }
    }

    @Test fun audioSwitchAndStop() {
        val key = ReadingDownload.storageName(book, book)
        val chapters = (1..3).map { ReadingChapter("$it", "Chapter $it") }
        try {
            for (chapter in chapters) {
                val file = File(ReadingDownload.audioDir(context, key),
                    ReadingDownload.storageName(chapter.name, chapter.id) + ".wav")
                val pcm = java.nio.ByteBuffer.allocate(44 + 160000).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                pcm.put("RIFF".toByteArray()).putInt(160036).put("WAVEfmt ".toByteArray())
                pcm.putInt(16).putShort(1).putShort(1).putInt(8000).putInt(16000).putShort(2).putShort(16)
                pcm.put("data".toByteArray()).putInt(160000)
                file.writeBytes(pcm.array())
            }
            instrumentation.runOnMainSync {
                AudioPlayback.open(context, book, ReadingItem(book, book), chapters, 0)
                repeat(12) { AudioPlayback.jumpTo(it % 3) }
            }
            awaitState { AudioPlayback.playing && AudioPlayback.position > 0 }
            instrumentation.runOnMainSync {
                assertEquals(2, AudioPlayback.chapterIndex)
                AudioPlayback.pause()
                AudioPlayback.seekTo(2000)
                AudioPlayback.previous()
                AudioPlayback.stop()
            }
            Thread.sleep(350)
            assertNull(AudioPlayback.item)
            assertNull(AudioPlayback.error)
            assertFalse(AudioPlayback.playing)
        } finally {
            instrumentation.runOnMainSync { AudioPlayback.stop() }
            com.github.tvbox.osc.mobile.ext.audio.data.AudioStore.removeProgress(book, book)
            ReadingDownload.deleteBook(context, "audio", key)
        }
    }
}
