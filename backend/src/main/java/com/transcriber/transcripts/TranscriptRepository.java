package com.transcriber.transcripts;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TranscriptRepository extends JpaRepository<Transcript, UUID> {
    Optional<Transcript> findByJobId(UUID jobId);

    @Query(value = """
        SELECT t.* FROM transcripts t
        JOIN transcription_jobs j ON j.id = t.job_id
        WHERE j.user_id = :userId
        AND t.search_vector @@ plainto_tsquery('english', :query)
        ORDER BY ts_rank(t.search_vector, plainto_tsquery('english', :query)) DESC
        LIMIT 20
        """, nativeQuery = true)
    List<Transcript> searchByText(@Param("userId") UUID userId, @Param("query") String query);
}
