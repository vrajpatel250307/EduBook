package com.edubook.edubook_backend.service;

import com.edubook.edubook_backend.dto.request.ProgressRequest;
import com.edubook.edubook_backend.dto.response.ProgressResponse;
import com.edubook.edubook_backend.model.Book;
import com.edubook.edubook_backend.model.ReadingProgress;
import com.edubook.edubook_backend.model.User;
import com.edubook.edubook_backend.exception.EduBookException;
import com.edubook.edubook_backend.repository.BookRepository;
import com.edubook.edubook_backend.repository.ReadingProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProgressService {

    private final ReadingProgressRepository progressRepository;
    private final BookRepository bookRepository;

    @Transactional(readOnly = true)
    public List<ProgressResponse> getContinueReading(Long userId) {
        return progressRepository.findContinueReading(userId).stream()
                .map(ProgressResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProgressResponse getProgress(Long userId, Long bookId) {
        assertBookExists(bookId);
        ReadingProgress rp = progressRepository.findByUserIdAndBookId(userId, bookId)
                .orElseThrow(() -> EduBookException.notFound("No reading progress found for this book"));
        return ProgressResponse.from(rp);
    }

    @Transactional
    public ProgressResponse upsertProgress(Long userId, Long bookId, ProgressRequest request) {
        Book book = assertBookExists(bookId);

        if (request.getCurrentPage() > request.getTotalPages()) {
            throw EduBookException.badRequest("currentPage cannot exceed totalPages");
        }

        ReadingProgress rp = progressRepository
                .findByUserIdAndBookId(userId, bookId)
                .orElseGet(() -> {
                    ReadingProgress fresh = new ReadingProgress();
                    fresh.setUser(userRef(userId));
                    fresh.setBook(book);
                    return fresh;
                });

        rp.setCurrentPage(request.getCurrentPage());

        double pct = (request.getTotalPages() > 0)
                ? Math.round((request.getCurrentPage() * 1000.0 / request.getTotalPages())) / 10.0
                : 0.0;
        rp.setProgressPercent(pct);

        // Keep book's pageCount in sync if the client sent a more accurate value
        if (book.getPageCount() == null || !book.getPageCount().equals(request.getTotalPages())) {
            book.setPageCount(request.getTotalPages());
            bookRepository.save(book);
        }

        return ProgressResponse.from(progressRepository.save(rp));
    }

    @Transactional
    public void resetProgress(Long userId, Long bookId) {
        assertBookExists(bookId);
        progressRepository.deleteByUserIdAndBookId(userId, bookId);
    }

    // -----------------------------------------------------------------------

    private Book assertBookExists(Long bookId) {
        return bookRepository.findByIdAndIsActiveTrue(bookId)
                .orElseThrow(() -> EduBookException.notFound("Book not found"));
    }

    /** Proxy reference — avoids a SELECT when we only need the FK */
    private User userRef(Long userId) {
        User u = new User();
        u.setId(userId);
        return u;
    }
}
