package com.edubook.edubook_backend.controller;

import com.edubook.edubook_backend.dto.response.ApiResponse;
import com.edubook.edubook_backend.dto.response.BookResponse;
import com.edubook.edubook_backend.model.Book;
import com.edubook.edubook_backend.model.User;
import com.edubook.edubook_backend.exception.EduBookException;
import com.edubook.edubook_backend.repository.BookRepository;
import com.edubook.edubook_backend.repository.UserRepository;
import com.edubook.edubook_backend.service.DownloadService;
import com.edubook.edubook_backend.service.GoogleDriveService;
import com.edubook.edubook_backend.service.GoogleDriveService.DriveFileMetadata;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class DownloadController {

    private static final int BUFFER_SIZE = 8 * 1024; // 8 KB

    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final GoogleDriveService driveService;
    private final DownloadService downloadService;

    // -----------------------------------------------------------------------
    // PDF streaming endpoint
    // -----------------------------------------------------------------------

    /**
     * Streams a PDF from Google Drive directly to the Android client.
     * Never buffers the entire file in memory — uses an 8 KB copy loop.
     */
    @GetMapping("/api/books/{id}/download")
    public void downloadBook(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletResponse response) throws IOException {

        // 1. Resolve caller
        User user = resolveUser(userDetails);

        // 2. Resolve book
        Book book = bookRepository.findByIdAndIsActiveTrue(id)
                .orElseThrow(() -> EduBookException.notFound("Book not found"));

        // 3. Fetch metadata first (fast — uses ?fields=id,name,size,mimeType)
        DriveFileMetadata meta;
        try {
            meta = driveService.getFileMetadata(book.getDriveFileId());
        } catch (IOException e) {
            log.error("Drive metadata fetch failed for fileId={}: {}", book.getDriveFileId(), e.getMessage());
            sendJsonError(response, HttpStatus.NOT_FOUND, "Book file not found in storage");
            return;
        }

        // 4. Set response headers before streaming begins
        String safeFilename = sanitizeFilename(meta.name() != null ? meta.name() : book.getTitle());
        response.setContentType(MediaType.APPLICATION_PDF_VALUE);
        response.setHeader("Content-Disposition", "attachment; filename=\"" + safeFilename + "\"");
        if (meta.sizeBytes() > 0) {
            response.setContentLengthLong(meta.sizeBytes());
        }
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");

        // 5. Stream PDF bytes in 8 KB chunks — zero heap buffering of the full file
        try (InputStream in = driveService.downloadFile(book.getDriveFileId());
             OutputStream out = response.getOutputStream()) {

            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            long totalBytes = 0;

            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }
            out.flush();

            // 6. Record successful download (upsert — safe to call multiple times)
            downloadService.recordDownload(user.getId(), book.getId(), totalBytes);
            log.info("Streamed {} bytes for bookId={} to userId={}", totalBytes, id, user.getId());

        } catch (IOException e) {
            // Headers not yet committed fully — try to record failure
            log.error("Streaming failed for bookId={}: {}", id, e.getMessage());
            downloadService.recordFailedDownload(user.getId(), book.getId());

            if (!response.isCommitted()) {
                sendJsonError(response, HttpStatus.SERVICE_UNAVAILABLE, "Storage unavailable. Please try again later.");
            }
        }
    }

    // -----------------------------------------------------------------------
    // Download management endpoints
    // -----------------------------------------------------------------------

    @GetMapping("/api/downloads")
    public ResponseEntity<ApiResponse<List<BookResponse>>> getUserDownloads(
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = resolveUser(userDetails);
        List<BookResponse> books = downloadService.getUserDownloads(user.getId());
        return ResponseEntity.ok(ApiResponse.success("Downloads retrieved", books));
    }

    @DeleteMapping("/api/downloads/{bookId}")
    public ResponseEntity<ApiResponse<Void>> removeDownload(
            @PathVariable Long bookId,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = resolveUser(userDetails);
        downloadService.deleteDownload(user.getId(), bookId);
        return ResponseEntity.ok(ApiResponse.success("Download record removed"));
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private User resolveUser(UserDetails userDetails) {
        if (userDetails == null) throw EduBookException.unauthorized("Authentication required");
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> EduBookException.unauthorized("User not found"));
    }

    /** Strip characters that are illegal in HTTP header values / filenames. */
    private String sanitizeFilename(String name) {
        String safe = name.replaceAll("[^\\w\\s.\\-()]", "_");
        return safe.endsWith(".pdf") ? safe : safe + ".pdf";
    }

    /**
     * Write a JSON error body when the response has not been committed yet.
     * Used inside the void streaming method where we can't return ResponseEntity.
     */
    private void sendJsonError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        if (response.isCommitted()) return;
        response.reset();
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"success\":false,\"message\":\"" + message + "\",\"data\":null}");
        response.getWriter().flush();
    }
}
