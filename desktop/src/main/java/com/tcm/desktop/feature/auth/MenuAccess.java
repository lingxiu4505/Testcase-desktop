package com.tcm.desktop.feature.auth;

import com.tcm.common.enums.Role;

/**
 * Quy tac hien thi muc menu theo vai tro (SRS muc 2). Chi la an/hien giao dien -
 * quyen thuc su van do backend kiem tra.
 */
public final class MenuAccess {

    private MenuAccess() {
    }

    /** Quan ly tai khoan: chi Admin. */
    public static boolean canManageUsers(Role role) {
        return role == Role.ADMIN;
    }

    /**
     * Sinh Test Case AI: chi Tester, PM (nguoi lam chuyen mon). Admin quan tri he thong,
     * Developer khong thiet ke Test Case. Backend: ProjectAccess.canUseAi.
     */
    public static boolean canGenerateTestCases(Role role) {
        return role == Role.PROJECT_MANAGER || role == Role.TESTER;
    }

    /** Them/sua/xoa/import Test Case: Tester, PM. Admin va Developer chi xem. */
    public static boolean canEditTestCases(Role role) {
        return role == Role.PROJECT_MANAGER || role == Role.TESTER;
    }

    /** Phan cong Test Case cho Tester: chi PM. */
    public static boolean canAssignTestCases(Role role) {
        return role == Role.PROJECT_MANAGER;
    }

    /** Thuc thi kiem thu (tao Test Run, ghi ket qua, minh chung, bao loi): Tester, PM. */
    public static boolean canRunTests(Role role) {
        return role == Role.PROJECT_MANAGER || role == Role.TESTER;
    }

    /** Menu Thuc thi kiem thu: Tester, PM, Admin (Admin chi xem). Developer khong co menu nay. */
    public static boolean canViewTestRuns(Role role) {
        return role == Role.ADMIN || role == Role.PROJECT_MANAGER || role == Role.TESTER;
    }

    /** Xoa Test Run: chi PM. */
    public static boolean canDeleteTestRuns(Role role) {
        return role == Role.PROJECT_MANAGER;
    }

    /** Them/sua/xoa du an, thanh vien, module, phan cong: PM, Admin. */
    public static boolean canManageProjects(Role role) {
        return role == Role.ADMIN || role == Role.PROJECT_MANAGER;
    }

    /** Yeu cau phan mem - import tai lieu, them, sua: PM, Tester. Admin va Developer chi xem. */
    public static boolean canEditRequirements(Role role) {
        return role == Role.PROJECT_MANAGER || role == Role.TESTER;
    }

    /** Xoa yeu cau (go lien ket Test Case): chi PM. */
    public static boolean canDeleteRequirements(Role role) {
        return role == Role.PROJECT_MANAGER;
    }

    /** Tu nhan / tra lai Test Case: Tester (PM dung nut Phan cong). */
    public static boolean canClaimTestCases(Role role) {
        return role == Role.TESTER;
    }
}
