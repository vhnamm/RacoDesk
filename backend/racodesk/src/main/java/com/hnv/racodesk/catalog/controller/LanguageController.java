package com.hnv.racodesk.catalog.controller;

import com.hnv.racodesk.catalog.dto.LanguageDto;
import com.hnv.racodesk.catalog.service.LanguageService;
import com.hnv.racodesk.common.response.ApiResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/languages")
@RequiredArgsConstructor
public class LanguageController {
    private final LanguageService languageService;

    /** Công khai: dùng cho mọi bộ lọc Ngôn ngữ / Trình độ. */
    @GetMapping
    public ResponseEntity<ApiResponse<List<LanguageDto>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok(languageService.getAllWithLevels()));
    }
}
