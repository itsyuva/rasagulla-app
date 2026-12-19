package com.example.repository

import com.example.model.CustomLibraryShow
import com.example.model.EpisodePageResult
import com.example.model.MovieCategory
import com.example.model.OtaReleaseInfo
import com.example.model.Show
import com.example.model.ShowSeason
import com.example.model.StreamExtractionStage
import com.example.model.StreamSource
import com.example.model.TmdbArtwork
import com.example.model.TvSourceProvider
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Facade delegating catalog scraping, stream resolution, movies, OTA updates, and TMDB artwork
 * lookup to focused repository collaborators.
 */
class RasagullaRepository {

    companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val universalExtractor: UniversalExtractor = UniversalExtractor(httpClient)

    private val htmlFetcher = HtmlFetcher(httpClient, USER_AGENT)
    private val episodeScraper = EpisodeScraper(htmlFetcher)
    private val streamResolver = StreamResolver(universalExtractor, htmlFetcher, episodeScraper, ::getCatalogShows)
    private val movieRepository = MovieRepository(htmlFetcher, episodeScraper)
    private val otaRepository = OtaRepository(httpClient)
    private val tmdbRepository = TmdbRepository(httpClient)

    fun getCatalogShows(): List<Show> = CatalogSeedData.builtInShows(USER_AGENT)

    fun getShowById(id: String): Show? = getCatalogShows().firstOrNull { it.id == id }

    fun clearHtmlCache() = htmlFetcher.clearCache()

    suspend fun fetchEpisodesPage(
        show: Show,
        season: ShowSeason? = null,
        explicitPageUrl: String? = null,
        forceRefresh: Boolean = false,
        preferredProvider: TvSourceProvider = TvSourceProvider.TAMILDHOOL
    ): EpisodePageResult = episodeScraper.fetchEpisodesPage(show, season, explicitPageUrl, forceRefresh, preferredProvider)

    suspend fun resolveStreamsForProvider(
        showTitle: String,
        episodeTitle: String,
        provider: TvSourceProvider,
        excludedCanonicalKeys: Set<String> = emptySet(),
        excludedHosts: Set<String> = emptySet()
    ): List<StreamSource> = streamResolver.resolveStreamsForProvider(
        showTitle = showTitle,
        episodeTitle = episodeTitle,
        provider = provider,
        excludedCanonicalKeys = excludedCanonicalKeys,
        excludedHosts = excludedHosts
    )

    suspend fun resolveStreams(
        pageUrl: String,
        episodeTitle: String = "",
        presetStreams: List<StreamSource> = emptyList(),
        onStage: ((StreamExtractionStage) -> Unit)? = null
    ): List<StreamSource> = streamResolver.resolveStreams(pageUrl, episodeTitle, presetStreams, onStage)

    suspend fun extractUniversalLink(
        rawUrl: String,
        fallbackIndex: Int = 1,
        onPhase: ((String) -> Unit)? = null
    ): UniversalExtractor.UniversalLibraryExtraction = universalExtractor.extractLibraryItem(
        rawUrl = rawUrl,
        fallbackIndex = fallbackIndex,
        scrapeMultiEpisodePage = { doc, pageTitle, defaultChannel, ogImage ->
            val detectedChan = episodeScraper.detectChannel(rawUrl, pageTitle).takeIf { it != "Tamil TV" } ?: defaultChannel
            val eps = episodeScraper.parseEpisodesFromDocument(doc, pageTitle, detectedChan, ogImage)
            eps to episodeScraper.extractNextPageUrl(doc, rawUrl)
        },
        onPhase = onPhase
    )

    suspend fun extractCustomShow(
        rawUrl: String,
        onPhase: ((String) -> Unit)? = null
    ): CustomLibraryShow = extractUniversalLink(rawUrl, 1, onPhase).show

    suspend fun fetchMovies(category: MovieCategory, forceRefresh: Boolean = false): List<Show> =
        movieRepository.fetchMovies(category, forceRefresh)

    suspend fun checkGithubLatestRelease(repoInput: String): OtaReleaseInfo =
        otaRepository.checkGithubLatestRelease(repoInput)

    suspend fun downloadApkWithProgress(
        apkUrl: String,
        destination: File,
        onProgress: (Int) -> Unit
    ): File = otaRepository.downloadApkWithProgress(apkUrl, destination, onProgress)

    fun normalizeTmdbShowName(raw: String): String = tmdbRepository.normalizeShowName(raw)

    fun tmdbCacheKey(raw: String): String = tmdbRepository.cacheKey(raw)

    fun resolveTmdbQueryAlias(showTitle: String): String = tmdbRepository.resolveQueryAlias(showTitle)

    suspend fun lookupTmdbArtwork(showTitle: String, userTokenOrKey: String): TmdbArtwork? =
        tmdbRepository.lookupArtwork(showTitle, userTokenOrKey)

    suspend fun testTmdbConnection(userTokenOrKey: String): Pair<Boolean, String> =
        tmdbRepository.testConnection(userTokenOrKey)

    fun isEpisodeFromToday(dateLabel: String): Boolean = episodeScraper.isEpisodeFromToday(dateLabel)
}
