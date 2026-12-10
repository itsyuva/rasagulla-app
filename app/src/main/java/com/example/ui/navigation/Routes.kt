package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object MoviesRoute

@Serializable
data object SearchRoute

@Serializable
data object LibraryRoute

@Serializable
data class ShowDetailRoute(val showId: String)

@Serializable
data class PlayerRoute(
    val title: String,
    val episodeUrl: String,
    val showTitle: String,
    val thumbnailUrl: String = "",
    val resumePositionMs: Long = 0L,
    val isLive: Boolean = false
)
