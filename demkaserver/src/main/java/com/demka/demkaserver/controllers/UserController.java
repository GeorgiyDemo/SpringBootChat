package com.demka.demkaserver.controllers;

import com.demka.demkaserver.dto.UserDto;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.security.CurrentUser;
import com.demka.demkaserver.services.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Поиск пользователей для создания комнаты.
 */
@Tag(name = "Users")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<UserDto> search(@CurrentUser User currentUser,
                                @RequestParam(required = false) String search) {
        return userService.search(search, currentUser.getId()).stream()
                .map(UserDto::from)
                .toList();
    }
}
