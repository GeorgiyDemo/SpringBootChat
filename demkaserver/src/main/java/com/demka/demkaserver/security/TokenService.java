package com.demka.demkaserver.security;

import com.demka.demkaserver.config.AppProperties;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.utils.TimeUtil;
import com.demka.demkaserver.utils.UUIDUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Генерация access/refresh-токенов и проверка их сроков.
 *
 * <p>Access-токен короткоживущий, refresh-токен ротируется при каждом обновлении.
 * В БД хранится только SHA-256 refresh-токена.</p>
 */
@Service
@RequiredArgsConstructor
public class TokenService {

    private final AppProperties properties;

    public SessionTokens issue() {
        long now = TimeUtil.now();
        long accessExpiresAt = now + properties.getAuth().getAccessTokenTtl().toMillis();
        long refreshExpiresAt = now + properties.getAuth().getRefreshTokenTtl().toMillis();
        String accessToken = UUIDUtil.newKey();
        String refreshToken = UUIDUtil.newKey();

        return new SessionTokens(
                accessToken,
                refreshToken,
                accessExpiresAt,
                hash(refreshToken),
                refreshExpiresAt
        );
    }

    public SessionTokens invalidated() {
        String refreshToken = UUIDUtil.newKey();
        return new SessionTokens(
                UUIDUtil.newKey(),
                refreshToken,
                0L,
                hash(refreshToken),
                0L
        );
    }

    public boolean isAccessExpired(User user) {
        return user.getKeyExpiresAt() != null && user.getKeyExpiresAt() <= TimeUtil.now();
    }

    public boolean isRefreshExpired(User user) {
        return user.getRefreshExpiresAt() == null || user.getRefreshExpiresAt() <= TimeUtil.now();
    }

    public String hash(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                result.append(Character.forDigit((value >> 4) & 0xF, 16));
                result.append(Character.forDigit(value & 0xF, 16));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 недоступен", exception);
        }
    }
}
