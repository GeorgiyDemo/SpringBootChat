package com.demka.demkaserver.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordServiceTest {

    private final PasswordService passwordService = new PasswordService();

    @Test
    void hashesAndVerifiesPasswordWithBcryptSha256() {
        String hash = passwordService.encode("password123");

        assertThat(hash).startsWith("{bcrypt-sha256}");
        assertThat(passwordService.matchesPassword("password123", hash)).isTrue();
        assertThat(passwordService.matchesPassword("wrong-password", hash)).isFalse();
        assertThat(passwordService.needsUpgrade(hash)).isFalse();
        assertThat(passwordService.isHashed(hash)).isTrue();
    }

    @Test
    void supportsLongUnicodePasswordBeyondBcryptLimit() {
        String password = "очень-длинный-пароль-".repeat(20);

        String hash = passwordService.encode(password);

        assertThat(hash).startsWith("{bcrypt-sha256}");
        assertThat(passwordService.matchesPassword(password, hash)).isTrue();
    }

    @Test
    void acceptsLegacySha256PasswordAndMarksItForUpgrade() {
        String legacyHash = sha256Hex("password123");

        assertThat(passwordService.matchesPassword("password123", legacyHash)).isTrue();
        assertThat(passwordService.matchesPassword("wrong-password", legacyHash)).isFalse();
        assertThat(passwordService.needsUpgrade(legacyHash)).isTrue();
        assertThat(passwordService.isHashed(legacyHash)).isFalse();
    }

    @Test
    void acceptsLegacyDirectBcryptAndMarksItForUpgrade() {
        String legacyHash = new BCryptPasswordEncoder().encode("password123");

        assertThat(passwordService.matchesPassword("password123", legacyHash)).isTrue();
        assertThat(passwordService.needsUpgrade(legacyHash)).isTrue();
        assertThat(passwordService.isHashed(legacyHash)).isTrue();
    }

    @Test
    void acceptsLegacyPlainMasterKey() {
        assertThat(passwordService.matchesMasterKey("master-key-123", "master-key-123")).isTrue();
        assertThat(passwordService.matchesMasterKey("wrong-key", "master-key-123")).isFalse();
        assertThat(passwordService.isHashed("master-key-123")).isFalse();
    }

    @Test
    void hashesAndVerifiesMasterKeyWithBcryptSha256() {
        String hash = passwordService.encode("master-key-123");

        assertThat(passwordService.matchesMasterKey("master-key-123", hash)).isTrue();
        assertThat(passwordService.matchesMasterKey("wrong-key", hash)).isFalse();
    }

    private String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte item : digest) {
                result.append(String.format("%02x", item));
            }
            return result.toString();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
