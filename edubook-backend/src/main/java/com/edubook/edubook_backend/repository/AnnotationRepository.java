package com.edubook.edubook_backend.repository;

import com.edubook.edubook_backend.model.Annotation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AnnotationRepository extends JpaRepository<Annotation, Long> {

    @Query("""
            SELECT a FROM Annotation a
            WHERE a.user.id = :userId
              AND a.book.id = :bookId
              AND a.pageNumber = :pageNumber
            ORDER BY a.createdAt ASC
            """)
    List<Annotation> findByUserIdAndBookIdAndPageNumber(
            @Param("userId") Long userId,
            @Param("bookId") Long bookId,
            @Param("pageNumber") Integer pageNumber);

    /** Ownership check without loading the full entity */
    @Query("SELECT COUNT(a) > 0 FROM Annotation a WHERE a.id = :id AND a.user.id = :userId")
    boolean existsByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
