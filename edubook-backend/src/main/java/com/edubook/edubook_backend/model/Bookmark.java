package com.edubook.edubook_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "bookmarks",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "book_id", "page_number"}),
    indexes = @Index(name = "idx_bookmarks_user_book", columnList = "user_id, book_id")
)
@Data
@NoArgsConstructor
public class Bookmark {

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

    /** Short user-defined label, e.g. "Important diagram" */
    @Column(length = 200)
    private String label;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
