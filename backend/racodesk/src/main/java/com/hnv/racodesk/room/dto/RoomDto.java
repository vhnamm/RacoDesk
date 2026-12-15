package com.hnv.racodesk.room.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.room.entity.Room;

@Getter
@AllArgsConstructor
public class RoomDto {

    private Long id;

    private String name;

    private int capacity;

    private boolean online;

    public static RoomDto from(Room r) {
        return new RoomDto(r.getId(), r.getName(), r.getCapacity(), r.isOnline());
    }
}
