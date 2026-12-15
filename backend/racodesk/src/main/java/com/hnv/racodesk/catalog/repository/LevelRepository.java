package com.hnv.racodesk.catalog.repository;

import com.hnv.racodesk.catalog.entity.Level;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LevelRepository extends JpaRepository<Level, Long> {

    /** Một truy vấn lấy mọi trình độ kèm ngôn ngữ (tránh N+1), đã sắp theo sort_order. */
    @Query("select l from Level l join fetch l.language lg order by lg.sortOrder, l.sortOrder")
    List<Level> findAllWithLanguage();
}
