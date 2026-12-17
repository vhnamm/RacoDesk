package com.hnv.racodesk.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hnv.racodesk.registration.job.RegistrationLifecycleJob;
import com.hnv.racodesk.support.FlowTestBase;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class RegistrationIntegrationTest extends FlowTestBase {

    @Autowired RegistrationLifecycleJob lifecycleJob;

    private long register(String token, long classId) throws Exception {
        return idOf(body(mvc.perform(post("/api/student/registrations").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + classId + "}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.code", startsWith("DK-")))));
    }

    private int confirmed(long classId) {
        return jdbc.queryForObject("select confirmed_count from classes where id = ?", Integer.class, classId);
    }

    private long secondStudent() throws Exception {
        return insertUser("HVG" + tag, email("s2"), "09" + tag, "STUDENT");
    }

    @Test
    void register_thenDuplicateIsBlocked_andCancelAllowsReRegister() throws Exception {
        long cls = createClass("A", 1, 1, 20, "[2,4,6]", "18:30", "20:30");
        mvc.perform(get("/api/student/classes/" + cls + "/eligibility").header("Authorization", student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.canRegister").value(true));
        long reg = register(student, cls);
        mvc.perform(post("/api/student/registrations").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + cls + "}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_REGISTERED"));
        mvc.perform(get("/api/student/classes/" + cls + "/eligibility").header("Authorization", student))
                .andExpect(jsonPath("$.data.canRegister").value(false))
                .andExpect(jsonPath("$.data.reasonCode").value("ALREADY_REGISTERED"));
        // học viên thấy nút "Đã đăng ký"
        mvc.perform(get("/api/courses/1/classes").header("Authorization", student))
                .andExpect(jsonPath("$.data[?(@.id==" + cls + ")].myRegistrationStatus").value(hasItem("PENDING")));
        mvc.perform(get("/api/student/registrations?tab=CURRENT").header("Authorization", student))
                .andExpect(jsonPath("$.data.content[0].canCancel").value(true));
        mvc.perform(post("/api/student/registrations/" + reg + "/cancel").header("Authorization", student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CANCELLED"));
        mvc.perform(post("/api/student/registrations/" + reg + "/cancel").header("Authorization", student))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_REGISTRATION_STATE"));
        register(student, cls); // đăng ký lại sau khi hủy được phép
        mvc.perform(get("/api/student/registrations?tab=HISTORY").header("Authorization", student))
                .andExpect(jsonPath("$.data.page.totalElements").value(1));
    }

    @Test
    void scheduleConflict_blocksRegistration() throws Exception {
        long a = createClass("A", 1, 1, 20, "[2,4,6]", "18:30", "20:30");
        long b = createClass("B", 2, 2, 20, "[2,4]", "19:00", "21:00");
        register(student, a);
        mvc.perform(get("/api/student/classes/" + b + "/eligibility").header("Authorization", student))
                .andExpect(jsonPath("$.data.canRegister").value(false))
                .andExpect(jsonPath("$.data.reasonCode").value("STUDENT_SCHEDULE_CONFLICT"));
        mvc.perform(post("/api/student/registrations").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + b + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STUDENT_SCHEDULE_CONFLICT"));
    }

    @Test
    void sameCourse_blocksRegistration() throws Exception {
        long a = createClass("A", 1, 1, 20, "[2,4,6]", "18:30", "20:30");
        long b = createClass("B", 2, 2, 20, "[2,4]", "21:00", "22:00"); // khác giờ, cùng khóa
        register(student, a);
        mvc.perform(post("/api/student/registrations").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + b + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SAME_COURSE_REGISTERED"));
    }

    @Test
    void confirmAndCancelConfirmed_keepConfirmedCountInSync() throws Exception {
        long cls = createClass("A", 1, 1, 20, "[2,4,6]", "18:30", "20:30");
        long reg = register(student, cls);
        mvc.perform(get("/api/admin/registrations/counts").header("Authorization", staff))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.pending").exists());
        mvc.perform(post("/api/admin/registrations/" + reg + "/confirm").header("Authorization", staff))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CONFIRMED"));
        assertThat(confirmed(cls)).isEqualTo(1);
        mvc.perform(post("/api/admin/registrations/" + reg + "/confirm").header("Authorization", staff))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_REGISTRATION_STATE"));
        mvc.perform(post("/api/student/registrations/" + reg + "/cancel").header("Authorization", student))
                .andExpect(status().isOk());
        assertThat(confirmed(cls)).isZero();
    }

    @Test
    void reject_requiresReason_andBlocksLaterConfirm() throws Exception {
        long cls = createClass("A", 1, 1, 20, "[2,4,6]", "18:30", "20:30");
        long reg = register(student, cls);
        mvc.perform(post("/api/admin/registrations/" + reg + "/reject").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"   \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(post("/api/admin/registrations/" + reg + "/reject").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Lớp đã đủ sĩ số\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("REJECTED"))
                .andExpect(jsonPath("$.data.rejectReason").value("Lớp đã đủ sĩ số"));
        mvc.perform(post("/api/admin/registrations/" + reg + "/confirm").header("Authorization", staff))
                .andExpect(status().isConflict());
        register(student, cls); // bị từ chối vẫn đăng ký lại được
    }

    @Test
    void lastSeat_twoStaffConfirmInParallel_onlyOneWins() throws Exception {
        long cls = createClass("A", 1, 1, 1, "[2,4,6]", "18:30", "20:30");
        long other = secondStudent();
        long r1 = register(student, cls);
        long r2 = register(token(email("s2")), cls);
        assertThat(other).isPositive();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch go = new CountDownLatch(1);
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (long r : new long[]{r1, r2}) {
            jobs.add(() -> {
                go.await();
                return mvc.perform(post("/api/admin/registrations/" + r + "/confirm").header("Authorization", staff))
                        .andReturn().getResponse().getStatus();
            });
        }
        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> j : jobs) futures.add(pool.submit(j));
        go.countDown();
        List<Integer> codes = new ArrayList<>();
        for (Future<Integer> f : futures) codes.add(f.get());
        pool.shutdown();

        assertThat(codes).containsExactlyInAnyOrder(200, 409);
        assertThat(confirmed(cls)).isEqualTo(1); // không bao giờ vượt sĩ số
    }

    @Test
    void closedOrFullOrStartedClass_cannotBeRegistered() throws Exception {
        long cls = createClass("A", 1, 1, 20, "[2,4,6]", "18:30", "20:30");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/admin/classes/" + cls + "/open").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"isOpen\":false}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/student/registrations").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + cls + "}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLASS_NOT_OPEN"));
        // lớp seed IELTS-K14-03 đã 25/25
        long full = jdbc.queryForObject("select id from classes where code = 'IELTS-K14-03'", Long.class);
        mvc.perform(post("/api/student/registrations").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + full + "}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLASS_FULL"));
        // lớp đang mở nhưng đã khai giảng (các lớp mẫu đã khai giảng đều đóng sẵn nên tự tạo một lớp)
        jdbc.update("insert into classes (code, course_id, teacher_id, room_id, start_date, end_date, max_students, confirmed_count, is_open, version) "
                + "values (?, 1, 8, 6, '2026-12-01', '2027-02-01', 20, 0, 1, 0)", "FL" + tag + "S");
        long started = jdbc.queryForObject("select id from classes where code = ?", Long.class, "FL" + tag + "S");
        mvc.perform(post("/api/student/registrations").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + started + "}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLASS_ALREADY_STARTED"));
        mvc.perform(post("/api/student/registrations").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":999999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void otherStudentCannotCancel_andRolesAreEnforced() throws Exception {
        long cls = createClass("A", 1, 1, 20, "[2,4,6]", "18:30", "20:30");
        long reg = register(student, cls);
        secondStudent();
        mvc.perform(post("/api/student/registrations/" + reg + "/cancel").header("Authorization", token(email("s2"))))
                .andExpect(status().isNotFound()); // IDOR: không lộ đơn của người khác
        mvc.perform(post("/api/student/registrations").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + cls + "}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/registrations").header("Authorization", student)).andExpect(status().isForbidden());
        mvc.perform(get("/api/student/registrations")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/registrations?keyword=" + email("s")).header("Authorization", staff))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].studentEmail", containsString("flw-s-")));
    }

    @Test
    void lifecycleJob_cancelsStalePendingAndCompletesFinishedClasses() {
        jdbc.update("insert into classes (code, course_id, teacher_id, room_id, start_date, end_date, max_students, confirmed_count, is_open, version) "
                + "values (?, 1, 8, 6, '2026-11-01', '2026-12-01', 20, 1, 1, 0)", "FL" + tag + "J");
        long cls = jdbc.queryForObject("select id from classes where code = ?", Long.class, "FL" + tag + "J");
        jdbc.update("insert into class_schedules (class_id, day_of_week, start_time, end_time) values (?, 2, '18:30', '20:30')", cls);
        jdbc.update("insert into registrations (code, student_id, class_id, status, registered_at, version) values (?, ?, ?, 'CONFIRMED', now(), 0)",
                "DK-T" + tag.substring(0, 6), studentId, cls);
        long other = insertUser("HVH" + tag, email("s3"), "06" + tag, "STUDENT");
        jdbc.update("insert into registrations (code, student_id, class_id, status, registered_at, version) values (?, ?, ?, 'PENDING', now(), 0)",
                "DK-U" + tag.substring(0, 6), other, cls);
        long versionBefore = jdbc.queryForObject("select version from classes where id = ?", Long.class, cls);

        lifecycleJob.run();

        assertThat(jdbc.queryForObject("select status from registrations where student_id = ? and class_id = ?", String.class, studentId, cls))
                .isEqualTo("COMPLETED");
        assertThat(jdbc.queryForObject("select status from registrations where student_id = ? and class_id = ?", String.class, other, cls))
                .isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("select version from classes where id = ?", Long.class, cls)).isGreaterThan(versionBefore);
        lifecycleJob.run(); // idempotent: chạy lại không đổi gì
        assertThat(jdbc.queryForObject("select count(*) from registrations where class_id = ? and status = 'COMPLETED'", Integer.class, cls)).isEqualTo(1);
    }

    private long confirmedRegistration(String token, long classId) throws Exception {
        long reg = register(token, classId);
        mvc.perform(post("/api/admin/registrations/" + reg + "/confirm").header("Authorization", staff))
                .andExpect(status().isOk());
        return reg;
    }

    private org.springframework.test.web.servlet.ResultActions transfer(long reg, long targetClassId) throws Exception {
        return mvc.perform(post("/api/admin/registrations/" + reg + "/transfer").header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content("{\"targetClassId\":" + targetClassId + "}"));
    }

    /** Lớp chèn thẳng DB (không lịch học) để không vướng trùng lịch giảng viên/phòng. */
    private long insertClass(String suffix, int courseId, String startDate, int max) {
        jdbc.update("insert into classes (code, course_id, teacher_id, room_id, start_date, end_date, max_students, confirmed_count, is_open, version) "
                + "values (?, ?, 8, 6, ?, '2036-01-01', ?, 0, 1, 0)", "FL" + tag + suffix, courseId, startDate, max);
        return jdbc.queryForObject("select id from classes where code = ?", Long.class, "FL" + tag + suffix);
    }

    @Test
    void transfer_movesConfirmedRegistration_andRejectsWhenTargetFull() throws Exception {
        long a = createClass("A", 1, 1, 5, "[2,4,6]", "18:30", "20:30");
        long b = insertClass("B", 1, "2035-02-01", 1);
        long r1 = confirmedRegistration(student, a);
        secondStudent();
        long r2 = confirmedRegistration(token(email("s2")), a);
        assertThat(confirmed(a)).isEqualTo(2);

        transfer(r1, b).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.classId").value(b))
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.confirmedCount").value(1));
        assertThat(confirmed(a)).isEqualTo(1);
        assertThat(confirmed(b)).isEqualTo(1);

        // lớp B đã đủ: từ chối, đơn r2 vẫn ở lớp A
        transfer(r2, b).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLASS_FULL"));
        assertThat(jdbc.queryForObject("select class_id from registrations where id = ?", Long.class, r2)).isEqualTo(a);
        assertThat(confirmed(a)).isEqualTo(1);
        assertThat(confirmed(b)).isEqualTo(1);
    }

    @Test
    void transfer_rejectsInvalidTargets() throws Exception {
        long a = createClass("A", 1, 1, 5, "[2,4,6]", "18:30", "20:30");
        long c = insertClass("C", 1, "2035-02-01", 5);
        long reg = confirmedRegistration(student, a);

        transfer(reg, a).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("TRANSFER_SAME_CLASS"));
        transfer(reg, insertClass("D", 2, "2035-02-01", 5))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("TRANSFER_DIFFERENT_COURSE"));
        transfer(reg, insertClass("S", 1, "2026-12-01", 5))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLASS_ALREADY_STARTED"));
        transfer(reg, 999999).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/registrations/" + reg + "/transfer").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // học viên khác đang có đơn chờ duyệt ở lớp C thì không chuyển vào C được
        long other = secondStudent();
        long r2 = confirmedRegistration(token(email("s2")), a);
        jdbc.update("insert into registrations (code, student_id, class_id, status, registered_at, version) values (?, ?, ?, 'PENDING', now(), 0)",
                "DK-V" + tag.substring(0, 6), other, c);
        transfer(r2, c).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("STUDENT_ALREADY_IN_CLASS"));

        // chỉ đơn đã xác nhận mới chuyển được
        long pendingInC = jdbc.queryForObject("select id from registrations where student_id = ? and class_id = ?", Long.class, other, c);
        transfer(pendingInC, a).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_REGISTRATION_STATE"));
        assertThat(confirmed(a)).isEqualTo(2);
        assertThat(confirmed(c)).isZero();
        mvc.perform(post("/api/admin/registrations/" + reg + "/transfer").header("Authorization", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"targetClassId\":" + c + "}"))
                .andExpect(status().isForbidden());
    }
}
