package com.tcm.desktop.feature.auth;

import com.tcm.common.enums.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuAccessTest {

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
        assertTrue(MenuAccess.canGenerateTestCases(Role.PROJECT_MANAGER));
        // Admin quan tri he thong, khong lam chuyen mon sinh Test Case
        assertFalse(MenuAccess.canGenerateTestCases(Role.ADMIN));
        // Test Case: Admin, Developer chi xem; phan cong chi PM
        assertTrue(MenuAccess.canEditTestCases(Role.TESTER));
        assertTrue(MenuAccess.canEditTestCases(Role.PROJECT_MANAGER));
        assertFalse(MenuAccess.canEditTestCases(Role.ADMIN));
        assertFalse(MenuAccess.canEditTestCases(Role.DEVELOPER));
        assertTrue(MenuAccess.canAssignTestCases(Role.PROJECT_MANAGER));
        assertFalse(MenuAccess.canAssignTestCases(Role.ADMIN));
        assertFalse(MenuAccess.canAssignTestCases(Role.TESTER));
        assertTrue(MenuAccess.canRunTests(Role.TESTER));
    }

    @Test
    void quanLyDuAn_PMVaAdmin() {
        assertTrue(MenuAccess.canManageProjects(Role.ADMIN));
        assertTrue(MenuAccess.canManageProjects(Role.PROJECT_MANAGER));
        assertFalse(MenuAccess.canManageProjects(Role.TESTER));
        assertFalse(MenuAccess.canManageProjects(Role.DEVELOPER));
    }

    @Test
    void yeuCau_adminVaDeveloperChiXem_testerKhongXoa() {
        assertFalse(MenuAccess.canEditRequirements(Role.ADMIN));
        assertTrue(MenuAccess.canEditRequirements(Role.PROJECT_MANAGER));
        assertTrue(MenuAccess.canEditRequirements(Role.TESTER));
        assertFalse(MenuAccess.canEditRequirements(Role.DEVELOPER));
        assertFalse(MenuAccess.canEditRequirements(null));

        assertFalse(MenuAccess.canDeleteRequirements(Role.ADMIN));
        assertTrue(MenuAccess.canDeleteRequirements(Role.PROJECT_MANAGER));
        assertFalse(MenuAccess.canDeleteRequirements(Role.TESTER));
        assertFalse(MenuAccess.canDeleteRequirements(Role.DEVELOPER));
        assertFalse(MenuAccess.canDeleteRequirements(null));
    }

    @Test
    void testRun_adminChiXem_chiPmXoa() {
        assertFalse(MenuAccess.canRunTests(Role.ADMIN));
        assertTrue(MenuAccess.canRunTests(Role.TESTER));
        assertTrue(MenuAccess.canRunTests(Role.PROJECT_MANAGER));
        assertTrue(MenuAccess.canViewTestRuns(Role.ADMIN));
        assertFalse(MenuAccess.canViewTestRuns(Role.DEVELOPER));
        assertTrue(MenuAccess.canDeleteTestRuns(Role.PROJECT_MANAGER));
        assertFalse(MenuAccess.canDeleteTestRuns(Role.ADMIN));
        assertFalse(MenuAccess.canDeleteTestRuns(Role.TESTER));
    }
}
