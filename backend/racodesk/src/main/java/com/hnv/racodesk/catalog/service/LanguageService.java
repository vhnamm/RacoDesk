package com.hnv.racodesk.catalog.service;

import com.hnv.racodesk.catalog.dto.LanguageDto;
import java.util.List;

public interface LanguageService {
    /** Mọi ngôn ngữ kèm trình độ, sắp theo sort_order. */
    List<LanguageDto> getAllWithLevels();
}
