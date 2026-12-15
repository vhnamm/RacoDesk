package com.hnv.racodesk.teacher.service;

import com.hnv.racodesk.teacher.dto.AdminTeacherDto;
import com.hnv.racodesk.teacher.dto.TeacherDto;
import com.hnv.racodesk.teacher.dto.TeacherRequest;
import com.hnv.racodesk.teacher.dto.TeacherSearchRequest;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TeacherService {
    /** Giảng viên đang làm việc (đã nghỉ thì không được gán vào lớp mới). Dùng cho dropdown. */
    List<TeacherDto> getActiveTeachers();

    Page<AdminTeacherDto> search(TeacherSearchRequest filter, Pageable pageable);

    AdminTeacherDto getById(Long id);

    AdminTeacherDto create(TeacherRequest request);

    AdminTeacherDto update(Long id, TeacherRequest request);

    /** Chỉ xóa được khi chưa có lớp nào; muốn giữ lịch sử thì chuyển sang nghỉ việc (active = false). */
    void delete(Long id);
}
