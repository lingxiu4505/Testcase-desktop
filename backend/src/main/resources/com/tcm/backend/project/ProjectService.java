package com.tcm.backend.project;

import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.user.User;
import com.tcm.backend.user.UserRepository;
import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** TV1 - Quan ly du an, thanh vien, module (SRS 3.2). */
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProductModuleRepository moduleRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ProjectDto> listMine() {
        User me = CurrentUser.get();
        List<Project> projects = me.getRole() == Role.ADMIN
                ? projectRepository.findAll()
                : projectRepository.findAccessibleBy(me.getId());
        return projects.stream().map(ProjectMapper::toDto).toList();
    }

    @Transactional
    public ProjectDto create(ProjectDto dto) {
        Project p = new Project();
        apply(p, dto);
        p.setOwner(CurrentUser.get());
        return ProjectMapper.toDto(projectRepository.save(p));
    }

    @Transactional
    public ProjectDto update(Long id, ProjectDto dto) {
        Project p = get(id);
        apply(p, dto);
        return ProjectMapper.toDto(p);
    }

    @Transactional
    public void delete(Long id) {
        projectRepository.delete(get(id));
    }

    @Transactional
    public void addMember(Long projectId, Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> BusinessException.notFound("User", userId));
        get(projectId).getMembers().add(user);
    }

    @Transactional
    public void removeMember(Long projectId, Long userId) {
        get(projectId).getMembers().removeIf(u -> u.getId().equals(userId));
    }

    @Transactional(readOnly = true)
    public List<ModuleDto> listModules(Long projectId) {
        return moduleRepository.findByProjectId(projectId).stream().map(ProjectMapper::toDto).toList();
    }

    @Transactional
    public ModuleDto createModule(Long projectId, ModuleDto dto) {
        ProductModule m = new ProductModule();
        m.setProject(get(projectId));
        m.setName(dto.name());
        m.setDescription(dto.description());
        if (dto.parentId() != null) {
            m.setParent(moduleRepository.findById(dto.parentId())
                    .orElseThrow(() -> BusinessException.notFound("Module", dto.parentId())));
        }
        return ProjectMapper.toDto(moduleRepository.save(m));
    }

    // TODO(TV1): phan cong nhiem vu (TestAssignment), kiem tra quyen PM/thanh vien du an

    public Project get(Long id) {
        return projectRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Project", id));
    }

    private void apply(Project p, ProjectDto dto) {
        p.setCode(dto.code());
        p.setName(dto.name());
        p.setDescription(dto.description());
        if (dto.status() != null) {
            p.setStatus(dto.status());
        }
        p.setStartDate(dto.startDate());
        p.setEndDate(dto.endDate());
    }
}
