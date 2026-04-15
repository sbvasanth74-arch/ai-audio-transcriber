package com.transcriber.jobs;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.transcriber.transcription.TranscriptionModel;
import com.transcriber.transcription.TranscriptionProvider;
import com.transcriber.transcripts.Transcript;
import com.transcriber.transcripts.TranscriptRepository;
import com.transcriber.uploads.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class JobWorker {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(JobWorker.class);

    public static final String JOB_QUEUE_KEY = "transcription:jobs:queue";

    @org.springframework.beans.factory.annotation.Autowired
    private StringRedisTemplate redisTemplate;
    @org.springframework.beans.factory.annotation.Autowired
    private JobRepository jobRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private TranscriptRepository transcriptRepository;
    @org.springframework.beans.factory.annotation.Autowired
    private TranscriptionProvider transcriptionProvider;
    @org.springframework.beans.factory.annotation.Autowired
    private StorageService storageService;
    @org.springframework.beans.factory.annotation.Autowired
    private ObjectMapper objectMapper;

    @Value("${transcription.max-retries:3}")
    private int maxRetries;

    @Value("${transcription.retry-backoff-ms:2000}")
    private long retryBackoffMs;

    @Scheduled(fixedDelay = 2000)
    public void processQueue() {
        String jobIdStr = redisTemplate.opsForList().rightPop(JOB_QUEUE_KEY, 1, TimeUnit.SECONDS);
        if (jobIdStr == null) return;

        UUID jobId = UUID.fromString(jobIdStr);
        log.info("Processing job: {}", jobId);
        processJobWithRetry(jobId, 0);
    }

    private void processJobWithRetry(UUID jobId, int attempt) {
        try {
            processJob(jobId);
        } catch (Exception e) {
            log.error("Job {} failed on attempt {}: {}", jobId, attempt + 1, e.getMessage());
            if (attempt < maxRetries - 1) {
                long backoff = retryBackoffMs * (long) Math.pow(2, attempt);
                log.info("Retrying job {} in {}ms", jobId, backoff);
                try { Thread.sleep(backoff); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
                processJobWithRetry(jobId, attempt + 1);
            } else {
                markFailed(jobId, e.getMessage());
            }
        }
    }

    @Transactional
    protected void processJob(UUID jobId) {
        TranscriptionJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found: " + jobId));

        if (job.getStatus() == TranscriptionJob.JobStatus.DONE ||
            job.getStatus() == TranscriptionJob.JobStatus.FAILED) {
            log.warn("Job {} already in terminal state: {}", jobId, job.getStatus());
            return;
        }

        // Mark processing
        job.setStatus(TranscriptionJob.JobStatus.PROCESSING);
        jobRepository.save(job);

        // Download from storage
        try (InputStream stream = storageService.download(job.getStorageKey())) {
            TranscriptionModel.FileRef fileRef = new TranscriptionModel.FileRef(
                    stream, job.getOriginalFilename(), job.getMimeType(), job.getFileSizeBytes());

            TranscriptionModel.TranscriptionOptions opts = new TranscriptionModel.TranscriptionOptions(
                    job.getLanguage(), job.isDiarization(), job.isTimestamps(), job.isProfanityFilter());

            log.info("Calling provider {} for job {}", transcriptionProvider.providerName(), jobId);
            TranscriptionModel.TranscriptionResult result = transcriptionProvider.transcribe(fileRef, opts);

            // Persist result
            job.setStatus(TranscriptionJob.JobStatus.DONE);
            job.setDurationSec(result.durationSec());
            if (result.language() != null) job.setLanguage(result.language());
            jobRepository.save(job);

            Transcript transcript = Transcript.builder()
                    .job(job)
                    .plainText(result.plainText())
                    .jsonSegments(toJson(result.segments()))
                    .build();
            transcriptRepository.save(transcript);

            log.info("Job {} completed. Duration: {}s", jobId, result.durationSec());
        } catch (Exception e) {
            throw new RuntimeException("Failed to process job: " + e.getMessage(), e);
        }
    }

    @Transactional
    protected void markFailed(UUID jobId, String error) {
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(TranscriptionJob.JobStatus.FAILED);
            job.setErrorMessage(error);
            jobRepository.save(job);
            log.error("Job {} permanently failed: {}", jobId, error);
        });
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
