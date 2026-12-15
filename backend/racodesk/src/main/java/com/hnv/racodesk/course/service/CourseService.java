package com.hnv.racodesk.course.service;

import com.hnv.racodesk.course.dto.AdminCourseDto;
import com.hnv.racodesk.course.dto.CourseDto;
import com.hnv.racodesk.course.dto.CourseRequest;
import com.hnv.racodesk.course.dto.CourseSearchRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CourseService {
    // --- học viên / công khai ---
    Page<CourseDto> search(CourseSearchRequest filter, Pageable pageable);

    CourseDto getById(Long id);

    // --- nhân viên ---
    Page<AdminCourseDto> adminSearch(CourseSearchRequest filter, Pageable pageable);

    AdminCourseDto adminGetById(Long id);

    AdminCourseDto create(CourseRequest request);

    AdminCourseDto update(Long id, CourseRequest request);

    /** Xóa mềm; còn lớp (bất kỳ) thì COURSE_HAS_CLASSES. */
    void delete(Long id);
}
