package com.engteach.audio;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/audio")
public final class AudioUploadController {

    private final AudioUploadService service;

    public AudioUploadController(AudioUploadService service) {
        this.service = service;
    }

    @PostMapping(path = "/validate", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AudioUploadService.AudioUploadReceipt upload(
            @RequestPart("audio") MultipartFile audio,
            @RequestParam("durationMillis") @Min(1) @Max(60000) long durationMillis) {
        return service.validateAndClean(audio, durationMillis);
    }
}
