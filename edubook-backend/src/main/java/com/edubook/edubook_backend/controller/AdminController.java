package com.edubook.edubook_backend.controller;

import com.edubook.edubook_backend.dto.request.AdminBookForm;
import com.edubook.edubook_backend.dto.response.ApiResponse;
import com.edubook.edubook_backend.model.Book;
import com.edubook.edubook_backend.service.AdminBookService;
import com.edubook.edubook_backend.service.GoogleDriveService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminBookService adminBookService;
    private final GoogleDriveService googleDriveService;

    // ── API Endpoint for Android App Admin Panel ──────────────────────────────

    /**
     * Called by the Android app to upload a PDF directly to Google Drive.
     * Returns the generated Drive File ID.
     */
    @PostMapping("/api/upload")
    @ResponseBody
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadPdfApi(
            @RequestParam("file") MultipartFile file) {
        try {
            String driveId = googleDriveService.uploadFile(
                    file.getOriginalFilename(),
                    "application/pdf",
                    file.getInputStream()
            );
            return ResponseEntity.ok(ApiResponse.success("Upload successful", Map.of("driveFileId", driveId)));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(ApiResponse.error("Upload failed: " + e.getMessage()));
        }
    }

    // ── Dashboard redirect ─────────────────────────────────────────────────────

    @GetMapping
    public String dashboard() {
        return "redirect:/admin/books";
    }

    // ── Login ──────────────────────────────────────────────────────────────────

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,
            Model model
    ) {
        if (error != null)  model.addAttribute("error",  "Invalid email or password.");
        if (logout != null) model.addAttribute("logout", "You have been logged out.");
        return "admin/login";
    }

    // ── Book list ──────────────────────────────────────────────────────────────

    @GetMapping("/books")
    public String listBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Model model
    ) {
        Page<Book> books = adminBookService.listAllBooks(page, size);
        model.addAttribute("books", books);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", books.getTotalPages());
        return "admin/books-list";
    }

    // ── Add book ───────────────────────────────────────────────────────────────

    @GetMapping("/books/add")
    public String addBookForm(Model model) {
        model.addAttribute("form", new AdminBookForm());
        model.addAttribute("editMode", false);
        return "admin/book-form";
    }

    @PostMapping("/books/add")
    public String addBook(
            @ModelAttribute("form") AdminBookForm form,
            RedirectAttributes redirect
    ) {
        try {
            Book saved = adminBookService.createBook(form);
            redirect.addFlashAttribute("success",
                    "Book \"" + saved.getTitle() + "\" added successfully! Book ID: " + saved.getId());
            return "redirect:/admin/books";
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
            redirect.addFlashAttribute("form", form);
            return "redirect:/admin/books/add";
        }
    }

    // ── Edit book ──────────────────────────────────────────────────────────────

    @GetMapping("/books/{id}/edit")
    public String editBookForm(@PathVariable Long id, Model model) {
        Book book = adminBookService.getBookById(id);
        AdminBookForm form = new AdminBookForm();
        form.setTitle(book.getTitle());
        form.setAuthor(book.getAuthor());
        form.setCategory(book.getCategory());
        form.setSubcategory(book.getSubcategory());
        form.setDescription(book.getDescription());
        form.setDriveFileId(book.getDriveFileId());
        form.setCoverImageUrl(book.getCoverImageUrl());
        form.setFileSizeMb(book.getFileSizeMb());
        form.setPageCount(book.getPageCount());
        form.setLanguage(book.getLanguage());
        form.setAccessLevel(book.getAccessLevel());

        model.addAttribute("form", form);
        model.addAttribute("bookId", id);
        model.addAttribute("editMode", true);
        return "admin/book-form";
    }

    @PostMapping("/books/{id}/edit")
    public String editBook(
            @PathVariable Long id,
            @ModelAttribute("form") AdminBookForm form,
            RedirectAttributes redirect
    ) {
        try {
            Book saved = adminBookService.updateBook(id, form);
            redirect.addFlashAttribute("success",
                    "Book \"" + saved.getTitle() + "\" updated successfully.");
            return "redirect:/admin/books";
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/books/" + id + "/edit";
        }
    }

    // ── Deactivate / Activate ──────────────────────────────────────────────────

    @PostMapping("/books/{id}/deactivate")
    public String deactivateBook(@PathVariable Long id, RedirectAttributes redirect) {
        adminBookService.deactivateBook(id);
        redirect.addFlashAttribute("success", "Book hidden from students.");
        return "redirect:/admin/books";
    }

    @PostMapping("/books/{id}/activate")
    public String activateBook(@PathVariable Long id, RedirectAttributes redirect) {
        adminBookService.activateBook(id);
        redirect.addFlashAttribute("success", "Book is now visible to students.");
        return "redirect:/admin/books";
    }

    // ── Hard delete ────────────────────────────────────────────────────────────

    @PostMapping("/books/{id}/delete")
    public String deleteBook(@PathVariable Long id, RedirectAttributes redirect) {
        adminBookService.hardDeleteBook(id);
        redirect.addFlashAttribute("success", "Book permanently deleted.");
        return "redirect:/admin/books";
    }
}
