package com.transcriber.transcription;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.List;

@Component
@ConditionalOnProperty(name = "transcription.provider", havingValue = "openai", matchIfMissing = false)
public class OpenAiWhisperTranscriptionProvider implements TranscriptionProvider {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(OpenAiWhisperTranscriptionProvider.class);

    @Value("${spring.ai.openai.api-key:}")
    private String apiKey;

    @Override
    public TranscriptionModel.TranscriptionResult transcribe(
            TranscriptionModel.FileRef audio,
            TranscriptionModel.TranscriptionOptions opts) {

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("OPENAI_API_KEY not set, falling back to mock");
            return mockResult(opts);
        }

        try {
            log.info("Transcribing with OpenAI Whisper: {}", audio.filename());
            RestTemplate rest = new RestTemplate();

            byte[] bytes = audio.stream().readAllBytes();
            ByteArrayResource resource = new ByteArrayResource(bytes) {
                @Override public String getFilename() { return audio.filename(); }
            };

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", resource);
            body.add("model", "whisper-1");
            if (opts.language() != null && !opts.language().equals("auto")) {
                body.add("language", opts.language());
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            headers.setBearerAuth(apiKey);

            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<java.util.Map> response = rest.postForEntity(
                    "https://api.openai.com/v1/audio/transcriptions", request, java.util.Map.class);

            String text = (String) response.getBody().get("text");
            String language = opts.language() != null && !opts.language().equals("auto") ? opts.language() : "en";
            List<TranscriptionModel.Segment> segments = List.of(
                    new TranscriptionModel.Segment(0.0, 0.0, "SPEAKER_1", text));
            return new TranscriptionModel.TranscriptionResult(language, 0.0, segments, text);

        } catch (Exception e) {
            log.error("Transcription failed", e);
            throw new TranscriptionException("Transcription failed: " + e.getMessage(), e);
        }
    }

    private TranscriptionModel.TranscriptionResult mockResult(TranscriptionModel.TranscriptionOptions opts) {
        String lang = opts.language() != null ? opts.language() : "en";
        List<TranscriptionModel.Segment> segments = List.of(
                new TranscriptionModel.Segment(0.0, 5.0, "SPEAKER_1", "This is a mock transcription."),
                new TranscriptionModel.Segment(5.0, 10.0, "SPEAKER_2", "Configure OPENAI_API_KEY to use real transcription."));
        return new TranscriptionModel.TranscriptionResult(lang, 10.0, segments,
                "This is a mock transcription. Configure OPENAI_API_KEY to use real transcription.");
    }

    @Override
    public String providerName() { return "openai-whisper"; }
}
