package com.hnv.racodesk.teacher.repository;

import com.hnv.racodesk.teacher.entity.Teacher;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeacherRepository extends JpaRepository<Teacher, Long>, JpaSpecificationExecutor<Teacher> {

    /** Email là UNIQUE (không phân biệt hoa thường theo collation của DB). */
    boolean existsByEmailAndIdNot(String email, Long id);

    List<Teacher> findAllByActiveTrueOrderByFullNameAsc();

    /** SELECT ... FOR UPDATE: 2 nhân viên cùng tạo lớp cho một teacher phải xếp hàng, người sau thấy lớp của người trước. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Teacher t where t.id = :id")
    Optional<Teacher> findByIdForUpdate(@Param("id") Long id);
}
