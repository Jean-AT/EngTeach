package com.engteach.identity;

import com.engteach.config.IdentityProperties;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("pilot & !prod")
public final class PilotParticipantController {
    private final LearnerTokenService tokens;

    public PilotParticipantController(LearnerTokenService tokens, IdentityProperties identity) {
        if (identity.secret() == null
                || identity.secret().isBlank()
                || identity.secret().startsWith("replace-with-")) {
            throw new IllegalStateException("Set ENGTEACH_IDENTITY_SECRET before starting the local pilot");
        }
        this.tokens = tokens;
    }

    @PostMapping("/api/v1/pilot/participants")
    public ResponseEntity<Participant> start() {
        String learnerId = "pilot-" + UUID.randomUUID();
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(new Participant(tokens.issueToken(learnerId)));
    }

    public record Participant(String token) {}
}
