package com.demka.demkaserver.entities;

/**
 * Тип события комнаты для long polling.
 */
public enum RoomEventType {
    ROOM_DELETED,
    MEMBER_ADDED,
    MEMBER_REMOVED
}
