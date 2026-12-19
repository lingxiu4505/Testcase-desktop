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

    /** Sinh Test Case AI: Tester, PM, Admin (Developer khong thiet ke Test Case). */
    public static boolean canGenerateTestCases(Role role) {
        return role == Role.ADMIN || role == Role.PROJECT_MANAGER || role == Role.TESTER;
    }

    /** Thuc thi kiem thu (Test Run): Tester, PM, Admin. */
    public static boolean canRunTests(Role role) {
        return role == Role.ADMIN || role == Role.PROJECT_MANAGER || role == Role.TESTER;
    }

    /** Them/sua/xoa du an, thanh vien, module, phan cong: PM, Admin. */
    public static boolean canManageProjects(Role role) {
        return role == Role.ADMIN || role == Role.PROJECT_MANAGER;
    }

    /** Yeu cau phan mem - import tai lieu, them, sua: Admin, PM, Tester. Developer chi xem. */
    public static boolean canEditRequirements(Role role) {
        return role == Role.ADMIN || role == Role.PROJECT_MANAGER || role == Role.TESTER;
    }

    /** Xoa yeu cau (go lien ket Test Case): Admin, PM. */
    public static boolean canDeleteRequirements(Role role) {
        return role == Role.ADMIN || role == Role.PROJECT_MANAGER;
    }
}
