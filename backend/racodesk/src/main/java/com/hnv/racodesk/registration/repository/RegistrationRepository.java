package com.hnv.racodesk.registration.repository;

import com.hnv.racodesk.registration.entity.Registration;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import java.util.Collection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistrationRepository extends JpaRepository<Registration, Long>, JpaSpecificationExecutor<Registration> {

    /** Mọi đơn (kể cả đã hủy / từ chối) của lớp, vì khóa ngoại chặn xóa lớp. */
    long countByClazzId(Long classId);

    long countByClazzIdAndStatus(Long classId, RegistrationStatus status);

    @Query("select r from Registration r join fetch r.student "
            + "where r.clazz.id = :classId and r.status in :statuses order by r.registeredAt, r.id")
    List<Registration> findByClassAndStatuses(@Param("classId") Long classId,
                                              @Param("statuses") Collection<RegistrationStatus> statuses);

    /** Đơn còn hiệu lực của một học viên trên một nhóm lớp (một truy vấn cho cả danh sách). */
    @Query("select r.clazz.id as classId, r.status as status from Registration r "
            + "where r.student.id = :studentId and r.clazz.id in :classIds and r.status in :statuses")
    List<ClassRegistrationStatus> findStatuses(@Param("studentId") Long studentId,
                                               @Param("classIds") Collection<Long> classIds,
                                               @Param("statuses") Collection<RegistrationStatus> statuses);

    boolean existsByStudentIdAndClazzIdAndStatusIn(Long studentId, Long classId, Collection<RegistrationStatus> statuses);

    long countByStudentIdAndStatus(Long studentId, RegistrationStatus status);

    @EntityGraph(attributePaths = {"clazz", "clazz.course", "clazz.course.level", "clazz.course.level.language", "clazz.teacher", "clazz.room"})
    Page<Registration> findByStudentIdAndStatusIn(Long studentId, Collection<RegistrationStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = {"clazz", "clazz.course", "clazz.course.level", "clazz.course.level.language", "clazz.teacher", "clazz.room"})
    Optional<Registration> findByIdAndStudentId(Long id, Long studentId);

    /** Toàn bộ đơn của một học viên (mọi trạng thái), mới nhất trước. */
    @EntityGraph(attributePaths = {"clazz", "clazz.course", "clazz.course.level", "clazz.course.level.language", "clazz.teacher", "clazz.room"})
    List<Registration> findByStudentIdOrderByRegisteredAtDescIdDesc(Long studentId);

    /** Danh sách cho nhân viên: nạp học viên + lớp + khóa trong một lần. */
    @Override
    @EntityGraph(attributePaths = {"student", "clazz", "clazz.course"})
    Page<Registration> findAll(Specification<Registration> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "clazz", "clazz.course"})
    Optional<Registration> findWithDetailsById(Long id);

    /** Đơn còn hiệu lực của học viên ở các lớp khác (kèm lịch học + khóa) để kiểm tra cảnh báo. */
    @EntityGraph(attributePaths = {"clazz", "clazz.course", "clazz.schedules"})
    @Query("select r from Registration r where r.student.id = :studentId and r.status in :statuses and r.clazz.id <> :classId")
    List<Registration> findActiveOthers(@Param("studentId") Long studentId, @Param("statuses") Collection<RegistrationStatus> statuses,
                                        @Param("classId") Long classId);

    /** Đơn của học viên có lớp giao với [from, to]: dùng cho trang chủ (lịch, lớp đang học). */
    @EntityGraph(attributePaths = {"clazz", "clazz.course", "clazz.course.level", "clazz.course.level.language", "clazz.teacher", "clazz.room", "clazz.schedules"})
    @Query("select distinct r from Registration r where r.student.id = :studentId and r.status in :statuses "
            + "and r.clazz.endDate >= :from and r.clazz.startDate <= :to order by r.clazz.startDate, r.id")
    List<Registration> findForHome(@Param("studentId") Long studentId, @Param("statuses") Collection<RegistrationStatus> statuses,
                                   @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select r.status as status, count(r) as total from Registration r group by r.status")
    List<StatusCount> countByStatus();

    @Query("select r.student.id as studentId, count(r) as total, "
            + "sum(case when r.status = com.hnv.racodesk.registration.entity.RegistrationStatus.CONFIRMED then 1L else 0L end) as active "
            + "from Registration r where r.student.id in :ids group by r.student.id")
    List<StudentCount> countByStudents(@Param("ids") Collection<Long> ids);
}
