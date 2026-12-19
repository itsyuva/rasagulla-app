package com.example.viewmodel

import com.example.R
import com.example.model.ClusterNode

/**
 * Staggered 2-row ensemble formation definitions and deterministic left-to-right TV traversal order.
 */
internal object ClusterNodesSeed {

    val VISUAL_ENSEMBLE_ORDER: List<Int> = listOf(5, 0, 6, 1, 7, 2, 8, 3, 9, 4)

    fun buildNodes(): List<ClusterNode> = listOf(
        ClusterNode(
            index = 0,
            id = "node_saregama",
            title = "SaReGaMaPa Seniors",
            characterName = "Ilaiyaraaja",
            subtitle = "Soulful live Tamil musical battles",
            badge = "ZEE TAMIL",
            channel = "Zee Tamil",
            spriteResId = R.drawable.sprite_saregama,
            primaryGlowHex = 0xFFFFB300,
            secondaryGlowHex = 0xFFFF6F00,
            targetShowId = "saregamapa_seniors",
            stageRow = 0,
            stageCol = 0
        ),
        ClusterNode(
            index = 1,
            id = "node_tamilidol",
            title = "Tamil Idol",
            characterName = "A.R. Rahman",
            subtitle = "Sony Vizha next-gen music stage",
            badge = "SONY VIZHA",
            channel = "Sony Vizha",
            spriteResId = R.drawable.sprite_tamilidol,
            primaryGlowHex = 0xFFA855F7,
            secondaryGlowHex = 0xFF22D3EE,
            targetShowId = "tamil_idol",
            stageRow = 0,
            stageCol = 1
        ),
        ClusterNode(
            index = 2,
            id = "node_tamizha",
            title = "Tamizha Tamizha S3",
            characterName = "Suriya",
            subtitle = "Fearless debates & social voices",
            badge = "SEASON 3",
            channel = "Zee Tamil",
            spriteResId = R.drawable.sprite_tamizha,
            primaryGlowHex = 0xFF2979FF,
            secondaryGlowHex = 0xFFE3F2FD,
            targetShowId = "tamizha_tamizha_s3",
            stageRow = 0,
            stageCol = 2
        ),
        ClusterNode(
            index = 3,
            id = "node_supersinger",
            title = "Super Singer Season 12",
            characterName = "Anirudh Ravichander",
            subtitle = "Electric Tamil singing showdowns",
            badge = "SEASON 12",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_supersinger,
            primaryGlowHex = 0xFF00E5FF,
            secondaryGlowHex = 0xFFFF2E93,
            targetShowId = "super_singer_s12",
            stageRow = 0,
            stageCol = 3
        ),
        ClusterNode(
            index = 4,
            id = "node_neeyanaana",
            title = "Neeya Naana",
            characterName = "Kamal Haasan",
            subtitle = "Iconic weekly Tamil discourse",
            badge = "TALK SHOW",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_neeyanaana,
            primaryGlowHex = 0xFF448AFF,
            secondaryGlowHex = 0xFFE8F5FE,
            targetShowId = "neeya_naana",
            stageRow = 0,
            stageCol = 4
        ),
        ClusterNode(
            index = 5,
            id = "node_cwc",
            title = "Cooku with Comali",
            characterName = "Vadivelu",
            subtitle = "Non-stop comedy cooking chaos",
            badge = "SEASON 7",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_cwc,
            primaryGlowHex = 0xFFFF6D00,
            secondaryGlowHex = 0xFFFFEA00,
            targetShowId = "cooku_with_comali",
            stageRow = 1,
            stageCol = 0
        ),
        ClusterNode(
            index = 6,
            id = "node_secondlove",
            title = "Second Love",
            characterName = "Samantha",
            subtitle = "Vijay TV romance & heartfelt stories",
            badge = "VIJAY TV",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_secondlove,
            primaryGlowHex = 0xFFFF4D9E,
            secondaryGlowHex = 0xFFF5B7B1,
            targetShowId = "second_love",
            stageRow = 1,
            stageCol = 1
        ),
        ClusterNode(
            index = 7,
            id = "node_movies",
            title = "Movie Catalog",
            characterName = "Thalapathy Vijay",
            subtitle = "Latest Tamil blockbusters in 1080p HD",
            badge = "CINEMA HD",
            channel = "Tamil Cinema",
            spriteResId = R.drawable.sprite_movies,
            primaryGlowHex = 0xFFFFC107,
            secondaryGlowHex = 0xFF00E5FF,
            targetShowId = null,
            isMovieCatalog = true,
            stageRow = 1,
            stageCol = 2
        ),
        ClusterNode(
            index = 8,
            id = "node_biggboss",
            title = "Bigg Boss Tamil",
            characterName = "Vijay Sethupathi",
            subtitle = "Season 10 episodes & 24/7 live drama",
            badge = "VIJAY TV",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_biggboss,
            primaryGlowHex = 0xFFFF4500,
            secondaryGlowHex = 0xFFFFB020,
            targetShowId = "bigg_boss_tamil",
            stageRow = 1,
            stageCol = 3
        ),
        ClusterNode(
            index = 9,
            id = "node_rasagulla",
            title = "Rasagulla",
            characterName = "Rasagulla",
            subtitle = "Your Custom Library & extracted Tamil shows",
            badge = "CUSTOM LIBRARY",
            channel = "Custom Library",
            spriteResId = R.drawable.sprite_rasagulla,
            primaryGlowHex = 0xFF10B981,
            secondaryGlowHex = 0xFF38BDF8,
            targetShowId = null,
            isCustomLibraryNode = true,
            stageRow = 1,
            stageCol = 4
        )
    )
}
