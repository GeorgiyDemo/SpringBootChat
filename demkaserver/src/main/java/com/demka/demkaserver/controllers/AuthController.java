package com.demka.demkaserver.controllers;

import com.demka.demkaserver.dto.AuthResponse;
import com.demka.demkaserver.dto.LoginRequest;
import com.demka.demkaserver.dto.RefreshTokenRequest;
import com.demka.demkaserver.dto.RegisterRequest;
import com.demka.demkaserver.dto.ResetPasswordRequest;
import com.demka.demkaserver.dto.UserDto;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.security.AuthRateLimiter;
import com.demka.demkaserver.security.AuthSession;
import com.demka.demkaserver.security.CurrentUser;
import com.demka.demkaserver.services.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

/**
 * Регистрация, вход и восстановление доступа.
 */
@Tag(name = "Auth")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AuthRateLimiter rateLimiter;

    @SecurityRequirements
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request,
                                 HttpServletRequest httpRequest) {
        rateLimiter.check(clientKey(httpRequest, "register"));
        User user = userService.register(request);
        return toResponse(userService.startSession(user));
    }

    @SecurityRequirements
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request,
                              HttpServletRequest httpRequest) {
        rateLimiter.check(clientKey(httpRequest, "login"));
        rateLimiter.check(clientKey(httpRequest, "login:" + normalize(request.login())));
        User user = userService.authenticate(request.login(), request.password());
        return toResponse(userService.startSession(user));
    }

    @SecurityRequirements
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest request,
                                HttpServletRequest httpRequest) {
        rateLimiter.check(clientKey(httpRequest, "refresh"));
        return toResponse(userService.refreshSession(request.refreshToken()));
    }

    @GetMapping("/me")
    public UserDto me(@CurrentUser User user) {
        return UserDto.from(user);
    }

    @SecurityRequirements
    @PutMapping("/password")
    public UserDto resetPassword(@Valid @RequestBody ResetPasswordRequest request,
                                 HttpServletRequest httpRequest) {
        rateLimiter.check(clientKey(httpRequest, "reset"));
        rateLimiter.check(clientKey(httpRequest, "reset:" + normalize(request.login())));
        return UserDto.from(userService.resetPassword(
                request.login(),
                request.masterKey(),
                request.newPassword()
        ));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@CurrentUser User user) {
        userService.endSession(user.getId());
    }

    private AuthResponse toResponse(AuthSession session) {
        return new AuthResponse(
                session.tokens().accessToken(),
                session.tokens().refreshToken(),
                session.tokens().accessExpiresAt(),
                UserDto.from(session.user())
        );
    }

    private String clientKey(HttpServletRequest request, String action) {
        return request.getRemoteAddr() + ":" + action;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
