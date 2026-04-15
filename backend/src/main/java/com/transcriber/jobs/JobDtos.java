package com.transcriber.jobs;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public class JobDtos {

    public record CreateJobRequest(
            @Size(max = 10) @Pattern(regexp = "[a-z]{2}(-[A-Z]{2})?|auto") String language,
            Boolean diarization,
            Boolean timestamps,
            Boolean profanityFilter
    ) {}

    public record JobResponse(
            UUID id,
            String filename,
            String originalFilename,
            String mimeType,
            Long fileSizeBytes,
            String language,
            boolean diarization,
            boolean timestamps,
            boolean profanityFilter,
            String status,
            String errorMessage,
            Double durationSec,
            String audioUrl,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record JobStatusResponse(
            UUID id,
            String status,
            String errorMessage,
            Double durationSec
    ) {}

    public record JobListResponse(
            java.util.List<JobResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {}
}
