package com.transcriber.jobs;

import com.transcriber.auth.AuthPrincipal;
import com.transcriber.transcripts.TranscriptDtos;
import com.transcriber.transcripts.TranscriptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/api/jobs")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Transcription Jobs")
public class JobController {

    @org.springframework.beans.factory.annotation.Autowired
    private JobService jobService;
    @org.springframework.beans.factory.annotation.Autowired
    private TranscriptService transcriptService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Create a new transcription job")
    public ResponseEntity<JobDtos.JobResponse> createJob(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "language", required = false) String language,
            @RequestParam(value = "diarization", defaultValue = "false") boolean diarization,
            @RequestParam(value = "timestamps", defaultValue = "true") boolean timestamps,
            @RequestParam(value = "profanityFilter", defaultValue = "false") boolean profanityFilter) {

        var req = new JobDtos.CreateJobRequest(language, diarization, timestamps, profanityFilter);
        return ResponseEntity.ok(jobService.createJob(principal.userId(), file, req));
    }

    @GetMapping
    @Operation(summary = "List jobs with filters and pagination")
    public ResponseEntity<Page<JobDtos.JobResponse>> listJobs(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(jobService.listJobs(principal.userId(), status, language, from, to, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get job details")
    public ResponseEntity<JobDtos.JobResponse> getJob(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(jobService.getJob(id, principal.userId()));
    }

    @GetMapping("/{id}/status")
    @Operation(summary = "Get job status (for polling)")
    public ResponseEntity<JobDtos.JobStatusResponse> getJobStatus(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(jobService.getJobStatus(id, principal.userId()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a job and its files")
    public ResponseEntity<Void> deleteJob(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        jobService.deleteJob(id, principal.userId());
        return ResponseEntity.noContent().build();
    }

    // --- Transcript endpoints ---

    @GetMapping("/{id}/transcript")
    @Operation(summary = "Get transcript for a job")
    public ResponseEntity<TranscriptDtos.TranscriptResponse> getTranscript(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(transcriptService.getTranscript(id, principal.userId()));
    }

    @PutMapping("/{id}/transcript")
    @Operation(summary = "Update transcript (creates version)")
    public ResponseEntity<TranscriptDtos.TranscriptResponse> updateTranscript(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id,
            @RequestBody TranscriptDtos.UpdateTranscriptRequest request) {
        return ResponseEntity.ok(transcriptService.updateTranscript(id, principal.userId(), request));
    }

    @GetMapping("/{id}/transcript/versions")
    @Operation(summary = "Get transcript version history")
    public ResponseEntity<List<TranscriptDtos.VersionResponse>> getVersions(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(transcriptService.getVersions(id, principal.userId()));
    }

    @GetMapping("/{id}/export")
    @Operation(summary = "Export transcript in various formats")
    public ResponseEntity<String> export(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "txt") String format) {

        String content;
        String contentType;
        String ext;

        switch (format.toLowerCase()) {
            case "srt" -> {
                content = transcriptService.exportSrt(id, principal.userId());
                contentType = "application/x-subrip";
                ext = "srt";
            }
            case "vtt" -> {
                content = transcriptService.exportVtt(id, principal.userId());
                contentType = "text/vtt";
                ext = "vtt";
            }
            case "json" -> {
                var t = transcriptService.exportJson(id, principal.userId());
                content = t.toString();
                contentType = "application/json";
                ext = "json";
            }
            default -> {
                content = transcriptService.exportTxt(id, principal.userId());
                contentType = "text/plain";
                ext = "txt";
            }
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"transcript." + ext + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(content);
    }
}
