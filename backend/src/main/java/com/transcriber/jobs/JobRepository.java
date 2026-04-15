package com.transcriber.jobs;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<TranscriptionJob, UUID> {

    Page<TranscriptionJob> findByUserId(UUID userId, Pageable pageable);

    @Query("""
        SELECT j FROM TranscriptionJob j
        WHERE j.user.id = :userId
        AND (:status IS NULL OR j.status = :status)
        AND (:language IS NULL OR j.language = :language)
        AND (j.createdAt >= COALESCE(:from, j.createdAt))
        AND (j.createdAt <= COALESCE(:to, j.createdAt))
        """)
    Page<TranscriptionJob> findByFilters(
            @Param("userId") UUID userId,
            @Param("status") TranscriptionJob.JobStatus status,
            @Param("language") String language,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );

    Optional<TranscriptionJob> findByIdAndUserId(UUID id, UUID userId);

    long countByStatus(TranscriptionJob.JobStatus status);

    @Query("SELECT COUNT(j) FROM TranscriptionJob j WHERE j.user.id = :userId AND j.createdAt >= :since")
    long countJobsSince(@Param("userId") UUID userId, @Param("since") Instant since);

    @Query("SELECT AVG(j.durationSec) FROM TranscriptionJob j WHERE j.status = 'DONE'")
    Double avgDurationSec();
}
