package com.hnv.racodesk.studenthome.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** nextSession = buổi sớm nhất chưa kết thúc (buổi đang diễn ra vẫn tính); null nếu không còn buổi nào. */
@Getter
@AllArgsConstructor
public class SummaryDto {

    private String fullName;

    private int sessionsThisWeek;

    private int activeClasses;

    private SessionDto nextSession;
}
