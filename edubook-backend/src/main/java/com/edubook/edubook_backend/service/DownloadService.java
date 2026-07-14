package com.edubook.edubook_backend.service;

import com.edubook.edubook_backend.dto.response.BookResponse;
import com.edubook.edubook_backend.model.Book;
import com.edubook.edubook_backend.model.Download;
import com.edubook.edubook_backend.model.User;
import com.edubook.edubook_backend.exception.EduBookException;
import com.edubook.edubook_backend.repository.BookRepository;
import com.edubook.edubook_backend.repository.DownloadRepository;
import com.edubook.edubook_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DownloadService {

    private final DownloadRepository downloadRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    @Transactional
    public void recordDownload(Long userId, Long bookId, long fileSizeBytes) {
        User user = userRepository.getReferenceById(userId);
        Book book = bookRepository.getReferenceById(bookId);

        Download download = downloadRepository
                .findByUserIdAndBookId(userId, bookId)
                .orElseGet(() -> {
                    Download d = new Download();
                    d.setUser(user);
                    d.setBook(book);
                    return d;
                });

        download.setStatus("completed");
        download.setFileSizeBytes(fileSizeBytes);
        downloadRepository.save(download);

        // Increment book download counter atomically
        bookRepository.findById(bookId).ifPresent(b -> {
            b.setDownloadCount(b.getDownloadCount() + 1);
            bookRepository.save(b);
        });
    }

    @Transactional
    public void recordFailedDownload(Long userId, Long bookId) {
        User user = userRepository.getReferenceById(userId);
        Book book = bookRepository.getReferenceById(bookId);

        downloadRepository.findByUserIdAndBookId(userId, bookId).ifPresentOrElse(
                d -> {
                    if (!"completed".equals(d.getStatus())) {
                        d.setStatus("failed");
                        downloadRepository.save(d);
                    }
                },
                () -> {
                    Download d = new Download();
                    d.setUser(user);
                    d.setBook(book);
                    d.setStatus("failed");
                    downloadRepository.save(d);
                }
        );
    }

    @Transactional(readOnly = true)
    public List<BookResponse> getUserDownloads(Long userId) {
        return downloadRepository.findByUserId(userId).stream()
                .filter(d -> "completed".equals(d.getStatus()))
                .map(d -> BookResponse.from(d.getBook(), true))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public boolean isDownloaded(Long userId, Long bookId) {
        return downloadRepository.findByUserIdAndBookId(userId, bookId)
                .map(d -> "completed".equals(d.getStatus()))
                .orElse(false);
    }

    @Transactional
    public void deleteDownload(Long userId, Long bookId) {
        Download download = downloadRepository.findByUserIdAndBookId(userId, bookId)
                .orElseThrow(() -> EduBookException.notFound("Download record not found"));
        downloadRepository.delete(download);
    }
}
