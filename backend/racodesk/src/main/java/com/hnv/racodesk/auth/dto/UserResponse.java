package com.hnv.racodesk.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.user.entity.Role;
import com.hnv.racodesk.user.entity.User;

@Getter
@AllArgsConstructor
public class UserResponse {

    private Long id;

    private String code;

    private String fullName;

    private String email;

    private String phone;

    private Role role;

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getCode(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole());
    }
}
