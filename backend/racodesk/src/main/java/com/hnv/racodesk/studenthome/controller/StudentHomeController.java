package com.hnv.racodesk.studenthome.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.studenthome.dto.DayScheduleDto;
import com.hnv.racodesk.studenthome.dto.StudentClassDto;
import com.hnv.racodesk.studenthome.dto.SummaryDto;
import com.hnv.racodesk.studenthome.service.StudentHomeService;
import com.hnv.racodesk.user.entity.User;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/home")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentHomeController {
    private final StudentHomeService studentHomeService;

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<SummaryDto>> summary(@AuthenticationPrincipal User student) {
        return ResponseEntity.ok(ApiResponse.ok(studentHomeService.summary(student.getId())));
    }

    @GetMapping("/classes")
    public ResponseEntity<ApiResponse<List<StudentClassDto>>> classes(@AuthenticationPrincipal User student,
                                                                      @RequestParam(defaultValue = "ONGOING") String tab) {
        return ResponseEntity.ok(ApiResponse.ok(studentHomeService.classes(student.getId(), tab)));
    }

    @GetMapping("/schedule")
    public ResponseEntity<ApiResponse<List<DayScheduleDto>>> schedule(@AuthenticationPrincipal User student,
                                                                      @RequestParam String month) {
        return ResponseEntity.ok(ApiResponse.ok(studentHomeService.schedule(student.getId(), month)));
    }
}
