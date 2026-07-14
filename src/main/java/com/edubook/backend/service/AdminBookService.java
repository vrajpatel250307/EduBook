package com.edubook.backend.service;

import com.edubook.backend.entity.Book;
import com.edubook.backend.exception.EduBookException;
import com.edubook.backend.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AdminBookService {

    private final BookRepository bookRepository;

    /** All books including inactive — for admin list view. */
    public Page<Book> listAllBooks(int page, int size) {
        return bookRepository.findAll(
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
    }

    public Book getBookById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> EduBookException.notFound("Book not found"));
    }

    @Transactional
    public Book createBook(AdminBookForm form) {
        validate(form);
        Book book = new Book();
        apply(form, book);
        return bookRepository.save(book);
    }

    @Transactional
    public Book updateBook(Long id, AdminBookForm form) {
        validate(form);
        Book book = getBookById(id);
        apply(form, book);
        return bookRepository.save(book);
    }

    @Transactional
    public void deactivateBook(Long id) {
        Book book = getBookById(id);
        book.setActive(false);
        bookRepository.save(book);
    }

    @Transactional
    public void activateBook(Long id) {
        Book book = getBookById(id);
        book.setActive(true);
        bookRepository.save(book);
    }

    /** Permanently removes the book row from the database. */
    @Transactional
    public void hardDeleteBook(Long id) {
        Book book = getBookById(id);
        bookRepository.delete(book);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private void apply(AdminBookForm form, Book book) {
        book.setTitle(form.getTitle().trim());
        book.setAuthor(StringUtils.hasText(form.getAuthor()) ? form.getAuthor().trim() : null);
        book.setCategory(form.getCategory().toLowerCase().trim());
        book.setSubcategory(StringUtils.hasText(form.getSubcategory()) ? form.getSubcategory().trim() : null);
        book.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null);
        book.setDriveFileId(form.getDriveFileId().trim());
        book.setCoverImageUrl(StringUtils.hasText(form.getCoverImageUrl()) ? form.getCoverImageUrl().trim() : null);
        book.setFileSizeMb(form.getFileSizeMb());
        book.setPageCount(form.getPageCount());
        book.setLanguage(StringUtils.hasText(form.getLanguage()) ? form.getLanguage().trim() : "en");
        book.setAccessLevel(StringUtils.hasText(form.getAccessLevel()) ? form.getAccessLevel().trim() : "free");
    }

    private void validate(AdminBookForm form) {
        if (!StringUtils.hasText(form.getTitle()))
            throw EduBookException.badRequest("Title is required");
        if (!StringUtils.hasText(form.getCategory()))
            throw EduBookException.badRequest("Category is required");
        if (!StringUtils.hasText(form.getDriveFileId()))
            throw EduBookException.badRequest("Google Drive File ID is required");
        String cat = form.getCategory().toLowerCase().trim();
        if (!cat.equals("medical") && !cat.equals("engineering"))
            throw EduBookException.badRequest("Category must be 'medical' or 'engineering'");
    }

    // ── Form object (used only by admin web panel) ────────────────────────────

    @lombok.Data
    public static class AdminBookForm {
        private String title;
        private String author;
        private String category;
        private String subcategory;
        private String description;
        private String driveFileId;
        private String coverImageUrl;
        private Double fileSizeMb;
        private Integer pageCount;
        private String language = "en";
        private String accessLevel = "free";
    }
}
