package com.edubook.edubook_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "annotations", indexes = {
    @Index(name = "idx_annotations_user_book_page", columnList = "user_id, book_id, page_number")
})
@Data
@NoArgsConstructor
public class Annotation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false)
    private Integer pageNumber;

    /**
     * Discriminator: "highlight", "note", "drawing", "underline".
     * Drives how annotationData is interpreted by the Android client.
     */
    @Column(nullable = false, length = 30)
    private String annotationType = "highlight";

    /**
     * Flexible JSON payload stored as TEXT.
     * Highlight / underline: {x, y, width, height, color, text}
     * Note: {x, y, text}
     * Drawing: {paths: [...], color, strokeWidth}
     */
    @Column(columnDefinition = "TEXT", nullable = false)
    private String annotationData;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
