package com.github.tvbox.osc.mobile.plugins.vpm

import android.net.Uri
import android.util.Base64
import com.fongmi.vodplus.module.media.ModuleEpisode
import com.fongmi.vodplus.module.media.ModuleLine
import com.fongmi.vodplus.module.media.ModuleMedia
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.IOException
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class VpmIntegrationTest {
    @Test fun restoredMediaKeepsExplicitFormat() {
        for (kind in VpmReadingMedia.Kind.entries) {
            val episode = ModuleEpisode.dynamic("e", "Chapter", "dlv://novel/demo")
                .options(JSONObject().put("format", kind.key))
            val media = ModuleMedia.builder().id("book").title("Book")
                .addLine(ModuleLine.builder("main").addEpisode(episode).build())
                .start("main", "e").build()
            val restored = requireNotNull(VpmReadingMedia.decodeMedia(VpmReadingMedia.encodeMedia(media)))
            assertEquals(kind, VpmReadingMedia.kindOfStart(restored))
            assertTrue(restored.lines.single().episodes.single().dynamic)
        }
    }

    @Test fun novelPayloadsPreserveUrlsAndRejectUnresolvedResources() {
        val data = JSONObject().put("url", "dlv://fq/book/chapter")
        assertThrows(IllegalStateException::class.java) { VpmReadingMedia.normalizeNovel(data, "Chapter") }
        data.put("content", "Text")
        VpmReadingMedia.normalizeNovel(data, "Chapter")
        val wrapped = data.getString("url")
        assertEquals("Text", JSONObject(wrapped.removePrefix("novel://")).getString("content"))
        for (url in listOf(wrapped, "https://example.org/chapter")) {
            val result = JSONObject().put("url", url)
            VpmReadingMedia.normalizeNovel(result, "Chapter")
            assertEquals(url, result.getString("url"))
        }
    }

    private val id = "test.vpm." + UUID.randomUUID()
    private val keys by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair() }

    private fun pack(version: Int, path: String = "assets/test.txt", body: String? = "test",
                     badSignature: Boolean = false, otherPublisher: Boolean = false): VpmPendingInstall {
        val file = File.createTempFile("test", ".vpm", VpmRuntime.appContext().cacheDir)
        val digest = MessageDigest.getInstance("SHA-256").digest("test".toByteArray())
            .joinToString("") { "%02x".format(it) }
        val manifest = JSONObject().put("id", id).put("name", "Test").put("version", version.toString())
            .put("versionCode", version).put("sdk", 11).put("minSdk", 23).put("abi", "any")
            .put("kind", "native").put("files", JSONObject().put(path, digest)).toString().toByteArray()
        val publisher = if (otherPublisher) KeyPairGenerator.getInstance("RSA").generateKeyPair() else keys
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(publisher.private)
            update(manifest)
            sign()
        }
        if (badSignature) signature[0] = (signature[0].toInt() xor 1).toByte()
        try {
            ZipOutputStream(file.outputStream()).use { zip ->
                fun entry(name: String, data: ByteArray) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(data)
                    zip.closeEntry()
                }
                entry("manifest.json", manifest)
                entry("signer.pub", Base64.encode(publisher.public.encoded, Base64.NO_WRAP))
                entry("signature.sig", Base64.encode(signature, Base64.NO_WRAP))
                if (body != null) entry(path, body.toByteArray())
            }
            return VpmRuntime.prepareInstall(Uri.fromFile(file))
        } finally {
            file.delete()
        }
    }

    @Test fun rejectsInvalidPackages() {
        assertThrows(IOException::class.java) { pack(1, path = "../escape") }
        assertThrows(IOException::class.java) { pack(1, body = null) }
        assertThrows(SecurityException::class.java) { pack(1, body = "changed") }
        assertThrows(SecurityException::class.java) { pack(1, badSignature = true) }
        val file = File.createTempFile("bad", ".vpm", VpmRuntime.appContext().cacheDir)
        try {
            file.writeText("broken")
            assertThrows(IOException::class.java) { VpmRuntime.prepareInstall(Uri.fromFile(file)) }
        } finally {
            file.delete()
        }
    }

    private fun awaitState(enabled: Boolean?) = runBlocking {
        withTimeout(5000) {
            VpmRuntime.modules.first { modules -> modules.find { it.id == id }?.enabled == enabled }
        }
    }

    @Test fun installLifecycle() {
        val cancelled = pack(1)
        VpmRuntime.discardInstall(cancelled)
        assertFalse(cancelled.stagedArchive.exists())
        try {
            val stale = pack(1)
            VpmRuntime.commitInstall(pack(1))
            assertThrows(IllegalStateException::class.java) { VpmRuntime.commitInstall(stale) }
            VpmRuntime.commitInstall(pack(2))
            assertThrows(IllegalArgumentException::class.java) { pack(1) }
            assertThrows(SecurityException::class.java) { pack(3, otherPublisher = true) }
            assertNull(VpmRuntime.setEnabled(id, false))
            awaitState(false)
            assertFalse(VpmRuntime.isModuleEnabled(id))
            VpmRuntime.uninstall(id)
            awaitState(null)
            VpmRuntime.commitInstall(pack(1))
        } finally {
            VpmRuntime.uninstall(id)
            awaitState(null)
        }
    }
}
