package com.demka.demkaserver.controllers;

import com.demka.demkaserver.dto.MessageDto;
import com.demka.demkaserver.dto.SendMessageRequest;
import com.demka.demkaserver.entities.Message;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.security.CurrentUser;
import com.demka.demkaserver.services.MessageService;
import com.demka.demkaserver.services.RoomService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * История и отправка сообщений.
 */
@Tag(name = "Messages")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MessageController {

    private final RoomService roomService;
    private final MessageService messageService;

    @GetMapping("/rooms/{roomId}/messages")
    public List<MessageDto> history(@CurrentUser User user,
                                    @PathVariable String roomId,
                                    @RequestParam(required = false) Long before,
                                    @RequestParam(defaultValue = "50") int limit) {
        Room room = roomService.requireMember(roomId, user.getId());
        return messageService.history(room, before, limit).stream()
                .map(MessageDto::from)
                .toList();
    }

    @PostMapping("/rooms/{roomId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageDto send(@CurrentUser User user,
                           @PathVariable String roomId,
                           @Valid @RequestBody SendMessageRequest request) {
        Room room = roomService.requireMember(roomId, user.getId());
        Message message = messageService.send(room, user, request.text());
        return MessageDto.from(message);
    }

    @DeleteMapping("/messages/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser User user, @PathVariable String messageId) {
        messageService.delete(user, messageId);
    }
}
