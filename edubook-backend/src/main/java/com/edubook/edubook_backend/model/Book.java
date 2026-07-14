package com.edubook.edubook_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "edubooks", indexes = {
    @Index(name = "idx_books_category", columnList = "category"),
    @Index(name = "idx_books_active", columnList = "isActive")
})
@Data
@NoArgsConstructor
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 200)
    private String author;

    /** Top-level domain: 'medical' or 'engineering' */
    @Column(length = 100, nullable = false)
    private String category;

    /** Fine-grained topic: 'anatomy', 'circuits', 'pharmacology', etc. */
    @Column(length = 100)
    private String subcategory;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String driveFileId;

    private String coverImageUrl;

    private Integer pageCount;

    private Double fileSizeMb;

    @Column(length = 10)
    private String language = "en";

    @Column(length = 20)
    private String accessLevel = "free"; // free, premium

    /** Download count — used for featured ranking */
    @Column(nullable = false)
    private Long downloadCount = 0L;

    @Column(nullable = false)
    private boolean isActive = true;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
