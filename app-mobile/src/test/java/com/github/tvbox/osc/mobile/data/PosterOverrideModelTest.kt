package com.github.tvbox.osc.mobile.data

import com.github.tvbox.osc.bean.VodInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PosterOverrideModelTest {

    @Test fun historyCoverPrefersPosterOverride() {
        val info = VodInfo().apply {
            id = "42"
            name = "测试剧集"
            pic = "https://example.invalid/original.jpg"
            sourceKey = "src"
        }
        val plain = HistoryItem("api", info, 0, null)
        assertEquals("https://example.invalid/original.jpg", plain.coverPic)
        assertFalse(plain.hasCustomPoster)

        val overridden = HistoryItem("api", info, 0, null, "file:///tmp/custom.jpg")
        assertEquals("file:///tmp/custom.jpg", overridden.coverPic)
        assertTrue(overridden.hasCustomPoster)
    }

    @Test fun posterImageValueAcceptsOnlyImageUrlsOrDataUris() {
        assertTrue(PosterOverrideStore.isSupportedImageValue("https://example.com/a.jpg"))
        assertTrue(PosterOverrideStore.isSupportedImageValue("data:image/png;base64,AAAA"))
        assertFalse(PosterOverrideStore.isSupportedImageValue("ftp://example.com/a.jpg"))
        assertFalse(PosterOverrideStore.isSupportedImageValue(""))
    }
}
