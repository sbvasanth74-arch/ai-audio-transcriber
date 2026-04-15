package com.transcriber.transcripts;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class TranscriptDtos {

    public record SegmentDto(
            double start,
            double end,
            String speaker,
            String text
    ) {}

    public record TranscriptResponse(
            UUID id,
            UUID jobId,
            String plainText,
            List<SegmentDto> segments,
            Instant updatedAt
    ) {}

    public record UpdateTranscriptRequest(
            String plainText,
            List<SegmentDto> segments
    ) {}

    public record VersionResponse(
            UUID id,
            String plainText,
            Instant createdAt
    ) {}
}
