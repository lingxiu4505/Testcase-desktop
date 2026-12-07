package com.tcm.backend.bug;

import com.tcm.backend.project.ProjectService;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.user.UserRepository;
import com.tcm.common.dto.BugDto;
import com.tcm.common.enums.BugStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** TV4 - Quan ly loi (SRS 3.7). Vong doi trang thai kiem tra boi BugStatus.canTransitionTo. */
@Service
@RequiredArgsConstructor
public class BugService {

    private final BugRepository bugRepository;
    private final BugHistoryRepository historyRepository;
    private final ProjectService projectService;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<BugDto> list(Long projectId) {
        return bugRepository.findByProjectId(projectId).stream().map(BugService::toDto).toList();
    }

    /** Tao Bug (thuong tu mot Test Result bi FAIL). */
    @Transactional
    public BugDto create(Long projectId, BugDto dto) {
        Bug bug = new Bug();
        bug.setProject(projectService.get(projectId));
        bug.setCode("BUG-%04d".formatted(bugRepository.countByProjectId(projectId) + 1));
        bug.setTitle(dto.title());
        bug.setDescription(dto.description());
        bug.setStepsToReproduce(dto.stepsToReproduce());
        bug.setSeverity(dto.severity());
        bug.setPriority(dto.priority());
        bug.setReporter(CurrentUser.get());
        // TODO(TV4): gan testCase/testResult tu dto, tu dong lay steps tu Test Case
        bugRepository.save(bug);
        log(bug, null, BugStatus.NEW, "Tao loi");
        return toDto(bug);
    }

    @Transactional
    public BugDto assign(Long bugId, Long developerId) {
        Bug bug = get(bugId);
        bug.setAssignee(userRepository.findById(developerId)
                .orElseThrow(() -> BusinessException.notFound("User", developerId)));
        if (bug.getStatus() == BugStatus.NEW) {
            changeStatus(bug, BugStatus.ASSIGNED, "Phan cong");
        }
        return toDto(bug);
    }

    @Transactional
    public BugDto transition(Long bugId, BugStatus target, String comment) {
        Bug bug = get(bugId);
        changeStatus(bug, target, comment);
        return toDto(bug);
    }

    private void changeStatus(Bug bug, BugStatus target, String comment) {
        BugStatus current = bug.getStatus();
        if (!current.canTransitionTo(target)) {
            throw BusinessException.badRequest("INVALID_TRANSITION",
                    "Khong the chuyen loi tu " + current + " sang " + target);
        }
        bug.setStatus(target);
        log(bug, current, target, comment);
    }

    private void log(Bug bug, BugStatus from, BugStatus to, String comment) {
        BugHistory h = new BugHistory();
        h.setBug(bug);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(CurrentUser.get());
        h.setComment(comment);
        historyRepository.save(h);
    }

    private Bug get(Long id) {
        return bugRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Bug", id));
    }

    private static BugDto toDto(Bug b) {
        return new BugDto(b.getId(), b.getProject().getId(), b.getCode(), b.getTitle(), b.getDescription(),
                b.getStepsToReproduce(), b.getSeverity(), b.getPriority(), b.getStatus(),
                b.getTestCase() == null ? null : b.getTestCase().getId(),
                b.getTestResult() == null ? null : b.getTestResult().getId(),
                b.getReporter().getId(),
                b.getAssignee() == null ? null : b.getAssignee().getId(),
                List.of());
    }
}
