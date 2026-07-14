package com.edubook.edubook_backend.repository;

import com.edubook.edubook_backend.model.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    @Query("SELECT bm FROM Bookmark bm JOIN FETCH bm.book WHERE bm.user.id = :userId AND bm.book.id = :bookId ORDER BY bm.pageNumber ASC")
    List<Bookmark> findByUserIdAndBookId(@Param("userId") Long userId, @Param("bookId") Long bookId);

    Optional<Bookmark> findByUserIdAndBookIdAndPageNumber(Long userId, Long bookId, Integer pageNumber);

    /** Ownership check without loading the full entity */
    @Query("SELECT COUNT(bm) > 0 FROM Bookmark bm WHERE bm.id = :id AND bm.user.id = :userId")
    boolean existsByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
