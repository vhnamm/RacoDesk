package com.hnv.racodesk.room.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.room.dto.RoomDto;
import com.hnv.racodesk.room.service.RoomService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/rooms")
@PreAuthorize("hasRole('STAFF')")
@RequiredArgsConstructor
public class AdminRoomController {
    private final RoomService roomService;

    /** Dropdown phòng học trong Modal lớp học (kèm sức chứa để FE cảnh báo sĩ số). */
    @GetMapping
    public ResponseEntity<ApiResponse<List<RoomDto>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok(roomService.getAll()));
    }
}
