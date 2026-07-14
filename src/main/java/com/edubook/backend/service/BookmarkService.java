package com.edubook.backend.service;

import com.edubook.backend.dto.request.BookmarkRequest;
import com.edubook.backend.dto.response.BookmarkResponse;
import com.edubook.backend.entity.Bookmark;
import com.edubook.backend.exception.EduBookException;
import com.edubook.backend.repository.BookRepository;
import com.edubook.backend.repository.BookmarkRepository;
import com.edubook.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<BookmarkResponse> getBookmarks(Long userId, Long bookId) {
        assertBookExists(bookId);
        return bookmarkRepository.findByUserIdAndBookId(userId, bookId).stream()
                .map(BookmarkResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public BookmarkResponse addBookmark(Long userId, Long bookId, BookmarkRequest request) {
        assertBookExists(bookId);

        // Upsert: if bookmark on that page already exists, update the label
        Bookmark bookmark = bookmarkRepository
                .findByUserIdAndBookIdAndPageNumber(userId, bookId, request.getPageNumber())
                .orElseGet(() -> {
                    Bookmark b = new Bookmark();
                    b.setUser(userRepository.getReferenceById(userId));
                    b.setBook(bookRepository.getReferenceById(bookId));
                    b.setPageNumber(request.getPageNumber());
                    return b;
                });

        bookmark.setLabel(request.getLabel());
        Bookmark saved = bookmarkRepository.save(bookmark);

        // Re-fetch with book JOIN to populate response fields
        return bookmarkRepository.findByUserIdAndBookId(userId, bookId).stream()
                .filter(bm -> bm.getId().equals(saved.getId()))
                .map(BookmarkResponse::from)
                .findFirst()
                .orElse(BookmarkResponse.from(saved));
    }

    @Transactional
    public void deleteBookmark(Long bookmarkId, Long userId) {
        if (!bookmarkRepository.existsByIdAndUserId(bookmarkId, userId)) {
            // Distinguish missing vs. unauthorised without leaking existence
            boolean exists = bookmarkRepository.existsById(bookmarkId);
            throw exists
                    ? EduBookException.forbidden("You don't have permission to delete this bookmark")
                    : EduBookException.notFound("Bookmark not found");
        }
        bookmarkRepository.deleteById(bookmarkId);
    }

    private void assertBookExists(Long bookId) {
        if (!bookRepository.findByIdAndIsActiveTrue(bookId).isPresent()) {
            throw EduBookException.notFound("Book not found");
        }
    }
}
