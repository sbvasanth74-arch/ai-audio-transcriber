package com.transcriber.admin;

import com.transcriber.jobs.JobRepository;
import com.transcriber.jobs.TranscriptionJob;
import com.transcriber.users.UserDtos;
import com.transcriber.users.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin")
public class AdminController {

    @org.springframework.beans.factory.annotation.Autowired
    private JobRepository jobRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private UserService userService;

    public record Metrics(
            long totalJobs,
            long queuedJobs,
            long processingJobs,
            long completedJobs,
            long failedJobs,
            Double avgDurationSec
    ) {}

    @GetMapping("/metrics")
    @Operation(summary = "Get system metrics")
    public ResponseEntity<Metrics> getMetrics() {
        long total = jobRepository.count();
        long queued = jobRepository.countByStatus(TranscriptionJob.JobStatus.QUEUED);
        long processing = jobRepository.countByStatus(TranscriptionJob.JobStatus.PROCESSING);
        long done = jobRepository.countByStatus(TranscriptionJob.JobStatus.DONE);
        long failed = jobRepository.countByStatus(TranscriptionJob.JobStatus.FAILED);
        Double avgDuration = jobRepository.avgDurationSec();

        return ResponseEntity.ok(new Metrics(total, queued, processing, done, failed, avgDuration));
    }

    @GetMapping("/users")
    @Operation(summary = "List all users")
    public ResponseEntity<Page<UserDtos.UserResponse>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(userService.listUsers(PageRequest.of(page, size)));
    }

    @PatchMapping("/users/{id}/role")
    @Operation(summary = "Update user role")
    public ResponseEntity<UserDtos.UserResponse> updateUserRole(
            @PathVariable UUID id,
            @Valid @RequestBody UserDtos.AdminUpdateUserRequest request) {
        return ResponseEntity.ok(userService.updateUserRole(id, request));
    }
}
