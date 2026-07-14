package com.edubook.edubook_backend.repository;

import com.edubook.edubook_backend.model.ReadingProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReadingProgressRepository extends JpaRepository<ReadingProgress, Long> {

    Optional<ReadingProgress> findByUserIdAndBookId(Long userId, Long bookId);

    /** "Continue Reading" — books touched after page 1, newest first, book eagerly loaded */
    @Query("""
            SELECT rp FROM ReadingProgress rp
            JOIN FETCH rp.book b
            WHERE rp.user.id = :userId
              AND rp.currentPage > 1
              AND b.isActive = true
            ORDER BY rp.lastReadAt DESC
            """)
    List<ReadingProgress> findContinueReading(@Param("userId") Long userId);

    void deleteByUserIdAndBookId(Long userId, Long bookId);
}
