package com.engteach.audio;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public final class AudioUploadService {

    public static final long MAX_BYTES = 10 * 1024 * 1024;
    public static final long MAX_DURATION_MILLIS = 60_000;

    public AudioUploadReceipt validateAndClean(MultipartFile audio, long durationMillis) {
        if (audio == null || audio.isEmpty() || audio.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("Audio must be non-empty and no larger than 10 MB");
        }
        if (durationMillis < 1 || durationMillis > MAX_DURATION_MILLIS) {
            throw new IllegalArgumentException("Audio duration must be between 1 and 60 seconds");
        }
        Path temporary = null;
        try {
            temporary = Files.createTempFile("engteach-audio-", ".upload");
            audio.transferTo(temporary);
            String detected = detectContentType(temporary);
            if (detected == null) {
                throw new IllegalArgumentException("Audio content is not a supported WebM or WAV file");
            }
            return new AudioUploadReceipt(audio.getSize(), detected, durationMillis);
        } catch (IOException exception) {
            throw new IllegalStateException("Audio upload could not be validated", exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // Temporary-directory cleanup remains responsible for a rare delete failure.
                }
            }
        }
    }

    private static String detectContentType(Path file) throws IOException {
        byte[] header = new byte[12];
        try (InputStream input = Files.newInputStream(file)) {
            int read = input.read(header);
            if (read >= 4
                    && Arrays.equals(Arrays.copyOf(header, 4), new byte[] {0x1A, 0x45, (byte) 0xDF, (byte) 0xA3})) {
                return "audio/webm";
            }
            if (read >= 12
                    && header[0] == 'R'
                    && header[1] == 'I'
                    && header[2] == 'F'
                    && header[3] == 'F'
                    && header[8] == 'W'
                    && header[9] == 'A'
                    && header[10] == 'V'
                    && header[11] == 'E') {
                return "audio/wav";
            }
            return null;
        }
    }

    public record AudioUploadReceipt(long bytes, String contentType, long durationMillis) {}
}
