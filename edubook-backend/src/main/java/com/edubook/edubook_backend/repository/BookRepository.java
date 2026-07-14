package com.edubook.edubook_backend.repository;

import com.edubook.edubook_backend.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    Page<Book> findByIsActiveTrue(Pageable pageable);

    Optional<Book> findByIdAndIsActiveTrue(Long id);

    @Query("""
            SELECT b FROM Book b
            WHERE b.isActive = true
              AND (
                LOWER(b.title)       LIKE LOWER(CONCAT('%', :query, '%'))
             OR LOWER(b.author)      LIKE LOWER(CONCAT('%', :query, '%'))
             OR LOWER(b.category)    LIKE LOWER(CONCAT('%', :query, '%'))
             OR LOWER(b.subcategory) LIKE LOWER(CONCAT('%', :query, '%'))
              )
            """)
    Page<Book> searchBooks(@Param("query") String query, Pageable pageable);

    Page<Book> findByCategoryIgnoreCaseAndIsActiveTrue(String category, Pageable pageable);

    List<Book> findTop10ByIsActiveTrueOrderByDownloadCountDescCreatedAtDesc();
}
