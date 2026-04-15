package com.transcriber.transcripts;

import com.transcriber.jobs.TranscriptionJob;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transcripts")
public class Transcript {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false, unique = true)
    private TranscriptionJob job;

    @Column(name = "plain_text", columnDefinition = "TEXT")
    private String plainText;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "json_segments", columnDefinition = "JSONB")
    private String jsonSegments;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Transcript() {}

    public UUID getId() { return id; }
    public TranscriptionJob getJob() { return job; }
    public void setJob(TranscriptionJob job) { this.job = job; }
    public String getPlainText() { return plainText; }
    public void setPlainText(String plainText) { this.plainText = plainText; }
    public String getJsonSegments() { return jsonSegments; }
    public void setJsonSegments(String jsonSegments) { this.jsonSegments = jsonSegments; }
    public Instant getUpdatedAt() { return updatedAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private final Transcript t = new Transcript();
        public Builder job(TranscriptionJob v) { t.job = v; return this; }
        public Builder plainText(String v) { t.plainText = v; return this; }
        public Builder jsonSegments(String v) { t.jsonSegments = v; return this; }
        public Transcript build() { return t; }
    }
}
