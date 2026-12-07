package com.tcm.desktop.feature.bug;

import com.tcm.common.enums.BugStatus;

/** Nhan hien thi cho trang thai va nut chuyen trang thai Bug. */
public final class BugLabels {

    private BugLabels() {
    }

    public static String status(BugStatus s) {
        if (s == null) {
            return "";
        }
        return switch (s) {
            case NEW -> "Moi";
            case ASSIGNED -> "Da phan cong";
            case IN_PROGRESS -> "Dang xu ly";
            case FIXED -> "Da sua";
            case RETEST -> "Kiem thu lai";
            case CLOSED -> "Da dong";
            case REOPENED -> "Mo lai";
        };
    }

    /** Chu tren nut dua loi sang trang thai target. */
    public static String action(BugStatus target) {
        return switch (target) {
            case ASSIGNED -> "Phan cong";
            case IN_PROGRESS -> "Bat dau xu ly";
            case FIXED -> "Da sua xong";
            case RETEST -> "Chuyen kiem thu lai";
            case CLOSED -> "Dong loi (Pass)";
            case REOPENED -> "Mo lai (Fail)";
            case NEW -> "Moi";
        };
    }

    /** Mo lai loi nen ghi ro ly do; cac buoc khac ghi chu tuy chon. */
    public static boolean commentRecommended(BugStatus target) {
        return target == BugStatus.REOPENED || target == BugStatus.FIXED;
    }
}
