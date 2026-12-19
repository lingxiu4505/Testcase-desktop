package com.tcm.common.enums;

/**
 * Ai duoc dua Bug sang mot trang thai (SRS 3.7). Dung chung cho backend (kiem tra quyen that)
 * va desktop (chi hien cac nut hop le):
 * <ul>
 *   <li>IN_PROGRESS, FIXED: chi Developer dang duoc giao xu ly loi.</li>
 *   <li>ASSIGNED (phan cong), RETEST, CLOSED, REOPENED: ben kiem thu - Tester, Project Manager.</li>
 *   <li>Admin (quan tri he thong) chi xem, khong tham gia vong doi Bug.</li>
 * </ul>
 */
public enum BugActor {
    /** Developer dang duoc giao loi. */
    ASSIGNEE,
    /** Ben kiem thu: Tester, Project Manager (Admin va Developer khong). */
    QA;

    /** Ai duoc chuyen loi sang trang thai target. NEW chi co khi tao loi nen khong co ai. */
    public static BugActor forTarget(BugStatus target) {
        return switch (target) {
            case IN_PROGRESS, FIXED -> ASSIGNEE;
            case ASSIGNED, RETEST, CLOSED, REOPENED -> QA;
            case NEW -> throw new IllegalArgumentException("Không thể chuyển lỗi về trạng thái Mới");
        };
    }

    /**
     * @param role       vai tro nguoi thao tac
     * @param isAssignee nguoi thao tac co phai Developer dang duoc giao loi khong
     */
    public boolean allows(Role role, boolean isAssignee) {
        return switch (this) {
            case ASSIGNEE -> isAssignee;
            case QA -> role == Role.TESTER || role == Role.PROJECT_MANAGER;
        };
    }

    /** Tien ich: nguoi (role, isAssignee) co duoc chuyen loi sang target khong. */
    public static boolean canMoveTo(BugStatus target, Role role, boolean isAssignee) {
        return target != BugStatus.NEW && forTarget(target).allows(role, isAssignee);
    }
}
