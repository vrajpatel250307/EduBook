package com.edubook.edubook_backend.repository;

import com.edubook.edubook_backend.model.Download;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface DownloadRepository extends JpaRepository<Download, Long> {

    /** Fetch with book eagerly to avoid N+1 when collecting book IDs */
    @Query("SELECT d FROM Download d JOIN FETCH d.book WHERE d.user.id = :userId")
    List<Download> findByUserId(@Param("userId") Long userId);

    Optional<Download> findByUserIdAndBookId(Long userId, Long bookId);

    List<Download> findByUserIdAndStatus(Long userId, String status);

    /** Efficient set of downloaded book IDs for a user — no entity hydration */
    @Query("SELECT d.book.id FROM Download d WHERE d.user.id = :userId")
    Set<Long> findBookIdsByUserId(@Param("userId") Long userId);
}
