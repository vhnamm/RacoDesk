package com.hnv.racodesk.catalog.service.impl;

import com.hnv.racodesk.catalog.dto.LanguageDto;
import com.hnv.racodesk.catalog.dto.LevelDto;
import com.hnv.racodesk.catalog.entity.Level;
import com.hnv.racodesk.catalog.repository.LanguageRepository;
import com.hnv.racodesk.catalog.repository.LevelRepository;
import com.hnv.racodesk.catalog.service.LanguageService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LanguageServiceImpl implements LanguageService {
    private final LanguageRepository languageRepository;
    private final LevelRepository levelRepository;

    @Override
    @Transactional(readOnly = true)
    public List<LanguageDto> getAllWithLevels() {
        Map<Long, List<LevelDto>> levelsByLanguage = new LinkedHashMap<>();
        for (Level level : levelRepository.findAllWithLanguage()) {
            levelsByLanguage.computeIfAbsent(level.getLanguage().getId(), id -> new ArrayList<>())
                    .add(LevelDto.from(level));
        }
        // Lấy từ bảng languages để ngôn ngữ chưa có trình độ nào vẫn xuất hiện (levels = []).
        return languageRepository.findAllByOrderBySortOrderAsc().stream()
                .map(l -> new LanguageDto(l.getId(), l.getCode(), l.getName(),
                        levelsByLanguage.getOrDefault(l.getId(), List.of())))
                .toList();
    }
}
