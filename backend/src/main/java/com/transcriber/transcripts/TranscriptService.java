package com.transcriber.transcripts;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.transcriber.common.exceptions.NotFoundException;
import com.transcriber.jobs.JobRepository;
import com.transcriber.jobs.TranscriptionJob;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TranscriptService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(TranscriptService.class);

    @org.springframework.beans.factory.annotation.Autowired
    private TranscriptRepository transcriptRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private TranscriptVersionRepository versionRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private JobRepository jobRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private ObjectMapper objectMapper;

    public TranscriptDtos.TranscriptResponse getTranscript(UUID jobId, UUID userId) {
        TranscriptionJob job = jobRepository.findByIdAndUserId(jobId, userId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        Transcript transcript = transcriptRepository.findByJobId(jobId)
                .orElseThrow(() -> new NotFoundException("Transcript not found"));
        return toResponse(transcript);
    }

    @Transactional
    public TranscriptDtos.TranscriptResponse updateTranscript(
            UUID jobId, UUID userId, TranscriptDtos.UpdateTranscriptRequest req) {

        jobRepository.findByIdAndUserId(jobId, userId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        Transcript transcript = transcriptRepository.findByJobId(jobId)
                .orElseThrow(() -> new NotFoundException("Transcript not found"));

        // Save version before update
        TranscriptVersion version = TranscriptVersion.builder()
                .transcript(transcript)
                .plainText(transcript.getPlainText())
                .jsonSegments(transcript.getJsonSegments())
                .build();
        versionRepository.save(version);

        // Update
        transcript.setPlainText(req.plainText());
        if (req.segments() != null) {
            transcript.setJsonSegments(toJson(req.segments()));
        }
        return toResponse(transcriptRepository.save(transcript));
    }

    public List<TranscriptDtos.VersionResponse> getVersions(UUID jobId, UUID userId) {
        jobRepository.findByIdAndUserId(jobId, userId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        Transcript transcript = transcriptRepository.findByJobId(jobId)
                .orElseThrow(() -> new NotFoundException("Transcript not found"));
        return versionRepository.findByTranscriptIdOrderByCreatedAtDesc(transcript.getId())
                .stream()
                .map(v -> new TranscriptDtos.VersionResponse(v.getId(), v.getPlainText(), v.getCreatedAt()))
                .collect(Collectors.toList());
    }

    public String exportTxt(UUID jobId, UUID userId) {
        TranscriptDtos.TranscriptResponse t = getTranscript(jobId, userId);
        return t.plainText();
    }

    public String exportSrt(UUID jobId, UUID userId) {
        TranscriptDtos.TranscriptResponse t = getTranscript(jobId, userId);
        StringBuilder sb = new StringBuilder();
        int i = 1;
        for (TranscriptDtos.SegmentDto seg : t.segments()) {
            sb.append(i++).append("\n");
            sb.append(formatSrtTime(seg.start())).append(" --> ").append(formatSrtTime(seg.end())).append("\n");
            if (seg.speaker() != null && !seg.speaker().isBlank()) {
                sb.append("[").append(seg.speaker()).append("] ");
            }
            sb.append(seg.text()).append("\n\n");
        }
        return sb.toString();
    }

    public String exportVtt(UUID jobId, UUID userId) {
        TranscriptDtos.TranscriptResponse t = getTranscript(jobId, userId);
        StringBuilder sb = new StringBuilder("WEBVTT\n\n");
        for (TranscriptDtos.SegmentDto seg : t.segments()) {
            sb.append(formatVttTime(seg.start())).append(" --> ").append(formatVttTime(seg.end())).append("\n");
            if (seg.speaker() != null && !seg.speaker().isBlank()) {
                sb.append("<v ").append(seg.speaker()).append(">");
            }
            sb.append(seg.text()).append("\n\n");
        }
        return sb.toString();
    }

    public TranscriptDtos.TranscriptResponse exportJson(UUID jobId, UUID userId) {
        return getTranscript(jobId, userId);
    }

    private TranscriptDtos.TranscriptResponse toResponse(Transcript transcript) {
        List<TranscriptDtos.SegmentDto> segments = parseSegments(transcript.getJsonSegments());
        return new TranscriptDtos.TranscriptResponse(
                transcript.getId(),
                transcript.getJob().getId(),
                transcript.getPlainText(),
                segments,
                transcript.getUpdatedAt()
        );
    }

    private List<TranscriptDtos.SegmentDto> parseSegments(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<TranscriptDtos.SegmentDto>>() {});
        } catch (JsonProcessingException e) {
            log.warn("Failed to parse segments JSON", e);
            return Collections.emptyList();
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("JSON serialization failed", e);
        }
    }

    private String formatSrtTime(double seconds) {
        int h = (int) (seconds / 3600);
        int m = (int) ((seconds % 3600) / 60);
        int s = (int) (seconds % 60);
        int ms = (int) ((seconds - Math.floor(seconds)) * 1000);
        return String.format("%02d:%02d:%02d,%03d", h, m, s, ms);
    }

    private String formatVttTime(double seconds) {
        int h = (int) (seconds / 3600);
        int m = (int) ((seconds % 3600) / 60);
        int s = (int) (seconds % 60);
        int ms = (int) ((seconds - Math.floor(seconds)) * 1000);
        return String.format("%02d:%02d:%02d.%03d", h, m, s, ms);
    }
}
