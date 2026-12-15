package com.hnv.racodesk.studenthome.service;

import com.hnv.racodesk.studenthome.dto.DayScheduleDto;
import com.hnv.racodesk.studenthome.dto.StudentClassDto;
import com.hnv.racodesk.studenthome.dto.SummaryDto;
import java.util.List;

public interface StudentHomeService {

    SummaryDto summary(Long studentId);

    /** tab = ONGOING (đơn CONFIRMED, lớp chưa kết thúc) hoặc COMPLETED. */
    List<StudentClassDto> classes(Long studentId, String tab);

    /** month dạng yyyy-MM, trong khoảng ±12 tháng so với hiện tại. */
    List<DayScheduleDto> schedule(Long studentId, String month);
}
