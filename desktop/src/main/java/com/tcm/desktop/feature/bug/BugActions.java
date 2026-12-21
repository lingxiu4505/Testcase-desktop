package com.tcm.desktop.feature.bug;

import com.tcm.common.dto.BugDto;
import com.tcm.common.enums.BugActor;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Role;

import java.util.List;
import java.util.Objects;

/**
 * Nut nao duoc hien tren man hinh Bug cho nguoi dung hien tai (SRS 3.7).
 * Chi an/hien giao dien - backend van kiem tra lai (cung quy tac BugActor).
 */
public final class BugActions {

    private BugActions() {
    }

    /**
     * Cac trang thai ke tiep hop le ma nguoi dung duoc phep chuyen, theo thu tu cua BugStatus.
     * ASSIGNED khong nam o day vi di qua chuc nang "Phan cong".
     */
    public static List<BugStatus> allowedTargets(BugDto bug, Long userId, Role role) {
        if (bug == null || bug.status() == null || role == null || role == Role.ADMIN) {
            return List.of();   // Admin chi xem
        }
        boolean isAssignee = isAssignee(bug, userId);
        return bug.status().nextStatuses().stream()
                .filter(s -> s != BugStatus.ASSIGNED)
                .filter(s -> BugActor.canMoveTo(s, role, isAssignee))
                .sorted()
                .toList();
    }

    /** Phan cong / chuyen giao Developer: Tester, PM; loi chua dong. Admin chi xem. */
    public static boolean canAssign(BugDto bug, Role role) {
        return bug != null && bug.status() != BugStatus.CLOSED && canCreate(role);
    }

    /** Tao loi: Tester, PM. */
    public static boolean canCreate(Role role) {
        return role != Role.ADMIN && BugActor.QA.allows(role, false);
    }

    /** Sua noi dung loi: nguoi bao loi, PM. Admin chi xem. */
    public static boolean canEdit(BugDto bug, Long userId, Role role) {
        if (bug == null || role == null || role == Role.ADMIN) {
            return false;
        }
        return role == Role.PROJECT_MANAGER
                || (userId != null && Objects.equals(bug.reporterId(), userId));
    }

    /** Dinh kem minh chung: moi thanh vien du an tru Admin (Admin chi xem). */
    public static boolean canAttach(BugDto bug, Role role) {
        return bug != null && role != null && role != Role.ADMIN;
    }

    /** Ly do khoa nut "Thêm minh chứng" (hien tooltip); null = duoc them. */
    public static String attachLockReason(BugDto bug, Role role) {
        if (role == Role.ADMIN) {
            return "Admin chỉ được xem minh chứng";
        }
        if (bug == null) {
            return "Chọn một lỗi để thêm minh chứng";
        }
        return canAttach(bug, role) ? null : "Bạn không có quyền thêm minh chứng";
    }

    public static boolean isAssignee(BugDto bug, Long userId) {
        return bug != null && userId != null && Objects.equals(bug.assigneeId(), userId);
    }
}
