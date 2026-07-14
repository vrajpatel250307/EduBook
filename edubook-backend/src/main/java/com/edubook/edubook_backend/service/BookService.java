package com.edubook.edubook_backend.service;

import com.edubook.edubook_backend.dto.request.BookRequest;
import com.edubook.edubook_backend.dto.response.BookResponse;
import com.edubook.edubook_backend.dto.response.PagedBooksResponse;
import com.edubook.edubook_backend.model.Book;
import com.edubook.edubook_backend.exception.EduBookException;
import com.edubook.edubook_backend.repository.BookRepository;
import com.edubook.edubook_backend.repository.DownloadRepository;
import com.edubook.edubook_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookService {

    private static final Set<String> VALID_CATEGORIES = Set.of("medical", "engineering");

    private final BookRepository bookRepository;
    private final DownloadRepository downloadRepository;
    private final UserRepository userRepository;

    public PagedBooksResponse getAllBooks(int page, int size, String callerEmail) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Book> bookPage = bookRepository.findByIsActiveTrue(pageable);
        Set<Long> downloadedIds = getDownloadedBookIds(callerEmail);
        Page<BookResponse> responsePage = bookPage.map(b ->
                BookResponse.from(b, downloadedIds.contains(b.getId())));
        return PagedBooksResponse.from(responsePage);
    }

    public BookResponse getBookById(Long id, String callerEmail) {
        Book book = bookRepository.findByIdAndIsActiveTrue(id)
                .orElseThrow(() -> EduBookException.notFound("Book not found"));
        boolean downloaded = isDownloaded(callerEmail, id);
        return BookResponse.from(book, downloaded);
    }

    public PagedBooksResponse searchBooks(String query, int page, int size, String callerEmail) {
        if (!StringUtils.hasText(query) || query.trim().length() < 2) {
            throw EduBookException.badRequest("Search query must be at least 2 characters");
        }
        PageRequest pageable = PageRequest.of(page, size, Sort.by("downloadCount").descending());
        Page<Book> bookPage = bookRepository.searchBooks(query.trim(), pageable);
        Set<Long> downloadedIds = getDownloadedBookIds(callerEmail);
        return PagedBooksResponse.from(bookPage.map(b ->
                BookResponse.from(b, downloadedIds.contains(b.getId()))));
    }

    public PagedBooksResponse getBooksByCategory(String category, int page, int size, String callerEmail) {
        if (!VALID_CATEGORIES.contains(category.toLowerCase())) {
            throw EduBookException.badRequest("Category must be 'medical' or 'engineering'");
        }
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Book> bookPage = bookRepository.findByCategoryIgnoreCaseAndIsActiveTrue(category, pageable);
        Set<Long> downloadedIds = getDownloadedBookIds(callerEmail);
        return PagedBooksResponse.from(bookPage.map(b ->
                BookResponse.from(b, downloadedIds.contains(b.getId()))));
    }

    public List<BookResponse> getFeaturedBooks(String callerEmail) {
        List<Book> books = bookRepository.findTop10ByIsActiveTrueOrderByDownloadCountDescCreatedAtDesc();
        Set<Long> downloadedIds = getDownloadedBookIds(callerEmail);
        return books.stream()
                .map(b -> BookResponse.from(b, downloadedIds.contains(b.getId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public BookResponse addBook(BookRequest request) {
        Book book = new Book();
        applyRequest(request, book);
        return BookResponse.from(bookRepository.save(book));
    }

    @Transactional
    public BookResponse updateBook(Long id, BookRequest request) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> EduBookException.notFound("Book not found"));
        applyRequest(request, book);
        return BookResponse.from(bookRepository.save(book));
    }

    @Transactional
    public void deleteBook(Long id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> EduBookException.notFound("Book not found"));
        book.setActive(false);
        bookRepository.save(book);
    }

    // --- helpers ---

    private void applyRequest(BookRequest req, Book book) {
        book.setTitle(req.getTitle().trim());
        book.setAuthor(req.getAuthor().trim());
        book.setCategory(req.getCategory().toLowerCase().trim());
        book.setSubcategory(req.getSubcategory() != null ? req.getSubcategory().trim() : null);
        book.setDescription(req.getDescription());
        book.setDriveFileId(req.getDriveFileId().trim());
        book.setCoverImageUrl(req.getCoverImageUrl());
        book.setPageCount(req.getPageCount());
        book.setFileSizeMb(req.getFileSizeMb());
        book.setLanguage(req.getLanguage() != null ? req.getLanguage() : "en");
        book.setAccessLevel(req.getAccessLevel() != null ? req.getAccessLevel() : "free");
    }

    private Set<Long> getDownloadedBookIds(String callerEmail) {
        if (callerEmail == null) return Set.of();
        return userRepository.findByEmail(callerEmail)
                .map(user -> downloadRepository.findBookIdsByUserId(user.getId()))
                .orElse(Set.of());
    }

    private boolean isDownloaded(String callerEmail, Long bookId) {
        if (callerEmail == null) return false;
        return userRepository.findByEmail(callerEmail)
                .map(user -> downloadRepository.findByUserIdAndBookId(user.getId(), bookId).isPresent())
                .orElse(false);
    }
}
