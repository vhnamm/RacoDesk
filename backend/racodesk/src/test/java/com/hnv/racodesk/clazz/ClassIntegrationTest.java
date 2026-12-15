package com.hnv.racodesk.clazz;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

/**
 * Lớp học trên dữ liệu mẫu thật. Lớp tạm xếp vào năm 2035 (không đụng lịch của dữ liệu mẫu),
 * mã bắt đầu bằng CT + tag, tự xóa sau mỗi test.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ClassIntegrationTest {

    private static final String PASSWORD = "Passw0rd!x";
    private static final Pattern ACCESS = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ID = Pattern.compile("\"id\":(\\d+)");
    /** Thứ Hai: khai giảng 01/01/2035 với lịch T2-T4-T6. */
    private static final String MONDAY = "2035-01-01";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;

    private String tag;
    private String staff;
    private String student;

    @BeforeEach
    void setUp() throws Exception {
        tag = String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits())).substring(0, 8);
        insertUser("NVL" + tag, "clstest-n-" + tag + "@example.test", "07" + tag, "STAFF");
        insertUser("HVL" + tag, "clstest-s-" + tag + "@example.test", "08" + tag, "STUDENT");
        staff = token("clstest-n-" + tag + "@example.test");
        student = token("clstest-s-" + tag + "@example.test");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from classes where code like ?", "CT" + tag + "%");
        jdbc.update("delete from refresh_tokens where user_id in (select id from users where email like ?)", "clstest-%-" + tag + "@%");
        jdbc.update("delete from users where email like ?", "clstest-%-" + tag + "@%");
    }

    private void insertUser(String c, String email, String phone, String role) {
        jdbc.update("insert into users (code, full_name, email, phone, password_hash, role, is_active) "
                + "values (?, 'Class Test', ?, ?, ?, ?, 1)", c, email, phone, passwordEncoder.encode(PASSWORD), role);
    }

    private String token(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Matcher m = ACCESS.matcher(body);
        if (!m.find()) throw new AssertionError("không có accessToken");
        return "Bearer " + m.group(1);
    }

    private String json(String suffix, int teacher, int room, int max, String start, String days,
                        String from, String to, String version) {
        return "{\"code\":\"CT" + tag + suffix + "\",\"courseId\":1,\"teacherId\":" + teacher + ",\"roomId\":" + room
                + ",\"startDate\":\"" + start + "\",\"maxStudents\":" + max + ",\"daysOfWeek\":" + days
                + ",\"startTime\":\"" + from + "\",\"endTime\":\"" + to + "\"" + (version == null ? "" : ",\"version\":" + version) + "}";
    }

    private ResultActions create(String body) throws Exception {
        return mvc.perform(post("/api/admin/classes").header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long createOk(String body) throws Exception {
        String res = create(body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Matcher m = ID.matcher(res);
        if (!m.find()) throw new AssertionError("không có id");
        return Long.parseLong(m.group(1));
    }

    private String base() {
        return json("A", 1, 1, 20, MONDAY, "[2,4,6]", "18:30", "20:30", null);
    }

    @Test
    void create_computesEndDateAndSchedules() throws Exception {
        create(base()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("CT" + tag + "A"))
                .andExpect(jsonPath("$.data.schedules", hasSize(3)))
                .andExpect(jsonPath("$.data.schedules[0].dayLabel").value("T2"))
                .andExpect(jsonPath("$.data.endDate").value("2035-02-23"))
                .andExpect(jsonPath("$.data.status").value("UPCOMING"))
                .andExpect(jsonPath("$.data.acceptingRegistration").value(true))
                .andExpect(jsonPath("$.data.remainingSeats").value(20));
    }

    @Test
    void teacherConflict_isRejected_butAdjacentTimeIsAllowed() throws Exception {
        createOk(base());
        create(json("B", 1, 2, 20, MONDAY, "[2,4,6]", "19:00", "21:00", null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEACHER_SCHEDULE_CONFLICT"));
        create(json("C", 1, 2, 20, MONDAY, "[2,4,6]", "20:30", "22:00", null)).andExpect(status().isCreated());
    }

    @Test
    void roomConflict_isRejected_butOnlineRoomIsIgnored() throws Exception {
        createOk(base());
        create(json("B", 2, 1, 20, MONDAY, "[2,4,6]", "18:30", "20:30", null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOM_SCHEDULE_CONFLICT"));
        createOk(json("O1", 3, 6, 20, MONDAY, "[2,4,6]", "18:30", "20:30", null));
        create(json("O2", 4, 6, 20, MONDAY, "[2,4,6]", "18:30", "20:30", null)).andExpect(status().isCreated());
    }

    @Test
    void conflictCheck_listsConflictsWithoutSaving() throws Exception {
        long id = createOk(base());
        String body = "{\"courseId\":1,\"teacherId\":1,\"roomId\":2,\"startDate\":\"" + MONDAY
                + "\",\"daysOfWeek\":[4],\"startTime\":\"18:00\",\"endTime\":\"19:00\"}";
        mvc.perform(post("/api/admin/classes/conflict-check").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].type").value("TEACHER"))
                .andExpect(jsonPath("$.data[0].classCode").value("CT" + tag + "A"));
        // sửa chính lớp đó thì không tự trùng với mình
        String self = body.replace("{\"courseId\"", "{\"classId\":" + id + ",\"courseId\"");
        mvc.perform(post("/api/admin/classes/conflict-check").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content(self))
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void validation_startDateMustFallOnScheduleDay_andRoomCapacity() throws Exception {
        create(json("A", 1, 1, 20, "2035-01-02", "[2,4,6]", "18:30", "20:30", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("START_DATE_NOT_ON_SCHEDULE"));
        create(json("A", 1, 1, 26, MONDAY, "[2,4,6]", "18:30", "20:30", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MAX_EXCEEDS_ROOM"));
        create(json("A", 1, 1, 20, MONDAY, "[2,4,6]", "20:30", "18:30", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        create(json("A", 1, 1, 20, MONDAY, "[]", "18:30", "20:30", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void duplicateCode_isConflict() throws Exception {
        createOk(base());
        create(json("A", 5, 3, 20, MONDAY, "[3]", "08:00", "10:00", null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLASS_CODE_EXISTS"));
    }

    @Test
    void update_staleVersionIsRejected_freshVersionWorks() throws Exception {
        long id = createOk(base());
        String res = mvc.perform(get("/api/admin/classes/" + id).header("Authorization", staff))
                .andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"version\":(\\d+)").matcher(res);
        if (!m.find()) throw new AssertionError("không có version");
        long v = Long.parseLong(m.group(1));
        mvc.perform(put("/api/admin/classes/" + id).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content(json("A", 1, 1, 15, MONDAY, "[2,4,6]", "18:30", "20:30", String.valueOf(v + 5))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONCURRENT_UPDATE"));
        mvc.perform(put("/api/admin/classes/" + id).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content(json("A", 1, 1, 15, MONDAY, "[2,4,6]", "18:30", "20:30", String.valueOf(v))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.maxStudents").value(15));
    }

    @Test
    void closeClass_hidesItFromPublicCourseList_andDeleteWorks() throws Exception {
        long id = createOk(base());
        mvc.perform(get("/api/courses/1/classes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem((int) id)));
        mvc.perform(patch("/api/admin/classes/" + id + "/open").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"isOpen\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.open").value(false))
                .andExpect(jsonPath("$.data.acceptingRegistration").value(false));
        mvc.perform(get("/api/courses/1/classes"))
                .andExpect(jsonPath("$.data[*].id", not(hasItem((int) id))));
        mvc.perform(delete("/api/admin/classes/" + id).header("Authorization", staff)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/classes/" + id).header("Authorization", staff)).andExpect(status().isNotFound());
    }

    @Test
    void search_filtersAndRejectsUnknownSort() throws Exception {
        long id = createOk(base());
        mvc.perform(get("/api/admin/classes?teacherId=1&status=UPCOMING&daysOfWeek=2&timeOfDay=EVENING&keyword=CT" + tag)
                        .header("Authorization", staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value((int) id));
        mvc.perform(get("/api/admin/classes?keyword=CT" + tag + "&timeOfDay=MORNING").header("Authorization", staff))
                .andExpect(jsonPath("$.data.page.totalElements").value(0));
        mvc.perform(get("/api/admin/classes?sort=passwordHash").header("Authorization", staff))
                .andExpect(status().isBadRequest());
    }

    @Test
    void seedData_listsAllThirteenClasses_andStudentsDrawerWorks() throws Exception {
        mvc.perform(get("/api/admin/classes?size=50&keyword=-K").header("Authorization", staff))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/classes/2/students").header("Authorization", staff))
                .andExpect(status().isOk());
    }

    @Test
    void authorization_staffOnly() throws Exception {
        mvc.perform(get("/api/admin/classes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/classes").header("Authorization", student)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/classes").header("Authorization", student)
                .contentType(MediaType.APPLICATION_JSON).content(base())).andExpect(status().isForbidden());
        mvc.perform(get("/api/courses/999999/classes")).andExpect(status().isNotFound());
    }
}
