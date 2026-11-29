package com.demka.demkaserver.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Хеширование паролей и мастер-ключей.
 *
 * <p>Новые значения хранятся как BCrypt от SHA-256(Base64). Это снимает
 * ограничение BCrypt в 72 байта и поддерживает длинные Unicode-пароли.
 * Старые схемы (SHA-256, прямой BCrypt, открытый мастер-ключ) принимаются
 * при входе и заменяются на новую при возможности.</p>
 */
@Service
public class PasswordService {

    private static final String BCRYPT_SHA256_PREFIX = "{bcrypt-sha256}";

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String dummyHash = encoder.encode(prepare("springbootchat-timing-protection"));

    public String encode(String rawValue) {
        return BCRYPT_SHA256_PREFIX + encoder.encode(prepare(rawValue));
    }

    public boolean matchesPassword(String rawPassword, String storedValue) {
        if (rawPassword == null || storedValue == null || storedValue.isBlank()) {
            return false;
        }
        if (storedValue.startsWith(BCRYPT_SHA256_PREFIX)) {
            return matchesBcrypt(prepare(rawPassword), storedValue.substring(BCRYPT_SHA256_PREFIX.length()));
        }
        if (isBcrypt(storedValue)) {
            return matchesBcrypt(rawPassword, storedValue);
        }
        return constantTimeEquals(sha256Hex(rawPassword), storedValue);
    }

    public boolean matchesMasterKey(String rawMasterKey, String storedValue) {
        if (rawMasterKey == null || storedValue == null || storedValue.isBlank()) {
            return false;
        }
        if (storedValue.startsWith(BCRYPT_SHA256_PREFIX)) {
            return matchesBcrypt(prepare(rawMasterKey), storedValue.substring(BCRYPT_SHA256_PREFIX.length()));
        }
        if (isBcrypt(storedValue)) {
            return matchesBcrypt(rawMasterKey, storedValue);
        }
        // Старый мастер-ключ лежал открытым текстом; на всякий случай принимаем и SHA-256.
        return constantTimeEquals(rawMasterKey, storedValue)
                || constantTimeEquals(sha256Hex(rawMasterKey), storedValue);
    }

    public boolean needsUpgrade(String storedValue) {
        return storedValue == null || !storedValue.startsWith(BCRYPT_SHA256_PREFIX);
    }

    /**
     * Уже является BCrypt/BCrypt-SHA256-хешем (в отличие от старого plaintext/SHA-256).
     */
    public boolean isHashed(String storedValue) {
        return storedValue != null
                && (storedValue.startsWith(BCRYPT_SHA256_PREFIX) || isBcrypt(storedValue));
    }

    /**
     * Холостая проверка для выравнивания времени ответа, когда пользователь не найден.
     */
    public void simulatePasswordCheck(String rawValue) {
        encoder.matches(prepare(rawValue == null ? "" : rawValue), dummyHash);
    }

    private String prepare(String rawValue) {
        return Base64.getEncoder().encodeToString(sha256Bytes(rawValue == null ? "" : rawValue));
    }

    private boolean matchesBcrypt(String rawValue, String storedValue) {
        try {
            return encoder.matches(rawValue, storedValue);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private boolean isBcrypt(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }

    private boolean constantTimeEquals(String left, String right) {
        return MessageDigest.isEqual(
                left.getBytes(StandardCharsets.UTF_8),
                right.getBytes(StandardCharsets.UTF_8)
        );
    }

    private byte[] sha256Bytes(String input) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 недоступен", exception);
        }
    }

    private String sha256Hex(String input) {
        byte[] hash = sha256Bytes(input);
        StringBuilder result = new StringBuilder(hash.length * 2);
        for (byte value : hash) {
            result.append(Character.forDigit((value >> 4) & 0xF, 16));
            result.append(Character.forDigit(value & 0xF, 16));
        }
        return result.toString();
    }
}
