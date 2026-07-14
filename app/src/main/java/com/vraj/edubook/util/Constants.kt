package com.vraj.edubook.util

import com.vraj.edubook.BuildConfig

object Constants {

    // ── Network ───────────────────────────────────────────────────────────────

    /** Android emulator host — maps to the host machine's localhost. */
    private const val BASE_URL_DEBUG   = "http://10.0.2.2:8080/"

    /** 
     * PRODUCTION URL: Replace this with your deployed backend URL.
     * Example: "https://edubook-api.onrender.com/"
     */
    private const val BASE_URL_RELEASE = "https://YOUR-APP-NAME.onrender.com/"

    val BASE_URL: String get() = if (BuildConfig.DEBUG) BASE_URL_DEBUG else BASE_URL_RELEASE

    const val CONNECT_TIMEOUT_S = 30L
    const val READ_TIMEOUT_S    = 30L
    const val WRITE_TIMEOUT_S   = 30L

    // ── Downloads ─────────────────────────────────────────────────────────────

    /** Maximum WorkManager retry attempts before marking a download as failed. */
    const val DOWNLOAD_MAX_RETRIES = 3

    /** Minimum bytes for a downloaded PDF to be considered valid (rejects corrupt/empty files). */
    const val DOWNLOAD_MIN_VALID_BYTES = 1024L

    // ── AI assistant ──────────────────────────────────────────────────────────

    /** Server-side daily question limit per user. */
    const val AI_DAILY_LIMIT = 30

    /** Displayed hourly rate limit in the UI (informational only). */
    const val AI_RATE_DISPLAY_PER_HOUR = 20

    // ── Debounce ──────────────────────────────────────────────────────────────

    /** Delay before firing a search query after the user stops typing (ms). */
    const val SEARCH_DEBOUNCE_MS = 300L

    /** Delay before persisting reading progress after a page turn (ms). */
    const val PROGRESS_DEBOUNCE_MS = 2000L

    // ── PDF viewer ────────────────────────────────────────────────────────────

    /** How many rendered pages AndroidPdfViewer keeps in memory at once. */
    const val PDF_CACHE_SIZE = 5

    // ── Pagination ────────────────────────────────────────────────────────────

    const val PAGE_SIZE_DEFAULT = 20
}
