package com.tcm.desktop.feature.auth;

import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuAccessTest {

    @Test
    void suaYeuCau_tranhDeveloper() {
        assertTrue(MenuAccess.canEditRequirements(Role.ADMIN));
        assertTrue(MenuAccess.canEditRequirements(Role.PROJECT_MANAGER));
        assertTrue(MenuAccess.canEditRequirements(Role.TESTER));
        assertFalse(MenuAccess.canEditRequirements(Role.DEVELOPER));
        assertFalse(MenuAccess.canEditRequirements(null));
    }

    @Test
    void nhanTestCase_chiTester() {
        assertTrue(MenuAccess.canClaimTestCases(Role.TESTER));
        assertFalse(MenuAccess.canClaimTestCases(Role.PROJECT_MANAGER));
        assertFalse(MenuAccess.canClaimTestCases(Role.ADMIN));
        assertFalse(MenuAccess.canClaimTestCases(Role.DEVELOPER));
    }

    @Test
    void quanLyTaiKhoan_chiAdmin() {
        assertTrue(MenuAccess.canManageUsers(Role.ADMIN));
        assertFalse(MenuAccess.canManageUsers(Role.PROJECT_MANAGER));
        assertFalse(MenuAccess.canManageUsers(Role.TESTER));
        assertFalse(MenuAccess.canManageUsers(Role.DEVELOPER));
        assertFalse(MenuAccess.canManageUsers(null));
    }

    @Test
    void developer_khongSinhTestCaseVaKhongThucThi() {
        assertFalse(MenuAccess.canGenerateTestCases(Role.DEVELOPER));
        assertFalse(MenuAccess.canRunTests(Role.DEVELOPER));
        assertTrue(MenuAccess.canGenerateTestCases(Role.TESTER));
        assertTrue(MenuAccess.canRunTests(Role.TESTER));
    }

    @Test
    void quanLyDuAn_PMVaAdmin() {
        assertTrue(MenuAccess.canManageProjects(Role.ADMIN));
        assertTrue(MenuAccess.canManageProjects(Role.PROJECT_MANAGER));
        assertFalse(MenuAccess.canManageProjects(Role.TESTER));
        assertFalse(MenuAccess.canManageProjects(Role.DEVELOPER));
    }
}
