package com.example

import com.example.repository.RasagullaRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalExtractorAndScraperUnitTest {

    private val repo = RasagullaRepository()

    @Test
    fun unpackAllPackerBlocksHandlesLargeTamilgunPayloadWithoutStackOverflow() {
        val padding = "var x=\\'" + "a".repeat(12000) + "\\';"
        val packed = "eval(function(p,a,c,k,e,d){e=function(c){return c};return p}('${padding}0(\"https://cdn.example.com/hls2/01/master.m3u8?t=123\");',10,1,'play'.split('|'),0,{}))"
        val unpacked = repo.universalExtractor.unpackAllPackerBlocks(packed)
        assertTrue("Expected unpacked payload to contain play() and m3u8 URL", unpacked.contains("play(\"https://cdn.example.com/hls2/01/master.m3u8?t=123\")"))
    }

    @Test
    fun builtInShowSourceUrlsHaveNoBrokenSinglePostRedirectsOrWrongCategories() {
        val shows = repo.getCatalogShows().filter { !it.isLive }
        val bb = shows.first { it.id == "bigg_boss_tamil" }
        assertTrue(
            "Bigg Boss backup should point to arivumani category bigg-boss-tamil-season-10",
            bb.sourceUrls["backup"]?.contains("arivumani.net/category/bigg-boss-tamil-season-10") == true
        )
        val ss = shows.first { it.id == "super_singer_s12" }
        assertFalse(
            "Super Singer S12 must not use broken /super-singer/ single-post redirect",
            ss.sourceUrls["tamildhool"]?.endsWith("/super-singer/") == true
        )
        val ssJr = ss.seasons.first { it.id == "ss_j11" }
        assertTrue(
            "Super Singer Junior S11 must have tamildhool, tamilsiragu, and backup URLs",
            ssJr.sourceUrls.containsKey("tamildhool") &&
                ssJr.sourceUrls.containsKey("tamilsiragu") &&
                ssJr.sourceUrls.containsKey("backup")
        )
    }
}
