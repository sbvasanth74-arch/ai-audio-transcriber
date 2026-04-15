package com.transcriber.jobs;

import com.transcriber.users.User;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transcription_jobs")
public class TranscriptionJob {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String filename;

    @Column(name = "original_filename", nullable = false)
    private String originalFilename;

    @Column(name = "mime_type", nullable = false)
    private String mimeType;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(length = 10)
    private String language;

    @Column(nullable = false)
    private boolean diarization = false;

    @Column(nullable = false)
    private boolean timestamps = true;

    @Column(name = "profanity_filter")
    private boolean profanityFilter = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JobStatus status = JobStatus.QUEUED;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "duration_sec")
    private Double durationSec;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public enum JobStatus { QUEUED, PROCESSING, DONE, FAILED }

    public TranscriptionJob() {}

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String v) { this.originalFilename = v; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long v) { this.fileSizeBytes = v; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public boolean isDiarization() { return diarization; }
    public void setDiarization(boolean diarization) { this.diarization = diarization; }
    public boolean isTimestamps() { return timestamps; }
    public void setTimestamps(boolean timestamps) { this.timestamps = timestamps; }
    public boolean isProfanityFilter() { return profanityFilter; }
    public void setProfanityFilter(boolean v) { this.profanityFilter = v; }
    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Double getDurationSec() { return durationSec; }
    public void setDurationSec(Double durationSec) { this.durationSec = durationSec; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private final TranscriptionJob j = new TranscriptionJob();
        public Builder user(User v) { j.user = v; return this; }
        public Builder filename(String v) { j.filename = v; return this; }
        public Builder originalFilename(String v) { j.originalFilename = v; return this; }
        public Builder mimeType(String v) { j.mimeType = v; return this; }
        public Builder fileSizeBytes(Long v) { j.fileSizeBytes = v; return this; }
        public Builder storageKey(String v) { j.storageKey = v; return this; }
        public Builder language(String v) { j.language = v; return this; }
        public Builder diarization(boolean v) { j.diarization = v; return this; }
        public Builder timestamps(boolean v) { j.timestamps = v; return this; }
        public Builder profanityFilter(boolean v) { j.profanityFilter = v; return this; }
        public Builder status(JobStatus v) { j.status = v; return this; }
        public TranscriptionJob build() { return j; }
    }
}
