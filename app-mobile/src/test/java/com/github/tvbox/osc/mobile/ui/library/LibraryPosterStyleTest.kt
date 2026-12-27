package com.github.tvbox.osc.mobile.ui.library

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryPosterStyleTest {

    @Test fun cleansPanSearchFileNames() {
        assertEquals(
            "Spider-Man No Way Home 2",
            libraryDisplayTitle("[26.68GB] Spider-Man.No.Way.Home.2 ..."),
        )
        assertEquals(
            "Spider-Man No Way Home 2 2021",
            libraryDisplayTitle("[26.68GB] Spider-Man.No.Way.Home.2.2021.1080p.WEB-DL.H264.AAC.mp4"),
        )
    }

    @Test fun leavesNormalTitlesUntouched() {
        assertEquals("庆余年 第二季", libraryDisplayTitle("庆余年 第二季"))
        assertEquals("三体", libraryDisplayTitle("三体"))
        assertEquals("", libraryDisplayTitle(null))
    }

    @Test fun monogramUsesChinesePrefixOrWordInitials() {
        assertEquals("庆余", libraryPosterMonogram("庆余年 第二季"))
        assertEquals("SM", libraryPosterMonogram("Spider-Man No Way Home 2"))
        assertEquals("?", libraryPosterMonogram("  "))
    }
}
