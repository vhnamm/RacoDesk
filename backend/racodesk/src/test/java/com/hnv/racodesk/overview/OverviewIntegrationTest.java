package com.hnv.racodesk.overview;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hnv.racodesk.support.FlowTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Thống kê, trang chủ học viên, hồ sơ và danh sách học viên. "Hôm nay" = thứ Hai 14/12/2026 (app.fixed-date). */
class OverviewIntegrationTest extends FlowTestBase {

    @Test
    void statistics_overviewAndClassTable() throws Exception {
        mvc.perform(get("/api/admin/statistics/overview").header("Authorization", staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalClasses").value(greaterThanOrEqualTo(13)))
                .andExpect(jsonPath("$.data.fillRate").exists());
        mvc.perform(get("/api/admin/statistics/classes?size=100").header("Authorization", staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].fillRate").value(100.0)); // IELTS-K14-03 đầy 25/25 xếp đầu
        mvc.perform(get("/api/admin/statistics/classes?sort=fillRate,asc&size=1").header("Authorization", staff))
                .andExpect(jsonPath("$.data.content", hasSize(1)));
        // bộ lọc không ra lớp nào → 0, không NaN / chia cho 0
        mvc.perform(get("/api/admin/statistics/overview?languageId=999999").header("Authorization", staff))
                .andExpect(jsonPath("$.data.fillRate").value(0.0)).andExpect(jsonPath("$.data.totalClasses").value(0));
        mvc.perform(get("/api/admin/statistics/overview?startFrom=2027-01-01&startTo=2026-01-01").header("Authorization", staff))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/admin/statistics/classes?sort=password").header("Authorization", staff))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/statistics/overview").header("Authorization", student)).andExpect(status().isForbidden());
    }

    @Test
    void studentHome_summaryClassesAndSchedule() throws Exception {
        jdbc.update("insert into classes (code, course_id, teacher_id, room_id, start_date, end_date, max_students, confirmed_count, is_open, version) "
                + "values (?, 1, 8, 6, '2026-12-14', '2027-03-01', 20, 1, 1, 0)", "FL" + tag + "H");
        long cls = jdbc.queryForObject("select id from classes where code = ?", Long.class, "FL" + tag + "H");
        jdbc.update("insert into class_schedules (class_id, day_of_week, start_time, end_time) values (?, 2, '18:30', '20:30')", cls);
        jdbc.update("insert into class_schedules (class_id, day_of_week, start_time, end_time) values (?, 4, '18:30', '20:30')", cls);
        jdbc.update("insert into registrations (code, student_id, class_id, status, registered_at, version) values (?, ?, ?, 'CONFIRMED', now(), 0)",
                "DK-H" + tag.substring(0, 6), studentId, cls);

        mvc.perform(get("/api/student/home/summary").header("Authorization", student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionsThisWeek").value(2)) // T2 14/12 và T4 16/12
                .andExpect(jsonPath("$.data.activeClasses").value(1))
                .andExpect(jsonPath("$.data.nextSession.date").value("2026-12-14"));
        mvc.perform(get("/api/student/home/classes?tab=ONGOING").header("Authorization", student))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].completedSessions").value(0))
                .andExpect(jsonPath("$.data[0].totalSessions").value(24))
                .andExpect(jsonPath("$.data[0].status").value("ONGOING"));
        mvc.perform(get("/api/student/home/classes?tab=COMPLETED").header("Authorization", student))
                .andExpect(jsonPath("$.data", hasSize(0)));
        mvc.perform(get("/api/student/home/schedule?month=2026-12").header("Authorization", student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[*].date").value(hasItem("2026-12-14")));
        mvc.perform(get("/api/student/home/schedule?month=2030-01").header("Authorization", student))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/student/home/schedule?month=abc").header("Authorization", student))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/student/home/summary").header("Authorization", staff)).andExpect(status().isForbidden());
    }

    @Test
    void profile_readUpdateAndUniqueness() throws Exception {
        mvc.perform(get("/api/student/profile").header("Authorization", student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.code").value("HVF" + tag))
                .andExpect(jsonPath("$.data.activeClasses").value(0));
        String ok = "{\"fullName\":\" Nguyễn Văn Test \",\"email\":\"" + email("s").toUpperCase() + "\",\"phone\":\"08" + tag
                + "\",\"dateOfBirth\":\"2000-05-20\"}";
        mvc.perform(put("/api/student/profile").header("Authorization", student).contentType(MediaType.APPLICATION_JSON).content(ok))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.fullName").value("Nguyễn Văn Test"))
                .andExpect(jsonPath("$.data.email").value(email("s"))); // chuẩn hóa chữ thường, trùng chính mình được bỏ qua
        String clash = "{\"fullName\":\"A\",\"email\":\"" + email("n") + "\",\"phone\":\"08" + tag + "\"}";
        mvc.perform(put("/api/student/profile").header("Authorization", student).contentType(MediaType.APPLICATION_JSON).content(clash))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_EXISTS"));
        String tooYoung = ok.replace("2000-05-20", "2025-01-01");
        mvc.perform(put("/api/student/profile").header("Authorization", student).contentType(MediaType.APPLICATION_JSON).content(tooYoung))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        String badPhone = ok.replace("\"08" + tag + "\"", "\"123\"");
        mvc.perform(put("/api/student/profile").header("Authorization", student).contentType(MediaType.APPLICATION_JSON).content(badPhone))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminStudents_listAndDetail() throws Exception {
        mvc.perform(get("/api/admin/students?keyword=" + email("s")).header("Authorization", staff))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.page.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].totalRegistrations").value(0));
        mvc.perform(get("/api/admin/students?keyword=" + email("n")).header("Authorization", staff))
                .andExpect(jsonPath("$.data.page.totalElements").value(0)); // nhân viên không nằm trong danh sách học viên
        mvc.perform(get("/api/admin/students/" + studentId).header("Authorization", staff))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.profile.id").value((int) studentId))
                .andExpect(jsonPath("$.data.registrations", hasSize(0)));
        mvc.perform(get("/api/admin/students/" + staffId).header("Authorization", staff)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/students").header("Authorization", student)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/students?sort=passwordHash").header("Authorization", staff)).andExpect(status().isBadRequest());
    }
}
