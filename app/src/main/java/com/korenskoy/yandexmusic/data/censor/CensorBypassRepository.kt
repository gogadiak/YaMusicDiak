package com.korenskoy.yandexmusic.data.censor

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * YaMusikDiak: the «original versions» feature is switched off for good. Upstream it downloaded an index, and then
 * tracks and lyrics, from a third-party GitHub repository (fcensor-data) every six hours. This build never makes those
 * requests: the class keeps its shape for its callers and answers «nothing» to every question.
 */
@Singleton
class CensorBypassRepository @Inject constructor() {

    /** Always off. */
    val enabled: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()

    /** No index, so no tracks. */
    val trackCount: StateFlow<Int> = MutableStateFlow(0).asStateFlow()

    /** Nothing to refresh. */
    @Suppress("FunctionOnlyReturningConstant")
    suspend fun refreshNow(): Boolean = false

    @Suppress("UNUSED_PARAMETER", "FunctionOnlyReturningConstant")
    fun audioUrlFor(trackId: String): String? = null

    /** 1.17.2 asks for every mirror of an original; there are none. */
    @Suppress("UNUSED_PARAMETER", "FunctionOnlyReturningConstant")
    fun resolveUrls(track: com.korenskoy.yandexmusic.data.dto.TrackDetailsDto): List<String> = emptyList()

    /** 1.17.2 asks for the next mirror of an original; there are none. */
    @Suppress("UNUSED_PARAMETER", "FunctionOnlyReturningConstant")
    fun nextPreferredFallbackUrl(track: com.korenskoy.yandexmusic.data.dto.TrackDetailsDto, triedUrls: Set<String>): String? = null

    @Suppress("UNUSED_PARAMETER", "FunctionOnlyReturningConstant")
    fun hasLyricsFor(trackId: String): Boolean = false

    @Suppress("UNUSED_PARAMETER", "FunctionOnlyReturningConstant")
    suspend fun fetchLyrics(trackId: String): String? = null

    companion object {
        /** No address is a bypass address any more. */
        @Suppress("UNUSED_PARAMETER", "FunctionOnlyReturningConstant")
        fun isBypassUrl(url: String): Boolean = false
    }
}
