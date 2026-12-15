package com.hnv.racodesk.clazz.repository;

import com.hnv.racodesk.clazz.entity.ClassEntity;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClassRepository extends JpaRepository<ClassEntity, Long>, JpaSpecificationExecutor<ClassEntity> {

    long countByCourseId(Long courseId);

    long countByTeacherId(Long teacherId);

    /** Mỗi dòng: [teacherId, tổng số lớp]. */
    @Query("select c.teacher.id, count(c) from ClassEntity c where c.teacher.id in :ids group by c.teacher.id")
    List<Object[]> countByTeacher(@Param("ids") Collection<Long> ids);

    /** Số lớp đang nhận đăng ký của mỗi khóa: MỘT truy vấn gộp cho cả trang (tránh N+1). */
    @Query("""
            select c.course.id as courseId, count(c) as total from ClassEntity c
            where c.course.id in :ids and c.open = true and c.startDate > :today
              and c.confirmedCount < c.maxStudents
            group by c.course.id
            """)
    List<CourseCount> countAcceptingByCourse(@Param("ids") Collection<Long> ids, @Param("today") LocalDate today);

    /** Tổng số lớp (mọi trạng thái) của mỗi khóa. */
    @Query("""
            select c.course.id as courseId, count(c) as total from ClassEntity c
            where c.course.id in :ids
            group by c.course.id
            """)
    List<CourseCount> countByCourse(@Param("ids") Collection<Long> ids);


    /** Danh sách cho nhân viên: nạp khóa + giảng viên + phòng cùng lúc (lịch học nạp theo lô). */
    @Override
    @EntityGraph(attributePaths = {"course", "course.level", "course.level.language", "teacher", "room"})
    Page<ClassEntity> findAll(Specification<ClassEntity> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"course", "course.level", "course.level.language", "teacher", "room", "schedules"})
    Optional<ClassEntity> findWithDetailsById(Long id);

    /** Lớp đang mở nhận đăng ký (chưa khai giảng) của một khóa, khai giảng sớm nhất trước. */
    @EntityGraph(attributePaths = {"course", "course.level", "course.level.language", "teacher", "room"})
    List<ClassEntity> findByCourseIdAndOpenTrueAndStartDateAfterOrderByStartDateAscIdAsc(Long courseId, LocalDate today);

    boolean existsByCodeAndIdNot(String code, Long id);

    /** Lớp cùng giảng viên có khoảng ngày giao nhau (nạp kèm lịch học để so khung giờ trong bộ nhớ). */
    @EntityGraph(attributePaths = {"schedules"})
    @Query("""
            select distinct c from ClassEntity c
            where c.teacher.id = :teacherId and c.id <> :excludeId
              and c.startDate <= :end and c.endDate >= :start
            """)
    List<ClassEntity> findTeacherCandidates(@Param("teacherId") Long teacherId, @Param("excludeId") Long excludeId,
                                            @Param("start") LocalDate start, @Param("end") LocalDate end);

    @EntityGraph(attributePaths = {"schedules"})
    @Query("""
            select distinct c from ClassEntity c
            where c.room.id = :roomId and c.id <> :excludeId
              and c.startDate <= :end and c.endDate >= :start
            """)
    List<ClassEntity> findRoomCandidates(@Param("roomId") Long roomId, @Param("excludeId") Long excludeId,
                                         @Param("start") LocalDate start, @Param("end") LocalDate end);
}
