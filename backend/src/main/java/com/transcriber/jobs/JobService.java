package com.transcriber.jobs;

import com.transcriber.common.exceptions.BadRequestException;
import com.transcriber.common.exceptions.NotFoundException;
import com.transcriber.uploads.StorageService;
import com.transcriber.users.User;
import com.transcriber.users.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class JobService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(JobService.class);

    @org.springframework.beans.factory.annotation.Autowired
    private JobRepository jobRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private UserRepository userRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private StorageService storageService;
    @org.springframework.beans.factory.annotation.Autowired
    private StringRedisTemplate redisTemplate;

    @Value("${upload.max-size-mb:500}")
    private long maxUploadMb;

    @Value("${upload.allowed-types:audio/mpeg,audio/wav,audio/x-wav,audio/mp4,audio/x-m4a,video/mp4,video/webm,audio/webm}")
    private List<String> allowedTypes;

    @Value("${rate-limit.jobs-per-day:10}")
    private long jobsPerDay;

    @Transactional
    public JobDtos.JobResponse createJob(UUID userId, MultipartFile file, JobDtos.CreateJobRequest req) {
        validateFile(file);

        Instant dayAgo = Instant.now().minus(1, ChronoUnit.DAYS);
        long jobsToday = jobRepository.countJobsSince(userId, dayAgo);
        if (jobsToday >= jobsPerDay) {
            throw new BadRequestException("Daily job limit exceeded (" + jobsPerDay + " jobs/day)");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        String key = storageService.generateKey(file.getOriginalFilename());
        storageService.upload(file, key);

        TranscriptionJob job = TranscriptionJob.builder()
                .user(user)
                .filename(key)
                .originalFilename(file.getOriginalFilename())
                .mimeType(file.getContentType())
                .fileSizeBytes(file.getSize())
                .storageKey(key)
                .language(req.language())
                .diarization(Boolean.TRUE.equals(req.diarization()))
                .timestamps(req.timestamps() == null || req.timestamps())
                .profanityFilter(Boolean.TRUE.equals(req.profanityFilter()))
                .build();

        job = jobRepository.save(job);
        redisTemplate.opsForList().leftPush(JobWorker.JOB_QUEUE_KEY, job.getId().toString());
        log.info("Job {} queued for processing", job.getId());

        return toResponse(job);
    }

    public Page<JobDtos.JobResponse> listJobs(UUID userId, String status, String language,
                                               Instant from, Instant to, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        TranscriptionJob.JobStatus statusEnum = status != null ?
                TranscriptionJob.JobStatus.valueOf(status.toUpperCase()) : null;
        return jobRepository.findByFilters(userId, statusEnum, language, from, to, pageable)
                .map(this::toResponse);
    }

    public JobDtos.JobResponse getJob(UUID jobId, UUID userId) {
        return jobRepository.findByIdAndUserId(jobId, userId)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Job not found"));
    }

    public JobDtos.JobStatusResponse getJobStatus(UUID jobId, UUID userId) {
        TranscriptionJob job = jobRepository.findByIdAndUserId(jobId, userId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        return new JobDtos.JobStatusResponse(job.getId(), job.getStatus().name(),
                job.getErrorMessage(), job.getDurationSec());
    }

    @Transactional
    public void deleteJob(UUID jobId, UUID userId) {
        TranscriptionJob job = jobRepository.findByIdAndUserId(jobId, userId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        storageService.delete(job.getStorageKey());
        jobRepository.delete(job);
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) throw new BadRequestException("File is empty");
        if (file.getSize() > maxUploadMb * 1024 * 1024) {
            throw new BadRequestException("File exceeds " + maxUploadMb + "MB limit");
        }
        if (!allowedTypes.contains(file.getContentType())) {
            throw new BadRequestException("Unsupported file type: " + file.getContentType());
        }
    }

    public JobDtos.JobResponse toResponse(TranscriptionJob job) {
        String audioUrl = storageService.getDownloadUrl(job.getStorageKey());
        return new JobDtos.JobResponse(
                job.getId(), job.getFilename(), job.getOriginalFilename(),
                job.getMimeType(), job.getFileSizeBytes(), job.getLanguage(),
                job.isDiarization(), job.isTimestamps(), job.isProfanityFilter(),
                job.getStatus().name(), job.getErrorMessage(), job.getDurationSec(),
                audioUrl, job.getCreatedAt(), job.getUpdatedAt());
    }
}
