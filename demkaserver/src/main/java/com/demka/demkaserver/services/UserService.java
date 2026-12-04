package com.demka.demkaserver.services;

import com.demka.demkaserver.dto.RegisterRequest;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.errors.ApiException;
import com.demka.demkaserver.repos.UserRepository;
import com.demka.demkaserver.security.AuthSession;
import com.demka.demkaserver.security.PasswordService;
import com.demka.demkaserver.security.SessionTokens;
import com.demka.demkaserver.security.TokenService;
import com.demka.demkaserver.utils.TimeUtil;
import com.demka.demkaserver.utils.UUIDUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Регистрация, вход, поиск пользователей и смена пароля.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final int SEARCH_LIMIT = 50;

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final TokenService tokenService;

    public User register(RegisterRequest request) {
        String login = normalizeLogin(request.login());
        String name = request.name().trim();

        if (request.password().equals(request.masterKey())) {
            throw ApiException.badRequest("SAME_SECRETS", "Пароль и мастер-ключ не должны совпадать");
        }
        if (userRepository.existsByLogin(login)) {
            throw ApiException.conflict("LOGIN_TAKEN", "Пользователь с таким e-mail уже существует");
        }
        if (userRepository.existsByName(name)) {
            throw ApiException.conflict("NAME_TAKEN", "Пользователь с таким ником уже существует");
        }

        User user = new User();
        user.setId(UUIDUtil.newId());
        user.setLogin(login);
        user.setName(name);
        user.setPassword(passwordService.encode(request.password()));
        user.setMasterKey(passwordService.encode(request.masterKey()));
        user.setKey(UUIDUtil.newKey());
        user.setTimeCreated(TimeUtil.now());

        try {
            return userRepository.save(user);
        } catch (DuplicateKeyException exception) {
            throw ApiException.conflict("USER_ALREADY_EXISTS", "Пользователь с таким e-mail или ником уже существует");
        }
    }

    public User authenticate(String login, String password) {
        Optional<User> userOptional = userRepository.findByLogin(normalizeLogin(login));
        if (userOptional.isEmpty()) {
            passwordService.simulatePasswordCheck(password);
            throw invalidCredentials();
        }

        User user = userOptional.get();
        if (!passwordService.matchesPassword(password, user.getPassword())) {
            throw invalidCredentials();
        }

        // Прозрачно обновляем старый SHA-256 до BCrypt.
        if (passwordService.needsUpgrade(user.getPassword())) {
            userRepository.updatePassword(user.getId(), passwordService.encode(password));
            user = requireById(user.getId());
        }
        return user;
    }

    public User resetPassword(String login, String masterKey, String newPassword) {
        Optional<User> userOptional = userRepository.findByLogin(normalizeLogin(login));
        if (userOptional.isEmpty()) {
            passwordService.simulatePasswordCheck(masterKey);
            throw resetFailed();
        }
        User user = userOptional.get();

        if (!passwordService.matchesMasterKey(masterKey, user.getMasterKey())) {
            throw resetFailed();
        }
        if (newPassword.equals(masterKey)) {
            throw ApiException.badRequest("SAME_SECRETS", "Пароль и мастер-ключ не должны совпадать");
        }

        String encodedMasterKey = passwordService.needsUpgrade(user.getMasterKey())
                ? passwordService.encode(masterKey)
                : user.getMasterKey();

        userRepository.updateCredentials(
                user.getId(),
                passwordService.encode(newPassword),
                encodedMasterKey,
                UUIDUtil.newKey()
        );
        endSession(user.getId());
        return requireById(user.getId());
    }

    public AuthSession startSession(User user) {
        SessionTokens tokens = tokenService.issue();
        userRepository.updateSession(
                user.getId(),
                tokens.accessToken(),
                tokens.accessExpiresAt(),
                tokens.refreshTokenHash(),
                tokens.refreshExpiresAt()
        );
        return new AuthSession(user, tokens);
    }

    public AuthSession refreshSession(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw refreshInvalid();
        }

        User user = userRepository.findByRefreshTokenHash(tokenService.hash(refreshToken))
                .orElseThrow(this::refreshInvalid);

        if (tokenService.isRefreshExpired(user)) {
            throw refreshInvalid();
        }
        return startSession(user);
    }

    public void endSession(String userId) {
        SessionTokens invalid = tokenService.invalidated();
        userRepository.updateSession(
                userId,
                invalid.accessToken(),
                invalid.accessExpiresAt(),
                invalid.refreshTokenHash(),
                invalid.refreshExpiresAt()
        );
    }

    public User requireByKey(String key) {
        if (key == null || key.isBlank()) {
            throw ApiException.unauthorized("Требуется авторизация");
        }

        User user = userRepository.findByKey(key)
                .orElseThrow(() -> ApiException.unauthorized("Ключ недействителен, войдите заново"));

        if (tokenService.isAccessExpired(user)) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "TOKEN_EXPIRED",
                    "Сессия истекла, обновите токен"
            );
        }
        return user;
    }

    public User requireById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "Пользователь не найден"));
    }

    public List<User> findAllByIds(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return userRepository.findByIdIn(ids);
    }

    public List<User> search(String query, String currentUserId) {
        if (query == null || query.isBlank()) {
            return userRepository.findByIdNotOrderByNameAsc(
                    currentUserId,
                    PageRequest.of(0, SEARCH_LIMIT)
            );
        }
        String normalizedQuery = query.trim();
        if (normalizedQuery.length() > 64) {
            normalizedQuery = normalizedQuery.substring(0, 64);
        }
        return userRepository.findByIdNotAndNameContainingIgnoreCase(
                currentUserId,
                normalizedQuery,
                PageRequest.of(0, SEARCH_LIMIT, Sort.by(Sort.Direction.ASC, "name"))
        );
    }

    private String normalizeLogin(String login) {
        return login == null ? "" : login.trim().toLowerCase(Locale.ROOT);
    }

    private ApiException invalidCredentials() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Неверный e-mail или пароль"
        );
    }

    private ApiException resetFailed() {
        return ApiException.badRequest(
                "RESET_FAILED",
                "Не удалось сменить пароль: проверьте e-mail и мастер-ключ"
        );
    }

    private ApiException refreshInvalid() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "REFRESH_TOKEN_INVALID",
                "Refresh-токен недействителен, войдите заново"
        );
    }
}
