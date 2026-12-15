package com.hnv.racodesk.user.service;

import com.hnv.racodesk.user.dto.ProfileDto;
import com.hnv.racodesk.user.dto.ProfileUpdateRequest;
import com.hnv.racodesk.user.dto.StudentDetailDto;
import com.hnv.racodesk.user.dto.StudentListDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {

    ProfileDto getProfile(Long userId);

    ProfileDto updateProfile(Long userId, ProfileUpdateRequest request);

    Page<StudentListDto> searchStudents(String keyword, Pageable pageable);

    StudentDetailDto studentDetail(Long studentId);
}
