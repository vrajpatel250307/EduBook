package com.edubook.backend.repository;

import com.edubook.backend.entity.ChatHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ChatHistoryRepository extends JpaRepository<ChatHistory, Long> {

    List<ChatHistory> findByUserIdAndBookIdOrderByCreatedAtAsc(Long userId, Long bookId);

    List<ChatHistory> findTop20ByUserIdAndBookIdOrderByCreatedAtDesc(Long userId, Long bookId);

    /** Count questions (role=user) this user has asked today — used for daily rate limiting */
    @Query("""
            SELECT COUNT(c) FROM ChatHistory c
            WHERE c.user.id = :userId
              AND c.role = 'user'
              AND c.createdAt >= :dayStart
            """)
    long countQuestionsToday(@Param("userId") Long userId, @Param("dayStart") LocalDateTime dayStart);
}
