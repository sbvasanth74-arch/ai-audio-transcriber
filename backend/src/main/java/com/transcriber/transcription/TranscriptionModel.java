package com.transcriber.transcription;

import java.util.List;

public class TranscriptionModel {

    public record TranscriptionOptions(
            String language,
            boolean diarization,
            boolean timestamps,
            boolean profanityFilter
    ) {}

    public record Segment(
            double start,
            double end,
            String speaker,
            String text
    ) {}

    public record TranscriptionResult(
            String language,
            double durationSec,
            List<Segment> segments,
            String plainText
    ) {
        public static TranscriptionResult fromPlainText(String text, double durationSec, String language) {
            Segment segment = new Segment(0.0, durationSec, "SPEAKER_1", text);
            return new TranscriptionResult(language, durationSec, List.of(segment), text);
        }
    }

    public record FileRef(
            java.io.InputStream stream,
            String filename,
            String mimeType,
            long size
    ) {}
}
