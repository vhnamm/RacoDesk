package com.hnv.racodesk.clazz.service;

import com.hnv.racodesk.clazz.dto.ClassDto;
import com.hnv.racodesk.clazz.dto.ClassRequest;
import com.hnv.racodesk.clazz.dto.ClassSearchRequest;
import com.hnv.racodesk.clazz.dto.ClassStudentDto;
import com.hnv.racodesk.clazz.dto.ConflictCheckRequest;
import com.hnv.racodesk.clazz.dto.ConflictDto;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ClassService {

    Page<ClassDto> search(ClassSearchRequest filter, Pageable pageable);

    ClassDto getById(Long id);

    ClassDto create(ClassRequest request);

    ClassDto update(Long id, ClassRequest request);

    void delete(Long id);

    ClassDto setOpen(Long id, boolean open);

    List<ConflictDto> checkConflicts(ConflictCheckRequest request);

    /** Học viên của lớp (đơn PENDING / CONFIRMED / COMPLETED). */
    List<ClassStudentDto> students(Long id);

    /** Lớp đang nhận đăng ký của một khóa (cho học viên). studentId null = chưa đăng nhập. */
    List<ClassDto> openClassesOfCourse(Long courseId, Long studentId);
}
