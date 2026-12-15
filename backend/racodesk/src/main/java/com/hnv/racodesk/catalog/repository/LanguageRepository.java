package com.hnv.racodesk.catalog.repository;

import com.hnv.racodesk.catalog.entity.Language;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LanguageRepository extends JpaRepository<Language, Long> {

    List<Language> findAllByOrderBySortOrderAsc();
}
