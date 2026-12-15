package com.hnv.racodesk.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Luồng đăng nhập / JWT trên DB thật: tạo 1 học viên tạm (email ngẫu nhiên) rồi xóa sạch sau mỗi test.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthFlowIntegrationTest {

    private static final String PASSWORD = "Passw0rd!x";
    private static final Pattern ACCESS = Pattern.compile("\"accessToken\":\"([^\"]+)\"");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private String email;
    private String phone;

    @BeforeEach
    void setUp() {
        String n = String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits())).substring(0, 8);
        email = "authtest-" + n + "@example.test";
        phone = "09" + n;
    }

    @AfterEach
    void cleanUp() {
        Long id = jdbc.query("select id from users where email = ?", rs -> rs.next() ? rs.getLong(1) : null, email);
        if (id == null) return;
        jdbc.update("delete from token_blacklist where user_id = ?", id);
        jdbc.update("delete from refresh_tokens where user_id = ?", id);
        jdbc.update("delete from users where id = ?", id);
    }

    private String registerJson(String e, String p, String pw) {
        return "{\"fullName\":\"Test User\",\"email\":\"" + e + "\",\"phone\":\"" + p + "\",\"password\":\"" + pw + "\"}";
    }

    private void register() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(email, phone, PASSWORD))).andExpect(status().isCreated());
    }

    private MvcResult login(String identifier, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifier\":\"" + identifier + "\",\"password\":\"" + password + "\"}")).andReturn();
    }

    private static String access(MvcResult r) throws Exception {
        Matcher m = ACCESS.matcher(r.getResponse().getContentAsString());
        assertThat(m.find()).as("accessToken trong body").isTrue();
        return m.group(1);
    }

    private static Cookie refreshCookie(MvcResult r) {
        Cookie c = r.getResponse().getCookie("refreshToken");
        assertThat(c).as("cookie refreshToken").isNotNull();
        return c;
    }

    @Test
    void register_rejectsDuplicatesAndBadInput() throws Exception {
        register();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(email.toUpperCase(), "0988" + phone.substring(4), PASSWORD)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_EXISTS"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(registerJson("x" + email, phone, PASSWORD)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PHONE_EXISTS"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(registerJson("not-an-email", "123", "short")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void login_sameErrorForWrongPasswordAndUnknownUser_andFlexibleIdentifier() throws Exception {
        register();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifier\":\"" + email + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifier\":\"nobody@example.test\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        assertThat(login("  " + email.toUpperCase() + " ", PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(login(phone, PASSWORD).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void lockedAccount_cannotLogin_andExistingTokenStopsWorking() throws Exception {
        register();
        String token = access(login(email, PASSWORD));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk());

        jdbc.update("update users set is_active = 0 where email = ?", email);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifier\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authorization_byRole() throws Exception {
        register();
        String token = access(login(email, PASSWORD));
        mvc.perform(get("/api/student/anything")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/student/anything").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound()); // qua được bảo mật, chưa có endpoint
        // @PreAuthorize("hasRole('STAFF')") trên AdminTeacherController: học viên bị 403 dạng JSON
        mvc.perform(get("/api/admin/teachers").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get("/api/student/anything").header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized());
        // token sai trên endpoint công khai: coi như chưa đăng nhập, không lỗi
        mvc.perform(get("/api/courses/999999").header("Authorization", "Bearer rubbish"))
                .andExpect(status().isNotFound());
    }

    @Test
    void me_returnsCurrentUser() throws Exception {
        register();
        String token = access(login(email, PASSWORD));
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.code").value(org.hamcrest.Matchers.startsWith("HV")));
    }

    @Test
    void refreshToken_issuesNewAccessToken() throws Exception {
        register();
        MvcResult l = login(email, PASSWORD);
        Cookie refresh = refreshCookie(l);

        MvcResult r = mvc.perform(post("/api/auth/refresh-token").cookie(refresh)).andExpect(status().isOk()).andReturn();
        String newToken = access(r);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + newToken)).andExpect(status().isOk());

        mvc.perform(post("/api/auth/refresh-token")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("TOKEN_INVALID"));
        mvc.perform(post("/api/auth/refresh-token").cookie(new Cookie("refreshToken", "forged")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("TOKEN_INVALID"));

        jdbc.update("update refresh_tokens set expires_at = '2000-01-01 00:00:00' "
                + "where user_id = (select id from users where email = ?)", email);
        mvc.perform(post("/api/auth/refresh-token").cookie(refresh)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));
    }

    @Test
    void logout_revokesAccessTokenAndRefreshToken() throws Exception {
        register();
        MvcResult l = login(email, PASSWORD);
        String token = access(l);
        Cookie refresh = refreshCookie(l);

        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token).cookie(refresh))
                .andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/refresh-token").cookie(refresh)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("TOKEN_INVALID"));
        Integer blacklisted = jdbc.queryForObject("select count(*) from token_blacklist where user_id = "
                + "(select id from users where email = ?) and reason = 'LOGOUT'", Integer.class, email);
        assertThat(blacklisted).isEqualTo(1);

        // logout luôn thành công: không có token nào, hoặc access token sai/hết hạn
        mvc.perform(post("/api/auth/logout")).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer rubbish")).andExpect(status().isOk());
    }

    @Test
    void changePassword_revokesEverything() throws Exception {
        register();
        MvcResult l = login(email, PASSWORD);
        String token = access(l);
        Cookie refresh = refreshCookie(l);
        String body = "{\"oldPassword\":\"%s\",\"newPassword\":\"%s\"}";

        mvc.perform(put("/api/student/password").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body.formatted("wrong-old-pass", "NewPassw0rd!")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors[0].field").value("oldPassword"));
        mvc.perform(put("/api/student/password").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body.formatted(PASSWORD, PASSWORD)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors[0].field").value("newPassword"));

        mvc.perform(put("/api/student/password").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body.formatted(PASSWORD, "NewPassw0rd!")))
                .andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/refresh-token").cookie(refresh)).andExpect(status().isUnauthorized());
        assertThat(login(email, PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(email, "NewPassw0rd!").getResponse().getStatus()).isEqualTo(200);
    }
}
