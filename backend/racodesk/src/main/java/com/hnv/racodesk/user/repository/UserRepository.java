package com.hnv.racodesk.user.repository;

import com.hnv.racodesk.user.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<User> {

    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    /** Mã học viên lớn nhất (HV + số), dùng để sinh mã kế tiếp. */
    @Query("select max(u.code) from User u where u.code like 'HV%'")
    Optional<String> findMaxStudentCode();
}
