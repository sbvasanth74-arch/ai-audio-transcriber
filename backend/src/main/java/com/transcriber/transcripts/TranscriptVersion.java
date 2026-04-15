package com.transcriber.transcripts;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transcript_versions")
public class TranscriptVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transcript_id", nullable = false)
    private Transcript transcript;

    @Column(name = "plain_text", columnDefinition = "TEXT")
    private String plainText;

    @Column(name = "json_segments", columnDefinition = "JSONB")
    private String jsonSegments;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public TranscriptVersion() {}

    public UUID getId() { return id; }
    public Transcript getTranscript() { return transcript; }
    public void setTranscript(Transcript transcript) { this.transcript = transcript; }
    public String getPlainText() { return plainText; }
    public void setPlainText(String plainText) { this.plainText = plainText; }
    public String getJsonSegments() { return jsonSegments; }
    public void setJsonSegments(String jsonSegments) { this.jsonSegments = jsonSegments; }
    public Instant getCreatedAt() { return createdAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private final TranscriptVersion v = new TranscriptVersion();
        public Builder transcript(Transcript t) { v.transcript = t; return this; }
        public Builder plainText(String s) { v.plainText = s; return this; }
        public Builder jsonSegments(String s) { v.jsonSegments = s; return this; }
        public TranscriptVersion build() { return v; }
    }
}
