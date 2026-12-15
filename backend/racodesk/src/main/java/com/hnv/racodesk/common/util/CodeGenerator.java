package com.hnv.racodesk.common.util;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class CodeGenerator {

    /** Bỏ 0 O 1 I cho dễ đọc. */
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private final SecureRandom random = new SecureRandom();

    /** DK-YYYYMMDD-XXXXX. Không thử lại ở đây: trùng mã do service bắt uk_registrations_code. */
    public String registrationCode(LocalDate date) {
        StringBuilder sb = new StringBuilder("DK-").append(date.format(DATE)).append('-');
        for (int i = 0; i < 5; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
