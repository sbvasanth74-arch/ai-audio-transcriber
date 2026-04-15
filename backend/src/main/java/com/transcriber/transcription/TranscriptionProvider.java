package com.transcriber.transcription;

public interface TranscriptionProvider {

    /**
     * Transcribe the given audio file.
     */
    TranscriptionModel.TranscriptionResult transcribe(
            TranscriptionModel.FileRef audio,
            TranscriptionModel.TranscriptionOptions opts
    );

    /**
     * Provider name for logging/metrics.
     */
    String providerName();

    /**
     * Whether this provider supports speaker diarization.
     */
    default boolean supportsDiarization() { return false; }

    /**
     * Whether this provider supports word-level timestamps.
     */
    default boolean supportsWordTimestamps() { return false; }
}
