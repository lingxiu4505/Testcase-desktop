package com.tcm.desktop.feature.testrun;

import com.tcm.common.enums.TestRunStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Nhan hien thi cho man hinh thuc thi kiem thu. */
public final class TestRunTexts {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private TestRunTexts() {
    }

    public static String runStatus(TestRunStatus s) {
        if (s == null) {
            return "";
        }
        return switch (s) {
            case PLANNED -> "Kế hoạch";
            case IN_PROGRESS -> "Đang thực hiện";
            case COMPLETED -> "Hoàn thành";
        };
    }

    /** Thoi diem theo mui gio may nguoi dung. */
    public static String time(Instant t, ZoneId zone) {
        return t == null ? "" : DATE_TIME.format(t.atZone(zone));
    }

    public static String time(Instant t) {
        return time(t, ZoneId.systemDefault());
    }

    public static String date(LocalDate d) {
        return d == null ? "" : DATE.format(d);
    }
}
