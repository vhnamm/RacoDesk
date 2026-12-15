package com.hnv.racodesk.catalog;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

/** languages / teachers / rooms / notifications trên dữ liệu mẫu thật; dữ liệu tạm tự xóa sau mỗi test. */
@SpringBootTest
@AutoConfigureMockMvc
class CatalogIntegrationTest {

    private static final String PASSWORD = "Passw0rd!x";
    private static final Pattern ACCESS = Pattern.compile("\"accessToken\":\"([^\"]+)\"");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;

    private String tag;
    private String studentEmail;
    private String staffEmail;

    @BeforeEach
    void setUp() {
        tag = String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits())).substring(0, 8);
        studentEmail = "cattest-s-" + tag + "@example.test";
        staffEmail = "cattest-n-" + tag + "@example.test";
        insertUser("HVT" + tag, studentEmail, "08" + tag, "STUDENT");
        insertUser("NVT" + tag, staffEmail, "07" + tag, "STAFF");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from notifications where title like ?", "cattest-" + tag + "%");
        jdbc.update("delete from teachers where email = ?", "cattest-" + tag + "@example.test");
        jdbc.update("delete from refresh_tokens where user_id in (select id from users where email like ?)", "cattest-%-" + tag + "@%");
        jdbc.update("delete from users where email like ?", "cattest-%-" + tag + "@%");
    }

    private void insertUser(String code, String email, String phone, String role) {
        jdbc.update("insert into users (code, full_name, email, phone, password_hash, role, is_active) "
                + "values (?, 'Cat Test', ?, ?, ?, ?, 1)", code, email, phone, passwordEncoder.encode(PASSWORD), role);
    }

    private String token(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifier\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Matcher m = ACCESS.matcher(body);
        if (!m.find()) throw new AssertionError("không có accessToken");
        return "Bearer " + m.group(1);
    }

    @Test
    void languages_arePublicAndOrderedWithLevels() throws Exception {
        mvc.perform(get("/api/languages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$.data[0].code").value("EN"))
                .andExpect(jsonPath("$.data[0].levels.length()", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.data[0].levels[0].sortOrder").value(1))
                .andExpect(jsonPath("$.data[0].levels[1].sortOrder").value(2))
                .andExpect(jsonPath("$.data[1].code").value("JA"));
    }

    @Test
    void teachers_onlyStaff_andOnlyActive() throws Exception {
        jdbc.update("insert into teachers (full_name, email, is_active) values (?, ?, 0)",
                "cattest-" + tag + " Đã nghỉ", "cattest-" + tag + "@example.test");

        mvc.perform(get("/api/admin/teachers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/teachers").header("Authorization", token(studentEmail)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/teachers/options").header("Authorization", token(staffEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(8)))
                .andExpect(jsonPath("$.data[*].fullName", not(hasItem("cattest-" + tag + " Đã nghỉ"))));
    }

    @Test
    void rooms_onlyStaff_includeOnlineFlag() throws Exception {
        mvc.perform(get("/api/admin/rooms").header("Authorization", token(studentEmail)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/rooms").header("Authorization", token(staffEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$.data[?(@.name=='Online (Zoom)')].online").value(hasItem(true)))
                .andExpect(jsonPath("$.data[0].capacity").isNumber());
    }

    @Test
    void notifications_newestFirst_isNewWithin7Days_andPaged() throws Exception {
        // Clock dev cố định 2026-12-14: 1 ngày trước là mới, 30 ngày trước thì không.
        jdbc.update("insert into notifications (title, content, published_at) values (?, 'x', '2026-12-13 09:00:00')",
                "cattest-" + tag + " moi");
        jdbc.update("insert into notifications (title, content, published_at) values (?, 'x', '2026-11-14 09:00:00')",
                "cattest-" + tag + " cu");

        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());

        String auth = token(studentEmail);
        mvc.perform(get("/api/notifications?size=100").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.title=='cattest-" + tag + " moi')].isNew").value(hasItem(true)))
                .andExpect(jsonPath("$.data.content[?(@.title=='cattest-" + tag + " cu')].isNew").value(hasItem(false)));

        mvc.perform(get("/api/notifications?page=0&size=2&sort=title,asc").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(2))
                .andExpect(jsonPath("$.data.page.size").value(2))
                .andExpect(jsonPath("$.data.page.totalElements", greaterThanOrEqualTo(5)))
                // sort của client bị bỏ qua: luôn mới nhất trước
                .andExpect(jsonPath("$.data.content[0].publishedAt").value("2026-12-13T09:00:00"));

        mvc.perform(get("/api/notifications?size=1000").header("Authorization", auth))
                .andExpect(jsonPath("$.data.page.size").value(100));
    }
}
