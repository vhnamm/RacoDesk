package com.hnv.racodesk.course.repository;

import com.hnv.racodesk.course.entity.Course;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    /** Nạp luôn level + language để dựng DTO mà không phát sinh truy vấn phụ. */
    @Override
    @EntityGraph(attributePaths = {"level", "level.language"})
    Page<Course> findAll(Specification<Course> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"level", "level.language"})
    Optional<Course> findWithLevelById(Long id);

    /** Mã khóa là UNIQUE kể cả với khóa đã xóa mềm, nên phải đếm bằng SQL thuần (bỏ qua @SQLRestriction). */
    @Query(value = "select count(*) from courses where code = :code and id <> :excludeId", nativeQuery = true)
    long countByCodeIncludingDeleted(@Param("code") String code, @Param("excludeId") long excludeId);
}
