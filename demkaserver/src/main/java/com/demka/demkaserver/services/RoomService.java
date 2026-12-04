package com.demka.demkaserver.services;

import com.demka.demkaserver.entities.Message;
import com.demka.demkaserver.entities.Room;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.errors.ApiException;
import com.demka.demkaserver.repos.MessageRepository;
import com.demka.demkaserver.repos.RoomRepository;
import com.demka.demkaserver.repos.UserRepository;
import com.demka.demkaserver.utils.TimeUtil;
import com.demka.demkaserver.utils.UUIDUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Создание комнат, участники и проверка прав.
 */
@Service
@RequiredArgsConstructor
public class RoomService {

    private static final int MAX_MEMBERS = 100;

    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final RoomEventService roomEventService;

    public List<Room> listForUser(String userId) {
        return roomRepository.findByUsersContainingOrderByTimeCreatedDesc(userId);
    }

    public Room create(User creator, String name, List<String> memberIds) {
        Set<String> allMemberIds = new LinkedHashSet<>();
        allMemberIds.add(creator.getId());
        if (memberIds != null) {
            allMemberIds.addAll(memberIds);
        }
        if (allMemberIds.size() > MAX_MEMBERS) {
            throw ApiException.badRequest("ROOM_FULL", "В комнате может быть не больше " + MAX_MEMBERS + " участников");
        }

        List<User> foundMembers = userRepository.findByIdIn(allMemberIds);
        if (foundMembers.size() != allMemberIds.size()) {
            Set<String> foundIds = new LinkedHashSet<>();
            foundMembers.forEach(member -> foundIds.add(member.getId()));
            allMemberIds.removeAll(foundIds);
            throw ApiException.badRequest(
                    "USER_NOT_FOUND",
                    "Пользователи не найдены: " + String.join(", ", allMemberIds)
            );
        }

        Room room = new Room();
        room.setId(UUIDUtil.newId());
        room.setName(name.trim());
        room.setCreatorId(creator.getId());
        room.setUsers(new ArrayList<>(allMemberIds));
        room.setTimeCreated(TimeUtil.now());
        Room savedRoom = roomRepository.save(room);

        for (String memberId : savedRoom.getUsers()) {
            if (!memberId.equals(creator.getId())) {
                roomEventService.memberAdded(savedRoom, memberId);
            }
        }
        return savedRoom;
    }

    public Room requireMember(String roomId, String userId) {
        Room room = requireRoom(roomId);
        if (room.getUsers() == null || !room.getUsers().contains(userId)) {
            throw ApiException.forbidden("Вы не являетесь участником этой комнаты");
        }
        return room;
    }

    public Room requireCreator(String roomId, String userId) {
        Room room = requireRoom(roomId);
        if (!room.getCreatorId().equals(userId)) {
            throw ApiException.forbidden("Это действие доступно только создателю комнаты");
        }
        return room;
    }

    public Room addMember(User requester, String roomId, String userId) {
        Room room = requireCreator(roomId, requester.getId());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "Пользователь не найден"));

        if (room.getUsers().contains(user.getId())) {
            throw ApiException.conflict("ALREADY_MEMBER", "Пользователь уже состоит в комнате");
        }
        if (room.getUsers().size() >= MAX_MEMBERS) {
            throw ApiException.badRequest("ROOM_FULL", "В комнате уже " + MAX_MEMBERS + " участников");
        }

        roomRepository.addUser(room.getId(), user.getId());
        Room updated = requireRoom(room.getId());
        roomEventService.memberAdded(updated, user.getId());
        return updated;
    }

    public Room removeMember(User requester, String roomId, String userId) {
        Room room = requireCreator(roomId, requester.getId());

        if (room.getCreatorId().equals(userId)) {
            throw ApiException.badRequest("CANNOT_REMOVE_CREATOR", "Нельзя удалить создателя из комнаты");
        }
        if (!room.getUsers().contains(userId)) {
            throw ApiException.notFound("MEMBER_NOT_FOUND", "Пользователь не состоит в комнате");
        }

        roomRepository.removeUser(room.getId(), userId);
        Room updated = requireRoom(room.getId());
        roomEventService.memberRemoved(updated, userId);
        return updated;
    }

    public void delete(User requester, String roomId) {
        Room room = requireCreator(roomId, requester.getId());
        messageRepository.deleteByRoomId(room.getId());
        roomRepository.delete(room);
        roomEventService.roomDeleted(room);
    }

    /**
     * Обновляет денормализованное последнее сообщение для списка чатов.
     */
    public void recordLastMessage(Room room, Message message) {
        roomRepository.updateLastMessage(
                room.getId(),
                message.getTimeCreated(),
                message.getText(),
                message.getUserName()
        );
    }

    public void clearLastMessage(String roomId, Long expectedLastMessageAt) {
        roomRepository.clearLastMessage(roomId, expectedLastMessageAt);
    }

    public List<User> listMembers(Room room) {
        Map<String, User> membersById = new LinkedHashMap<>();
        userRepository.findByIdIn(room.getUsers()).forEach(user -> membersById.put(user.getId(), user));

        List<User> result = new ArrayList<>();
        for (String userId : room.getUsers()) {
            User member = membersById.get(userId);
            if (member != null) {
                result.add(member);
            }
        }
        return result;
    }

    private Room requireRoom(String roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> ApiException.notFound("ROOM_NOT_FOUND", "Комната не найдена"));
    }
}
