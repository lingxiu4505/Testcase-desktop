package com.tcm.desktop.feature.project;

import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.TestAssignmentDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.AssignmentStatus;
import com.tcm.common.enums.ProjectStatus;
import com.tcm.desktop.util.Vi;
import javafx.beans.binding.Bindings;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Dialog them/sua du an, module, phan cong. Tra ve DTO de controller goi API. */
final class ProjectDialogs {

    /** Muc "khong chon" trong ComboBox module (ComboBox khong xu ly tot item null). */
    private static final ModuleTree.Entry NO_MODULE =
            new ModuleTree.Entry(new ModuleDto(null, null, null, "(Không có)", null), 0);

    private ProjectDialogs() {
    }

    /** @param current null = them moi */
    static Optional<ProjectDto> project(ProjectDto current) {
        TextField code = new TextField(current == null ? "" : current.code());
        code.setPromptText("VD: SHOP, CRM-01 (tối đa 20 ký tự)");
        TextField name = new TextField(current == null ? "" : current.name());
        TextArea description = new TextArea(current == null ? "" : nullToEmpty(current.description()));
        description.setPrefRowCount(3);
        description.setWrapText(true);
        ComboBox<ProjectStatus> status = new ComboBox<>();
        Vi.fill(status, ProjectStatus.class);
        status.setValue(current == null || current.status() == null ? ProjectStatus.ACTIVE : current.status());
        DatePicker start = new DatePicker(current == null ? null : current.startDate());
        DatePicker end = new DatePicker(current == null ? null : current.endDate());
        start.setConverter(ProjectDates.converter());
        end.setConverter(ProjectDates.converter());
        start.setPromptText("dd/mm/yyyy");
        end.setPromptText("dd/mm/yyyy");

        var invalid = Bindings.createBooleanBinding(
                () -> code.getText().isBlank() || code.getText().trim().length() > 20 || name.getText().isBlank()
                        || (start.getValue() != null && end.getValue() != null
                        && end.getValue().isBefore(start.getValue())),
                code.textProperty(), name.textProperty(), start.valueProperty(), end.valueProperty());

        return new FormDialog<ProjectDto>(current == null ? "Thêm dự án" : "Sửa dự án")
                .field("Mã dự án *", code)
                .field("Tên dự án *", name)
                .field("Mô tả", description)
                .field("Trạng thái", status)
                .field("Ngày bắt đầu", start)
                .field("Ngày kết thúc", end)
                .disableSaveWhen(invalid)
                .show(() -> new ProjectDto(current == null ? null : current.id(), code.getText().trim(),
                        name.getText().trim(), emptyToNull(description.getText()), status.getValue(),
                        start.getValue(), end.getValue()));
    }

    /**
     * @param current     null = them moi
     * @param modules     tat ca module cua du an (de chon module cha)
     * @param defaultParent module cha mac dinh khi them moi (co the null)
     */
    static Optional<ModuleDto> module(ModuleDto current, List<ModuleDto> modules, ModuleDto defaultParent) {
        TextField name = new TextField(current == null ? "" : current.name());
        TextArea description = new TextArea(current == null ? "" : nullToEmpty(current.description()));
        description.setPrefRowCount(3);
        description.setWrapText(true);

        ModuleTree tree = new ModuleTree(modules);
        // khi sua: khong duoc chon chinh no hoac con chau lam cha
        Set<Long> excluded = current == null ? Set.of() : tree.selfAndDescendants(current.id());
        List<ModuleTree.Entry> parents = new ArrayList<>();
        parents.add(NO_MODULE);
        tree.flatten().stream().filter(e -> !excluded.contains(e.module().id())).forEach(parents::add);
        ComboBox<ModuleTree.Entry> parent = new ComboBox<>();
        parent.getItems().setAll(parents);
        FormDialog.labelWith(parent, ModuleTree.Entry::label);
        Long parentId = current != null ? current.parentId() : defaultParent == null ? null : defaultParent.id();
        parent.setValue(parents.stream().filter(e -> java.util.Objects.equals(e.module().id(), parentId))
                .findFirst().orElse(NO_MODULE));

        var invalid = Bindings.createBooleanBinding(
                () -> name.getText().isBlank() || name.getText().trim().length() > 150, name.textProperty());

        return new FormDialog<ModuleDto>(current == null ? "Thêm module" : "Sửa module")
                .field("Tên module *", name)
                .field("Module cha", parent)
                .field("Mô tả", description)
                .disableSaveWhen(invalid)
                .show(() -> new ModuleDto(current == null ? null : current.id(), null,
                        parent.getValue() == null ? null : parent.getValue().module().id(),
                        name.getText().trim(), emptyToNull(description.getText())));
    }

    /**
     * @param current null = them moi
     * @param members thanh vien du an (nguoi duoc giao phai la thanh vien)
     */
    static Optional<TestAssignmentDto> assignment(TestAssignmentDto current, List<UserDto> members,
                                                  List<ModuleDto> modules) {
        TextField title = new TextField(current == null ? "" : current.title());
        TextArea description = new TextArea(current == null ? "" : nullToEmpty(current.description()));
        description.setPrefRowCount(3);
        description.setWrapText(true);

        ComboBox<UserDto> assignee = new ComboBox<>();
        assignee.getItems().setAll(members);
        FormDialog.labelWith(assignee, u -> u.fullName() + " (" + u.username() + ", " + u.role() + ")");
        assignee.setMaxWidth(Double.MAX_VALUE);
        if (current != null) {
            members.stream().filter(u -> u.id().equals(current.assigneeId())).findFirst().ifPresent(assignee::setValue);
        }

        List<ModuleTree.Entry> moduleItems = new ArrayList<>();
        moduleItems.add(NO_MODULE);
        moduleItems.addAll(new ModuleTree(modules).flatten());
        ComboBox<ModuleTree.Entry> module = new ComboBox<>();
        module.getItems().setAll(moduleItems);
        FormDialog.labelWith(module, ModuleTree.Entry::label);
        module.setMaxWidth(Double.MAX_VALUE);
        Long moduleId = current == null ? null : current.moduleId();
        module.setValue(moduleItems.stream().filter(e -> java.util.Objects.equals(e.module().id(), moduleId))
                .findFirst().orElse(NO_MODULE));

        DatePicker due = new DatePicker(current == null ? null : current.dueDate());
        due.setConverter(ProjectDates.converter());
        due.setPromptText("dd/mm/yyyy");
        ComboBox<AssignmentStatus> status = new ComboBox<>();
        Vi.fill(status, AssignmentStatus.class);
        status.setValue(current == null ? AssignmentStatus.TODO : current.status());

        var invalid = Bindings.createBooleanBinding(
                () -> title.getText().isBlank() || title.getText().trim().length() > 200 || assignee.getValue() == null,
                title.textProperty(), assignee.valueProperty());

        return new FormDialog<TestAssignmentDto>(current == null ? "Phân công nhiệm vụ" : "Sửa phân công")
                .field("Tiêu đề *", title)
                .field("Người thực hiện *", assignee)
                .field("Module", module)
                .field("Hạn hoàn thành", due)
                .field("Trạng thái", status)
                .field("Mô tả", description)
                .disableSaveWhen(invalid)
                .show(() -> new TestAssignmentDto(current == null ? null : current.id(), null,
                        module.getValue() == null ? null : module.getValue().module().id(), null,
                        assignee.getValue().id(), null, title.getText().trim(),
                        emptyToNull(description.getText()), due.getValue(), status.getValue()));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
