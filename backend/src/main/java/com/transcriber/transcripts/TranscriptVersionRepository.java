package com.transcriber.transcripts;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TranscriptVersionRepository extends JpaRepository<TranscriptVersion, UUID> {
    List<TranscriptVersion> findByTranscriptIdOrderByCreatedAtDesc(UUID transcriptId);
}
