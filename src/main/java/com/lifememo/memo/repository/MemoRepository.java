package com.lifememo.memo.repository;

import com.lifememo.memo.model.Memo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface MemoRepository extends JpaRepository<Memo, UUID> {

    Page<Memo> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    @Query("""
            SELECT m FROM Memo m
            WHERE m.userId = :userId
              AND (LOWER(m.title) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(m.body)  LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY m.createdAt DESC
            """)
    Page<Memo> searchByUserIdAndQuery(@Param("userId") UUID userId,
                                      @Param("q") String q,
                                      Pageable pageable);

    Optional<Memo> findByIdAndUserId(UUID id, UUID userId);
}
