package com.github.tvbox.osc.mobile

import com.github.tvbox.osc.bean.SourceBean
import com.github.tvbox.osc.mobile.reading.data.site.SpecialKind
import com.github.tvbox.osc.mobile.reading.data.site.SpecialSources
import org.junit.Assert.*
import org.junit.Test

class SpecialSourcesTest {
    private fun site(label: String) = SourceBean().apply {
        name = label
        key = label
        api = "https://example.org/api/site"
    }

    @Test fun missingSourcesHideSpecialTabsOnly() {
        for (key in listOf("shortDrama", "ext:novel.main", "ext:comic.main", "ext:audio.main")) {
            assertFalse(SpecialSources.hasSource(key, emptyMap()))
        }
        for (key in listOf("home", "settings", "ext:demo.main")) {
            assertTrue(SpecialSources.hasSource(key, emptyMap()))
        }
    }

    @Test fun manualMembershipIsIndependentAndRequiresCurrentSource() {
        val site = site("A")
        for (kind in listOf(SpecialKind.Novel, SpecialKind.Comic, SpecialKind.Audio)) {
            val members = kind.selected(listOf(site), setOf("A"))
            val catalog = mapOf(kind to members)
            for (other in SpecialKind.entries) {
                assertEquals(kind == other, SpecialSources.hasSource(other.tabKey, catalog))
            }
            assertTrue(kind.selected(listOf(site), emptySet()).isEmpty())
            assertTrue(kind.selected(listOf(site("B")), setOf("A")).isEmpty())
        }
    }

    @Test fun automaticSourcesRemainAfterReset() {
        val sites = listOf(site("甲[书]"), site("乙[畫]"), site("丙[听]"), site("动画[漫]"),
            site("丁").apply { genre = "Novel" }, site("戊").apply { category = "听书" })
        assertEquals(listOf("甲[书]", "丁"), SpecialKind.Novel.selected(sites, emptySet()).map { it.key })
        assertEquals(listOf("乙[畫]"), SpecialKind.Comic.selected(sites, emptySet()).map { it.key })
        assertEquals(listOf("丙[听]", "戊"), SpecialKind.Audio.selected(sites, emptySet()).map { it.key })
    }

    @Test fun unusableEntriesDoNotActivateNavigation() {
        val sites = listOf(site("A[书]").apply { hide = 1 }, site("B[书]").apply { api = "csp_Local" },
            site("C[书]").apply { api = "https://example.org/cat/site.js?mode=1" },
            site("D[书]").apply { api = "" })
        assertTrue(SpecialKind.Novel.selected(sites, sites.map { it.key }.toSet()).isEmpty())
    }
}
