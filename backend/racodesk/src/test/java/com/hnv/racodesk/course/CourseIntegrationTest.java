package com.hnv.racodesk.course;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Khóa học trên dữ liệu mẫu thật (9 khóa); dữ liệu tạm tự xóa sau mỗi test. */
@SpringBootTest
@AutoConfigureMockMvc
class CourseIntegrationTest {

    private static final String PASSWORD = "Passw0rd!x";
    private static final Pattern ACCESS = Pattern.compile("\"accessToken\":\"([^\"]+)\"");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;

    private String tag;
    private String code;
    private String studentEmail;
    private String staffEmail;
    private String staff;

    @BeforeEach
    void setUp() throws Exception {
        tag = String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits())).substring(0, 8);
        code = "CTEST-" + tag;
        studentEmail = "coutest-s-" + tag + "@example.test";
        staffEmail = "coutest-n-" + tag + "@example.test";
        insertUser("HVC" + tag, studentEmail, "08" + tag, "STUDENT");
        insertUser("NVC" + tag, staffEmail, "07" + tag, "STAFF");
        staff = token(staffEmail);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from classes where code = ?", "CT" + tag);
        jdbc.update("delete from courses where code like ?", "CTEST-" + tag + "%");
        jdbc.update("delete from refresh_tokens where user_id in (select id from users where email like ?)", "coutest-%-" + tag + "@%");
        jdbc.update("delete from users where email like ?", "coutest-%-" + tag + "@%");
    }

    private void insertUser(String c, String email, String phone, String role) {
        jdbc.update("insert into users (code, full_name, email, phone, password_hash, role, is_active) "
                + "values (?, 'Course Test', ?, ?, ?, ?, 1)", c, email, phone, passwordEncoder.encode(PASSWORD), role);
    }

    private String token(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifier\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Matcher m = ACCESS.matcher(body);
        if (!m.find()) throw new AssertionError("không có accessToken");
        return "Bearer " + m.group(1);
    }

    private static String courseJson(String code, String name, Integer languageId, int levelId, int months,
                                     int sessions, String fee) {
        return "{\"code\":\"" + code + "\",\"name\":\"" + name + "\",\"languageId\":" + languageId
                + ",\"levelId\":" + levelId + ",\"durationMonths\":" + months + ",\"totalSessions\":" + sessions
                + ",\"format\":\"OFFLINE\",\"defaultMaxStudents\":20,\"fee\":" + fee + ",\"description\":\"mô tả\"}";
    }

    private ResultActions create(String body) throws Exception {
        return mvc.perform(post("/api/admin/courses").header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long createValid() throws Exception {
        String res = create(courseJson(code.toLowerCase(), "Khóa test " + tag, 1, 3, 3, 24, "4500000"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(res);
        assertThat(m.find()).isTrue();
        return Long.parseLong(m.group(1));
    }

    // ------------------------------------------------------------------ công khai

    @Test
    void publicList_isOpenToEveryoneAndCountsOpenClasses() throws Exception {
        mvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page.totalElements").value(9))
                .andExpect(jsonPath("$.data.content[0].languageName").exists())
                .andExpect(jsonPath("$.data.content[0].levelName").exists());

        Integer expected = jdbc.queryForObject("select count(*) from classes where course_id = 1 and is_open = 1 "
                + "and start_date > '2026-12-14' and confirmed_count < max_students", Integer.class);
        mvc.perform(get("/api/courses?keyword=ielts"))
                .andExpect(jsonPath("$.data.page.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].code").value("ENG-IELTS-65"))
                .andExpect(jsonPath("$.data.content[0].openClassCount").value(expected));
    }

    @Test
    void publicList_filters() throws Exception {
        mvc.perform(get("/api/courses?languageId=2")).andExpect(jsonPath("$.data.page.totalElements").value(3))
                .andExpect(jsonPath("$.data.content[*].code", everyItem(startsWith("JPN"))));
        mvc.perform(get("/api/courses?format=ONLINE")).andExpect(jsonPath("$.data.page.totalElements").value(2));
        mvc.perform(get("/api/courses?durationMonths=4")).andExpect(jsonPath("$.data.page.totalElements").value(4));
        mvc.perform(get("/api/courses?feeMin=5000000")).andExpect(jsonPath("$.data.page.totalElements").value(2));
        mvc.perform(get("/api/courses?feeMax=3000000")).andExpect(jsonPath("$.data.page.totalElements").value(1));
        mvc.perform(get("/api/courses?feeMin=3500000&feeMax=3600000")).andExpect(jsonPath("$.data.page.totalElements").value(2));
        mvc.perform(get("/api/courses?languageId=2&format=ONLINE&keyword=n2"))
                .andExpect(jsonPath("$.data.page.totalElements").value(1)).andExpect(jsonPath("$.data.content[0].code").value("JPN-N2"));
        mvc.perform(get("/api/courses?hasOpenClass=true")).andExpect(status().isOk());
        // ký tự LIKE bị escape: "%" không khớp mọi khóa
        mvc.perform(get("/api/courses?keyword=%25")).andExpect(jsonPath("$.data.page.totalElements").value(0));
        mvc.perform(get("/api/courses?keyword=_")).andExpect(jsonPath("$.data.page.totalElements").value(0));
    }

    @Test
    void publicList_pagingSortingAndBadInput() throws Exception {
        mvc.perform(get("/api/courses?size=2&page=1&sort=fee,desc"))
                .andExpect(jsonPath("$.data.content.length()").value(2))
                .andExpect(jsonPath("$.data.page.number").value(1))
                .andExpect(jsonPath("$.data.page.totalPages").value(5));
        mvc.perform(get("/api/courses?sort=fee,desc&size=1")).andExpect(jsonPath("$.data.content[0].code").value("GER-A2"));
        mvc.perform(get("/api/courses?size=1000")).andExpect(jsonPath("$.data.page.size").value(100));

        mvc.perform(get("/api/courses?sort=password")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/courses?feeMin=9&feeMax=1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/courses?languageId=2&levelId=3")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("LEVEL_LANGUAGE_MISMATCH"));
        mvc.perform(get("/api/courses?format=NOPE")).andExpect(status().isBadRequest());
    }

    @Test
    void publicDetail() throws Exception {
        mvc.perform(get("/api/courses/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("ENG-IELTS-65"))
                .andExpect(jsonPath("$.data.totalSessions").value(24))
                .andExpect(jsonPath("$.data.languageName").exists());
        mvc.perform(get("/api/courses/999999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    // ------------------------------------------------------------------ nhân viên

    @Test
    void admin_requiresStaffRole() throws Exception {
        mvc.perform(get("/api/admin/courses")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/courses").header("Authorization", token(studentEmail)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/courses").header("Authorization", token(studentEmail))
                .contentType(MediaType.APPLICATION_JSON).content(courseJson(code, "x", 1, 3, 3, 24, "1000")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/courses?keyword=ielts").header("Authorization", staff))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].classCount").value(4));
    }

    @Test
    void admin_createValidatesInput() throws Exception {
        createValid();
        // trùng mã (khác hoa thường)
        create(courseJson(code, "Khác", 1, 3, 3, 24, "4500000")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_CODE_EXISTS"));
        // trình độ không thuộc ngôn ngữ
        create(courseJson(code + "B", "x", 2, 3, 3, 24, "4500000")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("LEVEL_LANGUAGE_MISMATCH"));
        create(courseJson(code + "B", "x", 1, 999, 3, 24, "4500000")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("levelId"));
        create(courseJson(code + "B", "x", 1, 3, 0, 24, "4500000")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("durationMonths"));
        create(courseJson(code + "B", "x", 1, 3, 61, 24, "4500000")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("durationMonths"));
        // số tháng bất kỳ trong 1..60 đều được (vd 5 tháng)
        create(courseJson(code + "C", "5 tháng", 1, 3, 5, 24, "4500000")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.durationMonths").value(5));
        create(courseJson(code + "B", "x", 1, 3, 3, 24, "1500.5")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("fee"));
        create(courseJson(code + "B", "x", 1, 3, 3, 24, "4500500")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("fee"));
        create(courseJson(code + "B", "x", 1, 3, 3, 201, "4500000")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("totalSessions"));
        create(courseJson("a b", "x", 1, 3, 3, 24, "4500000")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("code"));
        create(courseJson(code + "B", "x", 1, 3, 3, 24, "100000001")).andExpect(status().isBadRequest());
    }

    @Test
    void admin_createdCourseIsNormalizedAndShownToStudents() throws Exception {
        long id = createValid();
        mvc.perform(get("/api/admin/courses/" + id).header("Authorization", staff))
                .andExpect(jsonPath("$.data.code").value(code)) // đã chuẩn hóa chữ hoa
                .andExpect(jsonPath("$.data.classCount").value(0));
        mvc.perform(get("/api/courses?keyword=" + tag)).andExpect(jsonPath("$.data.page.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].openClassCount").value(0));
    }

    @Test
    void admin_updateLocksSessionsAndLevelOnceCourseHasClasses() throws Exception {
        long id = createValid();
        String put = courseJson(code, "Tên mới", 1, 3, 4, 24, "5000000");
        mvc.perform(put("/api/admin/courses/" + id).header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content(put)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Tên mới")).andExpect(jsonPath("$.data.durationMonths").value(4));

        jdbc.update("insert into classes (code, course_id, teacher_id, room_id, start_date, end_date, max_students, "
                + "confirmed_count, is_open, version) values (?, ?, 1, 1, '2027-02-01', '2027-04-30', 20, 0, 1, 0)",
                "CT" + tag, id);

        // đổi số buổi / trình độ -> bị chặn
        mvc.perform(put("/api/admin/courses/" + id).header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content(courseJson(code, "Tên mới", 1, 3, 4, 30, "5000000")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_LOCKED_FIELDS"));
        mvc.perform(put("/api/admin/courses/" + id).header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content(courseJson(code, "Tên mới", 1, 2, 4, 24, "5000000")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_LOCKED_FIELDS"));
        // đổi tên / học phí / hình thức vẫn được
        mvc.perform(put("/api/admin/courses/" + id).header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content(courseJson(code, "Tên lần 3", 1, 3, 4, 24, "5500000")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.classCount").value(1));
        // lớp mới mở ở tương lai nên khóa có 1 lớp đang nhận đăng ký
        mvc.perform(get("/api/courses/" + id)).andExpect(jsonPath("$.data.openClassCount").value(1));
        // trùng mã với khóa khác
        mvc.perform(put("/api/admin/courses/" + id).header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content(courseJson("ENG-TOEIC-650", "x", 1, 3, 4, 24, "5500000")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_CODE_EXISTS"));
        mvc.perform(put("/api/admin/courses/999999").header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content(put)).andExpect(status().isNotFound());
    }

    @Test
    void admin_deleteIsBlockedByClasses_thenSoftDeletes_andCodeStaysReserved() throws Exception {
        long id = createValid();
        jdbc.update("insert into classes (code, course_id, teacher_id, room_id, start_date, end_date, max_students, "
                + "confirmed_count, is_open, version) values (?, ?, 1, 1, '2027-02-01', '2027-04-30', 20, 0, 1, 0)",
                "CT" + tag, id);

        mvc.perform(delete("/api/admin/courses/" + id).header("Authorization", staff))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("COURSE_HAS_CLASSES"))
                .andExpect(jsonPath("$.message", containsString("1 lớp")));

        jdbc.update("delete from classes where code = ?", "CT" + tag);
        mvc.perform(delete("/api/admin/courses/" + id).header("Authorization", staff)).andExpect(status().isOk());

        // xóa mềm: ẩn khỏi mọi API nhưng dòng vẫn còn trong DB
        Integer deleted = jdbc.queryForObject("select is_deleted from courses where id = ?", Integer.class, id);
        assertThat(deleted).isEqualTo(1);
        mvc.perform(get("/api/courses/" + id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/courses/" + id).header("Authorization", staff)).andExpect(status().isNotFound());
        mvc.perform(get("/api/courses?keyword=" + tag)).andExpect(jsonPath("$.data.page.totalElements").value(0));
        mvc.perform(get("/api/admin/courses?size=100").header("Authorization", staff))
                .andExpect(jsonPath("$.data.content[*].code", not(hasItem(code))));
        mvc.perform(delete("/api/admin/courses/" + id).header("Authorization", staff)).andExpect(status().isNotFound());

        // mã vẫn bị giữ chỗ (UNIQUE tính cả khóa đã xóa mềm)
        create(courseJson(code, "Tạo lại", 1, 3, 3, 24, "4500000")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_CODE_EXISTS"));
    }
}
