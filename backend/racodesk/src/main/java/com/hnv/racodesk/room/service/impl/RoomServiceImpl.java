package com.hnv.racodesk.room.service.impl;

import com.hnv.racodesk.room.dto.RoomDto;
import com.hnv.racodesk.room.repository.RoomRepository;
import com.hnv.racodesk.room.service.RoomService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {
    private final RoomRepository roomRepository;

    @Override
    @Transactional(readOnly = true)
    public List<RoomDto> getAll() {
        return roomRepository.findAllByOrderByNameAsc().stream().map(RoomDto::from).toList();
    }
}
