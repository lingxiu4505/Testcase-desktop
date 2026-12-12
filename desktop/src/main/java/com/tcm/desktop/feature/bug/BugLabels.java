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
            case NEW -> "Mới";
            case ASSIGNED -> "Đã phân công";
            case IN_PROGRESS -> "Đang xử lý";
            case FIXED -> "Đã sửa";
            case RETEST -> "Kiểm thử lại";
            case CLOSED -> "Đã đóng";
            case REOPENED -> "Mở lại";
        };
    }

    /** Chu tren nut dua loi sang trang thai target. */
    public static String action(BugStatus target) {
        return switch (target) {
            case ASSIGNED -> "Phân công";
            case IN_PROGRESS -> "Bắt đầu xử lý";
            case FIXED -> "Đã sửa xong";
            case RETEST -> "Chuyển kiểm thử lại";
            case CLOSED -> "Đóng lỗi (Pass)";
            case REOPENED -> "Mở lại (Fail)";
            case NEW -> "Mới";
        };
    }

    /** Mo lai loi nen ghi ro ly do; cac buoc khac ghi chu tuy chon. */
    public static boolean commentRecommended(BugStatus target) {
        return target == BugStatus.REOPENED || target == BugStatus.FIXED;
    }
}
