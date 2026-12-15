package com.hnv.racodesk.teacher;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hnv.racodesk.support.FlowTestBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** CRUD giảng viên trên DB thật; giảng viên tạm có tên FlowT+tag và tự xóa (lớp trước, giảng viên sau). */
class TeacherIntegrationTest extends FlowTestBase {

    @AfterEach
    void cleanTeachers() {
        jdbc.update("delete from classes where code like ?", "FL" + tag + "%");
        jdbc.update("delete from teachers where full_name like ?", "FlowT" + tag + "%");
    }

    private String json(String name, String email, String phone) {
        return "{\"fullName\":\"" + name + "\",\"email\":" + (email == null ? "null" : "\"" + email + "\"")
                + ",\"phone\":" + (phone == null ? "null" : "\"" + phone + "\"") + "}";
    }

    private long create(String suffix) throws Exception {
        return idOf(body(mvc.perform(post("/api/admin/teachers").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("FlowT" + tag + suffix, "flowt" + suffix + tag + "@example.test", "09" + tag)))
                .andExpect(status().isCreated())));
    }

    @Test
    void create_validatesInput_andRejectsDuplicateEmail() throws Exception {
        mvc.perform(post("/api/admin/teachers").header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content(json("  ", "khong-phai-email", "123")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field").value(hasItem("fullName")))
                .andExpect(jsonPath("$.fieldErrors[*].field").value(hasItem("email")))
                .andExpect(jsonPath("$.fieldErrors[*].field").value(hasItem("phone")));
        // email + số điện thoại để trống vẫn hợp lệ, mặc định đang làm việc
        mvc.perform(post("/api/admin/teachers").header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"FlowT" + tag + "x\",\"email\":\"\",\"phone\":\"\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.active").value(true))
                .andExpect(jsonPath("$.data.email").doesNotExist());
        create("a");
        mvc.perform(post("/api/admin/teachers").header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content(json("FlowT" + tag + "b", "FLOWTA" + tag + "@example.test", null)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TEACHER_EMAIL_EXISTS"));
    }

    @Test
    void search_update_andInactiveLeavesDropdown() throws Exception {
        long id = create("a");
        mvc.perform(get("/api/admin/teachers?keyword=FlowT" + tag).header("Authorization", staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].classCount").value(0));
        mvc.perform(get("/api/admin/teachers/options").header("Authorization", staff))
                .andExpect(jsonPath("$.data[*].id").value(hasItem((int) id)));

        mvc.perform(put("/api/admin/teachers/" + id).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"FlowT" + tag + "a2\",\"email\":\"flowta" + tag
                                + "@example.test\",\"phone\":\"09" + tag + "\",\"active\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(false))
                .andExpect(jsonPath("$.data.fullName").value("FlowT" + tag + "a2"));
        mvc.perform(get("/api/admin/teachers/options").header("Authorization", staff))
                .andExpect(jsonPath("$.data[*].id").value(not(hasItem((int) id))));
        mvc.perform(get("/api/admin/teachers?keyword=FlowT" + tag + "&active=true").header("Authorization", staff))
                .andExpect(jsonPath("$.data.page.totalElements").value(0));
        mvc.perform(get("/api/admin/teachers/999999").header("Authorization", staff))
                .andExpect(status().isNotFound());
    }

    @Test
    void inactiveTeacher_cannotBeAssigned_andTeacherWithClassesCannotBeDeleted() throws Exception {
        long id = create("a");
        long cls = createClass("A", (int) id, 1, 20, "[2,4,6]", "18:30", "20:30");
        mvc.perform(get("/api/admin/teachers/" + id).header("Authorization", staff))
                .andExpect(jsonPath("$.data.classCount").value(1));
        mvc.perform(delete("/api/admin/teachers/" + id).header("Authorization", staff))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TEACHER_HAS_CLASSES"));

        long other = create("b");
        mvc.perform(put("/api/admin/teachers/" + other).header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"FlowT" + tag + "b\",\"active\":false}"))
                .andExpect(status().isOk());
        String classJson = "{\"code\":\"FL" + tag + "B\",\"courseId\":1,\"teacherId\":" + other
                + ",\"roomId\":2,\"startDate\":\"2035-01-01\",\"maxStudents\":20,\"daysOfWeek\":[2,4],"
                + "\"startTime\":\"18:30\",\"endTime\":\"20:30\"}";
        mvc.perform(post("/api/admin/classes").header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content(classJson))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TEACHER_INACTIVE"));

        // chưa có lớp thì xóa được
        mvc.perform(delete("/api/admin/teachers/" + other).header("Authorization", staff)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/teachers/" + other).header("Authorization", staff)).andExpect(status().isNotFound());
        assert cls > 0;
    }

    @Test
    void student_isForbidden() throws Exception {
        mvc.perform(get("/api/admin/teachers").header("Authorization", student)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/teachers").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content(json("FlowT" + tag, null, null)))
                .andExpect(status().isForbidden());
    }
}
