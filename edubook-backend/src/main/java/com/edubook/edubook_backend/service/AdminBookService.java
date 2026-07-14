package com.edubook.edubook_backend.service;

import com.edubook.edubook_backend.dto.request.AdminBookForm;
import com.edubook.edubook_backend.model.Book;
import com.edubook.edubook_backend.exception.EduBookException;
import com.edubook.edubook_backend.repository.BookRepository;
import com.google.cloud.firestore.Firestore;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Service
public class AdminBookService {

    private final BookRepository bookRepository;
    private final GoogleDriveService googleDriveService;
    private final Firestore firestore;

    public AdminBookService(BookRepository bookRepository, 
                            GoogleDriveService googleDriveService,
                            Firestore firestore) {
        this.bookRepository = bookRepository;
        this.googleDriveService = googleDriveService;
        this.firestore = firestore;
    }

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
        
        String driveFileId = form.getDriveFileId();
        if (form.getPdfFile() != null && !form.getPdfFile().isEmpty()) {
            driveFileId = uploadPdf(form.getPdfFile(), form.getTitle());
        }

        Book book = new Book();
        apply(form, book);
        book.setDriveFileId(driveFileId);
        Book saved = bookRepository.save(book);
        
        syncToFirestore(saved);
        
        return saved;
    }

    @Transactional
    public Book updateBook(Long id, AdminBookForm form) {
        validate(form);
        Book book = getBookById(id);
        
        String driveFileId = form.getDriveFileId();
        if (form.getPdfFile() != null && !form.getPdfFile().isEmpty()) {
            driveFileId = uploadPdf(form.getPdfFile(), form.getTitle());
        }

        apply(form, book);
        if (driveFileId != null) {
            book.setDriveFileId(driveFileId);
        }
        Book saved = bookRepository.save(book);
        
        syncToFirestore(saved);
        
        return saved;
    }

    private void syncToFirestore(Book book) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("id", book.getId().toString());
            data.put("title", book.getTitle());
            data.put("author", book.getAuthor());
            data.put("category", book.getCategory());
            data.put("subcategory", book.getSubcategory());
            data.put("description", book.getDescription());
            data.put("driveFileId", book.getDriveFileId());
            data.put("coverUrl", book.getCoverImageUrl());
            data.put("fileSizeMb", book.getFileSizeMb());
            data.put("pageCount", book.getPageCount());
            data.put("language", book.getLanguage());
            data.put("accessLevel", book.getAccessLevel());
            data.put("downloadCount", book.getDownloadCount());
            data.put("isActive", book.isActive());
            data.put("addedAt", com.google.firebase.Timestamp.now());

            firestore.collection("books").document(book.getId().toString()).set(data).get();
        } catch (Exception e) {
            // Log but don't fail the primary transaction
            System.err.println("Failed to sync book to Firestore: " + e.getMessage());
        }
    }

    private String uploadPdf(MultipartFile file, String title) {
        try {
            return googleDriveService.uploadFile(
                    title + ".pdf",
                    "application/pdf",
                    file.getInputStream()
            );
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload PDF: " + e.getMessage(), e);
        }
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
        if (StringUtils.hasText(form.getDriveFileId())) {
            book.setDriveFileId(form.getDriveFileId().trim());
        }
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
        
        boolean hasFile = form.getPdfFile() != null && !form.getPdfFile().isEmpty();
        if (!StringUtils.hasText(form.getDriveFileId()) && !hasFile) {
            throw EduBookException.badRequest("Either Google Drive File ID or a PDF file upload is required");
        }

        String cat = form.getCategory().toLowerCase().trim();
        if (!cat.equals("medical") && !cat.equals("engineering"))
            throw EduBookException.badRequest("Category must be 'medical' or 'engineering'");
    }
}
