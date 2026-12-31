package com.engteach.audio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class AudioUploadServiceTests {

    private final AudioUploadService service = new AudioUploadService();

    @Test
    void validatesMagicBytesAndReturnsMetadataWithoutRetainingAudio() {
        byte[] wav = new byte[] {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'A', 'V', 'E'};

        AudioUploadService.AudioUploadReceipt receipt =
                service.validateAndClean(new MockMultipartFile("audio", "voice.wav", "text/plain", wav), 1_000);

        assertThat(receipt.contentType()).isEqualTo("audio/wav");
        assertThat(receipt.bytes()).isEqualTo(wav.length);
    }

    @Test
    void rejectsSpoofedContentAndOversizedDuration() {
        MockMultipartFile spoofed = new MockMultipartFile("audio", "voice.webm", "audio/webm", new byte[] {1, 2, 3});

        assertThatIllegalArgumentException().isThrownBy(() -> service.validateAndClean(spoofed, 1_000));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> service.validateAndClean(
                        new MockMultipartFile("audio", "voice.wav", "audio/wav", new byte[] {
                            'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'A', 'V', 'E'
                        }),
                        60_001));
    }
}
