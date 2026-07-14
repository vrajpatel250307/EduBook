package com.vraj.edubook.util

import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Builds a direct-download URL for a publicly shared Google Drive file.
 *
 * Uses the newer `drive.usercontent.google.com` endpoint with `confirm=t`, which
 * bypasses the virus-scan/large-file warning page that Drive shows for files > ~25 MB.
 *
 * REQUIREMENTS:
 *   - The file must be shared as "Anyone with the link" (Viewer) in Google Drive.
 *   - The driveFileId is the alphanumeric ID from the Drive share URL:
 *       https://drive.google.com/file/d/{driveFileId}/view
 *
 * SIZE / LARGE-FILE CAVEAT:
 *   Google Drive does not stream partial content (no Range header support on this
 *   endpoint), so the entire PDF must be downloaded before the viewer can open it.
 *   For files much larger than ~50 MB, consider migrating to Firebase Storage, which
 *   supports resumable uploads/downloads and partial range requests.
 *   If Google ever changes the download flow again, check:
 *     https://stackoverflow.com/q/25010369
 */
fun driveDownloadUrl(driveFileId: String): String =
    "https://drive.usercontent.google.com/download?id=$driveFileId&export=download&authuser=0&confirm=t"

/**
 * Opens an [HttpURLConnection] to [url], following up to [maxRedirects] redirects
 * manually (needed because Java's built-in redirect-follower does not carry cookies
 * across http→https hops, which breaks the Drive confirmation flow).
 *
 * Returns the connected connection; caller is responsible for disconnecting.
 * Throws [IllegalStateException] if a non-2xx response is received or if the
 * response content-type is HTML (indicating Drive returned an error page instead
 * of the file — usually means the file is not publicly shared).
 */
fun openDriveConnection(url: String, maxRedirects: Int = 5): HttpURLConnection {
    var currentUrl = url
    var redirectsLeft = maxRedirects

    while (true) {
        val conn = URL(currentUrl).openConnection() as HttpURLConnection
        conn.instanceFollowRedirects = false   // we follow manually to preserve cookies
        conn.setRequestProperty("User-Agent", "Mozilla/5.0")
        conn.connect()

        val code = conn.responseCode
        if (code in 300..399 && redirectsLeft > 0) {
            val location = conn.getHeaderField("Location")
                ?: throw IllegalStateException("Redirect with no Location header from $currentUrl")
            conn.disconnect()
            currentUrl = location
            redirectsLeft--
            continue
        }

        if (code !in 200..299) {
            conn.disconnect()
            throw IllegalStateException("HTTP $code from $currentUrl")
        }

        val contentType = conn.contentType ?: ""
        if (contentType.startsWith("text/html")) {
            conn.disconnect()
            throw IllegalStateException(
                "Drive returned an HTML page instead of a file. " +
                "Ensure the file is shared as 'Anyone with the link'."
            )
        }

        return conn
    }
}
