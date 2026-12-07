package com.tcm.common.enums;

/**
 * Ai duoc dua Bug sang mot trang thai (SRS 3.7). Dung chung cho backend (kiem tra quyen that)
 * va desktop (chi hien cac nut hop le):
 * <ul>
 *   <li>IN_PROGRESS, FIXED: chi Developer dang duoc giao xu ly loi.</li>
 *   <li>ASSIGNED (phan cong), RETEST, CLOSED, REOPENED: ben kiem thu - Tester, Project Manager, Admin.</li>
 * </ul>
 */
public enum BugActor {
    /** Developer dang duoc giao loi. */
    ASSIGNEE,
    /** Ben kiem thu: moi vai tro tru Developer. */
    QA;

    /** Ai duoc chuyen loi sang trang thai target. NEW chi co khi tao loi nen khong co ai. */
    public static BugActor forTarget(BugStatus target) {
        return switch (target) {
            case IN_PROGRESS, FIXED -> ASSIGNEE;
            case ASSIGNED, RETEST, CLOSED, REOPENED -> QA;
            case NEW -> throw new IllegalArgumentException("Khong the chuyen loi ve trang thai NEW");
        };
    }

    /**
     * @param role       vai tro nguoi thao tac
     * @param isAssignee nguoi thao tac co phai Developer dang duoc giao loi khong
     */
    public boolean allows(Role role, boolean isAssignee) {
        return switch (this) {
            case ASSIGNEE -> isAssignee;
            case QA -> role != null && role != Role.DEVELOPER;
        };
    }

    /** Tien ich: nguoi (role, isAssignee) co duoc chuyen loi sang target khong. */
    public static boolean canMoveTo(BugStatus target, Role role, boolean isAssignee) {
        return target != BugStatus.NEW && forTarget(target).allows(role, isAssignee);
    }
}
