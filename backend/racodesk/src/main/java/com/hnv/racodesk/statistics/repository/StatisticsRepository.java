package com.hnv.racodesk.statistics.repository;

import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.statistics.dto.ClassStatRow;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface StatisticsRepository extends Repository<ClassEntity, Long> {

    @Query("""
            select new com.hnv.racodesk.statistics.dto.ClassStatRow(c.id, co.name, c.code, lg.name, lv.name, c.startDate,
                   sum(case when r.status = com.hnv.racodesk.registration.entity.RegistrationStatus.PENDING then 1L else 0L end),
                   c.confirmedCount, c.maxStudents, c.open)
            from ClassEntity c join c.course co join co.level lv join lv.language lg
            left join Registration r on r.clazz = c
            where (:languageId is null or lg.id = :languageId)
              and (:levelId is null or lv.id = :levelId)
              and (:startFrom is null or c.startDate >= :startFrom)
              and (:startTo is null or c.startDate <= :startTo)
            group by c.id, co.name, c.code, lg.name, lv.name, c.startDate, c.confirmedCount, c.maxStudents, c.open
            """)
    List<ClassStatRow> classStats(@Param("languageId") Long languageId, @Param("levelId") Long levelId,
                                  @Param("startFrom") LocalDate startFrom, @Param("startTo") LocalDate startTo);
}
