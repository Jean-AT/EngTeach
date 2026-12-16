package com.engteach.identity;

import com.engteach.config.IdentityProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

@Service
public final class LearnerTokenService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;

    public LearnerTokenService(IdentityProperties properties) {
        this.secret = properties.secret().getBytes(StandardCharsets.UTF_8);
    }

    public String issueToken(String learnerId) {
        validateLearnerId(learnerId);
        return learnerId + "." + sign(learnerId);
    }

    public Optional<String> resolveLearnerId(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        int separator = token.lastIndexOf('.');
        if (separator <= 0 || separator == token.length() - 1) {
            return Optional.empty();
        }
        String learnerId = token.substring(0, separator);
        String suppliedSignature = token.substring(separator + 1);
        if (!isValidLearnerId(learnerId)) {
            return Optional.empty();
        }
        try {
            byte[] expected = DECODER.decode(sign(learnerId));
            byte[] supplied = DECODER.decode(suppliedSignature);
            return MessageDigest.isEqual(expected, supplied) ? Optional.of(learnerId) : Optional.empty();
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private String sign(String learnerId) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return ENCODER.encodeToString(mac.doFinal(learnerId.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to sign learner identity", exception);
        }
    }

    private static void validateLearnerId(String learnerId) {
        if (!isValidLearnerId(learnerId)) {
            throw new IllegalArgumentException("Learner ID must contain only letters, numbers, '_' or '-'");
        }
    }

    private static boolean isValidLearnerId(String learnerId) {
        return learnerId != null && learnerId.matches("[A-Za-z0-9_-]{1,128}");
    }
}
