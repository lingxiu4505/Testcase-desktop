package com.tcm.backend.project;

import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.user.User;
import com.tcm.common.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * TV1 - Kiem tra quyen truy cap du lieu theo du an. Dung chung cho moi mang:
 * <pre>
 *   private final ProjectAccess projectAccess;
 *   ...
 *   Project p = projectAccess.check(projectId);        // xem du lieu du an
 *   Project p = projectAccess.checkManage(projectId);  // thao tac quan ly (PM/Admin)
 * </pre>
 * Hoac trong controller: {@code @PreAuthorize("@projectAccess.canView(#projectId)")}.
 *
 * <p>Quy tac: Admin xem moi du an va quan ly du an (thanh vien, module); du lieu nghiep vu
 * (yeu cau, Test Case, Test Run, Bug) Admin chi xem. Nguoi khac phai la chu du an hoac thanh vien.
 * Du an khong ton tai -> 404, khong thuoc du an -> 403.
 *
 * <p>Khong dat @Transactional o day: goi tu service se tham gia transaction cua service,
 * tranh viec loi 403 danh dau rollback-only len transaction cua noi goi.
 */
@Component("projectAccess")
@RequiredArgsConstructor
public class ProjectAccess {

    private final ProjectRepository projectRepository;

    /** Nguoi dung hien tai duoc xem/sua du lieu nghiep vu cua du an (yeu cau, test case, bug...). */
    public Project check(Long projectId) {
        Project project = load(projectId);
        User me = CurrentUser.get();
        if (!isAdmin(me) && !isParticipant(projectId, me)) {
            throw forbidden("Bạn không phải thành viên của dự án này");
        }
        return project;
    }

    /** Thao tac quan ly du an (thanh vien, module, phan cong): Admin, hoac PM thuoc du an. */
    public Project checkManage(Long projectId) {
        Project project = check(projectId);
        User me = CurrentUser.get();
        if (!isAdmin(me) && me.getRole() != Role.PROJECT_MANAGER) {
            throw forbidden("Chỉ Project Manager hoặc Admin mới được quản lý dự án");
        }
        return project;
    }

    /** Xoa du an: chi Admin hoac chu du an. */
    public Project checkOwner(Long projectId) {
        Project project = load(projectId);
        User me = CurrentUser.get();
        if (!isAdmin(me) && !project.getOwner().getId().equals(me.getId())) {
            throw forbidden("Chỉ chủ dự án hoặc Admin mới được thực hiện thao tác này");
        }
        return project;
    }

    /** Ban boolean cho @PreAuthorize; khong nem loi 404 (du an khong ton tai -> false). */
    public boolean canView(Long projectId) {
        User me = CurrentUser.get();
        return isAdmin(me) || isParticipant(projectId, me);
    }

    /**
     * Yeu cau phan mem (SRS 3.3): import tai lieu, them, sua. Chi PM/Tester thuoc du an - nguoi lam
     * chuyen mon kiem thu. Admin (quan tri he thong) va Developer chi duoc xem.
     */
    public boolean canEditRequirements(Long projectId) {
        return isTestDesignerIn(projectId);
    }

    /** Xoa yeu cau (go lien ket Test Case cua nguoi khac): chi PM thuoc du an. */
    public boolean canDeleteRequirements(Long projectId) {
        User me = CurrentUser.get();
        return me.getRole() == Role.PROJECT_MANAGER && isParticipant(projectId, me);
    }

    /** Sinh / duyet Test Case bang AI (SRS 3.4): chi PM/Tester thuoc du an; Admin, Developer khong. */
    public boolean canUseAi(Long projectId) {
        return isTestDesignerIn(projectId);
    }

    /**
     * Dieu phoi cong viec kiem thu (phan cong Test Case, xoa Test Run...): chi PM thuoc du an.
     * Admin quan tri he thong, khong dieu phoi cong viec kiem thu.
     */
    public Project checkProjectManager(Long projectId) {
        Project project = check(projectId);
        User me = CurrentUser.get();
        if (me.getRole() != Role.PROJECT_MANAGER) {
            throw forbidden("Chỉ Project Manager của dự án mới được thực hiện thao tác này");
        }
        return project;
    }

    private boolean isTestDesignerIn(Long projectId) {
        User me = CurrentUser.get();
        return (me.getRole() == Role.PROJECT_MANAGER || me.getRole() == Role.TESTER) && isParticipant(projectId, me);
    }

    private Project load(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> BusinessException.notFound("Project", projectId));
    }

    private boolean isParticipant(Long projectId, User user) {
        return projectRepository.isOwnerOrMember(projectId, user.getId());
    }

    private static boolean isAdmin(User user) {
        return user.getRole() == Role.ADMIN;
    }

    private static BusinessException forbidden(String message) {
        return new BusinessException(HttpStatus.FORBIDDEN, "PROJECT_FORBIDDEN", message);
    }
}
