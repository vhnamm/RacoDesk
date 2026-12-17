package com.hnv.racodesk.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Dữ liệu chưa hợp lệ"),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Bạn chưa đăng nhập hoặc phiên đăng nhập đã hết hạn"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Email/số điện thoại hoặc mật khẩu không đúng"),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết hạn"),
    TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ"),
    TOKEN_REVOKED(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã kết thúc, vui lòng đăng nhập lại"),
    REFRESH_TOKEN_REUSED(HttpStatus.UNAUTHORIZED, "Phát hiện phiên đăng nhập bất thường, vui lòng đăng nhập lại"),
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Phương thức không được hỗ trợ"),
    EMAIL_EXISTS(HttpStatus.CONFLICT, "Email đã được sử dụng"),
    PHONE_EXISTS(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng"),
    TEACHER_EMAIL_EXISTS(HttpStatus.CONFLICT, "Email giảng viên đã tồn tại"),
    TEACHER_HAS_CLASSES(HttpStatus.CONFLICT, "Giảng viên đang có lớp, không thể xóa"),
    TEACHER_INACTIVE(HttpStatus.CONFLICT, "Giảng viên đã nghỉ, không thể gán vào lớp"),
    COURSE_CODE_EXISTS(HttpStatus.CONFLICT, "Mã khóa học đã tồn tại"),
    CLASS_CODE_EXISTS(HttpStatus.CONFLICT, "Mã lớp đã tồn tại"),
    LEVEL_LANGUAGE_MISMATCH(HttpStatus.BAD_REQUEST, "Trình độ không thuộc ngôn ngữ đã chọn"),
    COURSE_HAS_CLASSES(HttpStatus.CONFLICT, "Khóa học đang có lớp, không thể xóa"),
    COURSE_LOCKED_FIELDS(HttpStatus.CONFLICT, "Không thể đổi số buổi/trình độ khi khóa học đã có lớp"),
    TEACHER_SCHEDULE_CONFLICT(HttpStatus.CONFLICT, "Trùng lịch giảng viên"),
    ROOM_SCHEDULE_CONFLICT(HttpStatus.CONFLICT, "Trùng lịch phòng học"),
    START_DATE_NOT_ON_SCHEDULE(HttpStatus.BAD_REQUEST, "Ngày khai giảng phải rơi vào một ngày học trong tuần"),
    MAX_BELOW_CONFIRMED(HttpStatus.CONFLICT, "Sĩ số tối đa không được nhỏ hơn số học viên đã xác nhận"),
    MAX_EXCEEDS_ROOM(HttpStatus.BAD_REQUEST, "Sĩ số tối đa vượt sức chứa phòng"),
    CLASS_LOCKED_FIELDS(HttpStatus.CONFLICT, "Lớp đã có học viên, không thể đổi lịch học/ngày khai giảng/khóa học"),
    CLASS_HAS_REGISTRATIONS(HttpStatus.CONFLICT, "Lớp đã có đơn đăng ký, hãy ngừng nhận đăng ký thay vì xóa"),
    CLASS_NOT_OPEN(HttpStatus.CONFLICT, "Lớp đã ngừng nhận đăng ký"),
    CLASS_ALREADY_STARTED(HttpStatus.CONFLICT, "Lớp đã khai giảng"),
    CLASS_FULL(HttpStatus.CONFLICT, "Lớp đã đạt sĩ số tối đa"),
    ALREADY_REGISTERED(HttpStatus.CONFLICT, "Bạn đã có đăng ký còn hiệu lực cho lớp này"),
    STUDENT_SCHEDULE_CONFLICT(HttpStatus.CONFLICT, "Lịch học trùng với lớp bạn đang học hoặc chờ duyệt"),
    SAME_COURSE_REGISTERED(HttpStatus.CONFLICT, "Bạn đã đăng ký lớp khác của cùng khóa học này"),
    INVALID_REGISTRATION_STATE(HttpStatus.CONFLICT, "Trạng thái đơn đăng ký không cho phép thao tác này"),
    TRANSFER_SAME_CLASS(HttpStatus.BAD_REQUEST, "Lớp mới phải khác lớp hiện tại"),
    TRANSFER_DIFFERENT_COURSE(HttpStatus.BAD_REQUEST, "Chỉ chuyển sang lớp cùng khóa học"),
    STUDENT_ALREADY_IN_CLASS(HttpStatus.CONFLICT, "Học viên đã có đăng ký còn hiệu lực ở lớp này"),
    CANCEL_DEADLINE_PASSED(HttpStatus.CONFLICT, "Không thể hủy sau ngày khai giảng"),
    CONCURRENT_UPDATE(HttpStatus.CONFLICT, "Dữ liệu vừa được người khác cập nhật, vui lòng tải lại"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Hệ thống đang gặp sự cố, vui lòng thử lại");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }
}
