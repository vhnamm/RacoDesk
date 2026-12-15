package com.hnv.racodesk.clazz.controller;

import com.hnv.racodesk.clazz.dto.ClassDto;
import com.hnv.racodesk.clazz.dto.ClassRequest;
import com.hnv.racodesk.clazz.dto.ClassSearchRequest;
import com.hnv.racodesk.clazz.dto.ClassStudentDto;
import com.hnv.racodesk.clazz.dto.ConflictCheckRequest;
import com.hnv.racodesk.clazz.dto.ConflictDto;
import com.hnv.racodesk.clazz.dto.SetOpenRequest;
import com.hnv.racodesk.clazz.service.ClassService;
import com.hnv.racodesk.common.response.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/classes")
@PreAuthorize("hasRole('STAFF')")
@RequiredArgsConstructor
public class AdminClassController {
    private final ClassService classService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ClassDto>>> search(ClassSearchRequest filter, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(classService.search(filter, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ClassDto>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(classService.getById(id)));
    }

    @GetMapping("/{id}/students")
    public ResponseEntity<ApiResponse<List<ClassStudentDto>>> students(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(classService.students(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ClassDto>> create(@Valid @RequestBody ClassRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(classService.create(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ClassDto>> update(@PathVariable Long id, @Valid @RequestBody ClassRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(classService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        classService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PatchMapping("/{id}/open")
    public ResponseEntity<ApiResponse<ClassDto>> setOpen(@PathVariable Long id, @Valid @RequestBody SetOpenRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(classService.setOpen(id, request.getIsOpen())));
    }

    @PostMapping("/conflict-check")
    public ResponseEntity<ApiResponse<List<ConflictDto>>> conflictCheck(@Valid @RequestBody ConflictCheckRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(classService.checkConflicts(request)));
    }
}
