package com.tcm.desktop.feature.bug;

import com.tcm.common.dto.BugDto;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.Severity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BugActionsTest {

    @Test
    void lyDoKhoaNutThemMinhChung() {
        BugDto b = bug(BugStatus.NEW, null);
        assertEquals("Admin chỉ được xem minh chứng", BugActions.attachLockReason(b, Role.ADMIN));
        assertEquals("Chọn một lỗi để thêm minh chứng", BugActions.attachLockReason(null, Role.TESTER));
        assertEquals(null, BugActions.attachLockReason(b, Role.DEVELOPER));
        assertEquals(null, BugActions.attachLockReason(b, Role.TESTER));
        assertTrue(BugActions.attachLockReason(b, null) != null);
    }

    private static final long REPORTER = 1L;
    private static final long DEV = 2L;
    private static final long OTHER = 3L;

    static BugDto bug(BugStatus status, Long assigneeId) {
        return new BugDto(10L, 1L, "BUG-0001", "Loi", null, null, Severity.MAJOR, Priority.HIGH, status,
                null, null, REPORTER, assigneeId, List.of());
    }

    @Test
    void developerDuocGiao_chiThayBuocCuaMinh() {
        assertEquals(List.of(BugStatus.IN_PROGRESS),
                BugActions.allowedTargets(bug(BugStatus.ASSIGNED, DEV), DEV, Role.DEVELOPER));
        assertEquals(List.of(BugStatus.FIXED),
                BugActions.allowedTargets(bug(BugStatus.IN_PROGRESS, DEV), DEV, Role.DEVELOPER));
        assertEquals(List.of(BugStatus.IN_PROGRESS),
                BugActions.allowedTargets(bug(BugStatus.REOPENED, DEV), DEV, Role.DEVELOPER));
        // Developer khong retest / dong loi
        assertEquals(List.of(), BugActions.allowedTargets(bug(BugStatus.FIXED, DEV), DEV, Role.DEVELOPER));
        assertEquals(List.of(), BugActions.allowedTargets(bug(BugStatus.RETEST, DEV), DEV, Role.DEVELOPER));
    }

    @Test
    void developerKhac_khongThayNutNao() {
        assertEquals(List.of(), BugActions.allowedTargets(bug(BugStatus.ASSIGNED, DEV), OTHER, Role.DEVELOPER));
    }

    @Test
    void tester_retestDongMoLai_khongSuaLoiThay() {
        assertEquals(List.of(), BugActions.allowedTargets(bug(BugStatus.ASSIGNED, DEV), REPORTER, Role.TESTER));
        assertEquals(List.of(BugStatus.RETEST),
                BugActions.allowedTargets(bug(BugStatus.FIXED, DEV), REPORTER, Role.TESTER));
        assertEquals(List.of(BugStatus.CLOSED, BugStatus.REOPENED),
                BugActions.allowedTargets(bug(BugStatus.RETEST, DEV), REPORTER, Role.TESTER));
        assertEquals(List.of(), BugActions.allowedTargets(bug(BugStatus.CLOSED, DEV), REPORTER, Role.ADMIN));
    }

    @Test
    void loiMoi_khongCoNutTrangThai_maDungNutPhanCong() {
        BugDto b = bug(BugStatus.NEW, null);
        assertEquals(List.of(), BugActions.allowedTargets(b, REPORTER, Role.TESTER));
        assertTrue(BugActions.canAssign(b, Role.TESTER));
        assertTrue(BugActions.canAssign(b, Role.PROJECT_MANAGER));
        assertFalse(BugActions.canAssign(b, Role.DEVELOPER));
        assertFalse(BugActions.canAssign(bug(BugStatus.CLOSED, DEV), Role.ADMIN));
        assertFalse(BugActions.canAssign(null, Role.ADMIN));
    }

    @Test
    void quyenTaoVaSua() {
        assertTrue(BugActions.canCreate(Role.TESTER));
        assertFalse(BugActions.canCreate(Role.DEVELOPER));
        BugDto b = bug(BugStatus.NEW, null);
        assertTrue(BugActions.canEdit(b, REPORTER, Role.TESTER));
        assertFalse(BugActions.canEdit(b, OTHER, Role.TESTER));
        assertTrue(BugActions.canEdit(b, OTHER, Role.PROJECT_MANAGER));
        assertFalse(BugActions.canEdit(null, REPORTER, Role.ADMIN));
        assertFalse(BugActions.canEdit(b, REPORTER, null));
    }

    @Test
    void duLieuThieu_khongLoi() {
        assertEquals(List.of(), BugActions.allowedTargets(null, DEV, Role.DEVELOPER));
        assertEquals(List.of(), BugActions.allowedTargets(bug(BugStatus.ASSIGNED, DEV), DEV, null));
        assertFalse(BugActions.isAssignee(bug(BugStatus.ASSIGNED, null), null));
    }

    @Test
    void nhanHienThi_duChoMoiTrangThai() {
        for (BugStatus s : BugStatus.values()) {
            assertFalse(BugLabels.status(s).isBlank());
            assertFalse(BugLabels.action(s).isBlank());
        }
        assertEquals("", BugLabels.status(null));
        assertTrue(BugLabels.commentRecommended(BugStatus.REOPENED));
        assertFalse(BugLabels.commentRecommended(BugStatus.CLOSED));
    }

    @Test
    void admin_chiXemBug() {
        assertFalse(BugActions.canCreate(Role.ADMIN));
        assertFalse(BugActions.canAssign(bug(BugStatus.NEW, null), Role.ADMIN));
        assertFalse(BugActions.canEdit(bug(BugStatus.NEW, null), REPORTER, Role.ADMIN));
        assertFalse(BugActions.canAttach(bug(BugStatus.NEW, null), Role.ADMIN));
        assertEquals(List.of(), BugActions.allowedTargets(bug(BugStatus.RETEST, DEV), OTHER, Role.ADMIN));

        assertTrue(BugActions.canCreate(Role.TESTER));
        assertTrue(BugActions.canAttach(bug(BugStatus.NEW, null), Role.DEVELOPER));
        assertTrue(BugActions.canEdit(bug(BugStatus.NEW, null), OTHER, Role.PROJECT_MANAGER));
    }
}
