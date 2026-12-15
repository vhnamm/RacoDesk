package com.hnv.racodesk.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Nền cho test luồng trên DB thật. Mọi dữ liệu tạm có tag riêng (user flw-*-tag, lớp FL+tag...) và tự xóa:
 * đơn đăng ký → lớp → token → user.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class FlowTestBase {

    protected static final String PASSWORD = "Passw0rd!x";
    private static final Pattern ACCESS = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ID = Pattern.compile("\"id\":(\\d+)");

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected PasswordEncoder passwordEncoder;

    protected String tag;
    protected String staff;
    protected String student;
    protected long studentId;
    protected long staffId;

    @BeforeEach
    void baseSetUp() throws Exception {
        tag = String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits())).substring(0, 8);
        staffId = insertUser("NVF" + tag, email("n"), "07" + tag, "STAFF");
        studentId = insertUser("HVF" + tag, email("s"), "08" + tag, "STUDENT");
        staff = token(email("n"));
        student = token(email("s"));
    }

    @AfterEach
    void baseCleanUp() {
        jdbc.update("delete from registrations where class_id in (select id from classes where code like ?)", "FL" + tag + "%");
        jdbc.update("delete from registrations where student_id in (select id from users where email like ?)", "flw-%-" + tag + "@%");
        jdbc.update("delete from classes where code like ?", "FL" + tag + "%");
        jdbc.update("delete from refresh_tokens where user_id in (select id from users where email like ?)", "flw-%-" + tag + "@%");
        jdbc.update("delete from users where email like ?", "flw-%-" + tag + "@%");
    }

    protected String email(String who) {
        return "flw-" + who + "-" + tag + "@example.test";
    }

    protected long insertUser(String code, String email, String phone, String role) {
        jdbc.update("insert into users (code, full_name, email, phone, password_hash, role, is_active) "
                + "values (?, 'Flow Test', ?, ?, ?, ?, 1)", code, email, phone, passwordEncoder.encode(PASSWORD), role);
        return jdbc.queryForObject("select id from users where email = ?", Long.class, email);
    }

    protected String token(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Matcher m = ACCESS.matcher(body);
        if (!m.find()) throw new AssertionError("không có accessToken");
        return "Bearer " + m.group(1);
    }

    protected static long idOf(String json) {
        Matcher m = ID.matcher(json);
        if (!m.find()) throw new AssertionError("không có id trong: " + json);
        return Long.parseLong(m.group(1));
    }

    protected static String body(ResultActions a) throws Exception {
        return a.andReturn().getResponse().getContentAsString();
    }

    /** Tạo lớp qua API nhân viên (năm 2035: chưa khai giảng, không đụng lịch dữ liệu mẫu). */
    protected long createClass(String suffix, int teacher, int room, int max, String days, String from, String to)
            throws Exception {
        String json = "{\"code\":\"FL" + tag + suffix + "\",\"courseId\":1,\"teacherId\":" + teacher + ",\"roomId\":" + room
                + ",\"startDate\":\"2035-01-01\",\"maxStudents\":" + max + ",\"daysOfWeek\":" + days
                + ",\"startTime\":\"" + from + "\",\"endTime\":\"" + to + "\"}";
        return idOf(body(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/admin/classes").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())));
    }
}
