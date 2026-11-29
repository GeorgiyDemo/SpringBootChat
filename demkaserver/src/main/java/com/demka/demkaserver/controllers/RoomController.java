package com.demka.demkaserver.controllers;

import com.demka.demkaserver.dto.AddMemberRequest;
import com.demka.demkaserver.dto.CreateRoomRequest;
import com.demka.demkaserver.dto.RoomDto;
import com.demka.demkaserver.dto.UserDto;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.security.CurrentUser;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Комнаты и их участники.
 */
@Tag(name = "Rooms")
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    public List<RoomDto> list(@CurrentUser User user) {
        return roomService.listForUser(user.getId()).stream()
                .map(RoomDto::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomDto create(@CurrentUser User user,
                          @Valid @RequestBody CreateRoomRequest request) {
        Room room = roomService.create(user, request.name(), request.memberIds());
        return RoomDto.from(room);
    }

    @GetMapping("/{roomId}")
    public RoomDto get(@CurrentUser User user, @PathVariable String roomId) {
        return RoomDto.from(roomService.requireMember(roomId, user.getId()));
    }

    @DeleteMapping("/{roomId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser User user, @PathVariable String roomId) {
        roomService.delete(user, roomId);
    }

    @GetMapping("/{roomId}/members")
    public List<UserDto> members(@CurrentUser User user, @PathVariable String roomId) {
        Room room = roomService.requireMember(roomId, user.getId());
        return roomService.listMembers(room).stream()
                .map(UserDto::from)
                .toList();
    }

    @PostMapping("/{roomId}/members")
    public RoomDto addMember(@CurrentUser User user,
                             @PathVariable String roomId,
                             @Valid @RequestBody AddMemberRequest request) {
        return RoomDto.from(roomService.addMember(user, roomId, request.userId()));
    }

    @DeleteMapping("/{roomId}/members/{userId}")
    public RoomDto removeMember(@CurrentUser User user,
                                @PathVariable String roomId,
                                @PathVariable String userId) {
        return RoomDto.from(roomService.removeMember(user, roomId, userId));
    }
}
