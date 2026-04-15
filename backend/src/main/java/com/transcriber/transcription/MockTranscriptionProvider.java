package com.transcriber.transcription;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(name = "transcription.provider", havingValue = "mock")
public class MockTranscriptionProvider implements TranscriptionProvider {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MockTranscriptionProvider.class);

    @Override
    public TranscriptionModel.TranscriptionResult transcribe(
            TranscriptionModel.FileRef audio,
            TranscriptionModel.TranscriptionOptions opts) {

        log.info("Mock transcription for: {}", audio.filename());

        // Simulate processing delay
        try { Thread.sleep(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        String lang = opts.language() != null && !opts.language().equals("auto") ? opts.language() : "en";
        List<TranscriptionModel.Segment> segments = List.of(
                new TranscriptionModel.Segment(0.0, 3.5, "SPEAKER_1",
                        "Hello, this is a mock transcription result."),
                new TranscriptionModel.Segment(3.5, 7.2, "SPEAKER_2",
                        "The audio was processed successfully."),
                new TranscriptionModel.Segment(7.2, 12.0, "SPEAKER_1",
                        "This is the third segment of the mock transcript.")
        );

        String plainText = segments.stream()
                .map(TranscriptionModel.Segment::text)
                .reduce("", (a, b) -> a + " " + b).trim();

        return new TranscriptionModel.TranscriptionResult(lang, 12.0, segments, plainText);
    }

    @Override
    public String providerName() { return "mock"; }

    @Override
    public boolean supportsDiarization() { return true; }
}
