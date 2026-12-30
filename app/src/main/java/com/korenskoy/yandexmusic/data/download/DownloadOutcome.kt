package com.korenskoy.yandexmusic.data.download

/** What a finished «Скачать всё» tells the listener: downloaded, those that cannot be, or that the rest had no room. Pure. */
data class DownloadOutcome(val done: Int, val failed: Int, val noRoom: Boolean = false) {
    companion object {
        /** Again later only for want of a network: the tracks that failed on a connection cannot be had now. */
        fun shouldRetry(failed: Int, online: Boolean): Boolean = failed > 0 && !online
    }
}
