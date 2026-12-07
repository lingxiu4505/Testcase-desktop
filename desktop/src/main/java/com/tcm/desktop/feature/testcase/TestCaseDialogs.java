package com.tcm.desktop.feature.testcase;

import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestCaseType;
import com.tcm.common.enums.TestTechnique;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static com.tcm.desktop.feature.testcase.DialogSupport.area;
import static com.tcm.desktop.feature.testcase.DialogSupport.combo;
import static com.tcm.desktop.feature.testcase.DialogSupport.value;

/** Hop thoai them/sua va phan cong Test Case (SRS 3.5). */
final class TestCaseDialogs {

    private TestCaseDialogs() {
    }

    /**
     * Them (existing == null) hoac sua Test Case.
     *
     * @param modules      lua chon module, muc dau = khong gan
     * @param requirements lua chon yeu cau, muc dau = khong gan
     */
    static Optional<TestCaseDto> edit(TestCaseDto existing, List<Choice<Long>> modules,
                                      List<Choice<Long>> requirements, Long defaultModuleId) {
        Dialog<TestCaseDto> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Them Test Case" : "Sua Test Case " + existing.code());
        dialog.setResizable(true);
        DialogSupport.okCancel(dialog, "Luu");

        TextField code = new TextField(existing == null ? "" : existing.code());
        code.setPromptText("De trong de he thong tu sinh (TC-0001...)");
        TextField name = new TextField(existing == null ? "" : existing.name());
        ComboBox<Choice<Long>> requirement = combo(requirements, existing == null ? null : existing.requirementId());
        ComboBox<Choice<Long>> module = combo(modules, existing == null ? defaultModuleId : existing.moduleId());
        ComboBox<Choice<Priority>> priority = combo(
                Choice.list(null, Arrays.asList(Priority.values()), TestCaseTexts::priority),
                existing == null || existing.priority() == null ? Priority.MEDIUM : existing.priority());
        ComboBox<Choice<TestCaseType>> type = combo(
                Choice.list("(Khong chon)", Arrays.asList(TestCaseType.values()),
                        t -> t == TestCaseType.VALID ? "Hop le" : "Khong hop le"),
                existing == null ? null : existing.type());
        ComboBox<Choice<TestTechnique>> technique = combo(
                Choice.list("(Khong chon)", Arrays.asList(TestTechnique.values()), TestTechnique::label),
                existing == null ? null : existing.technique());
        TextArea precondition = area(existing == null ? "" : existing.precondition(), 2);
        TextArea steps = area(existing == null ? "" : existing.steps(), 6);
        steps.setPromptText("1. ...\n2. ...");
        TextArea testData = area(existing == null ? "" : existing.testData(), 2);
        TextArea expected = area(existing == null ? "" : existing.expectedResult(), 3);
        Label errors = DialogSupport.errorLabel();

        GridPane grid = DialogSupport.form();
        int r = 0;
        grid.addRow(r++, new Label("Ma"), code);
        grid.addRow(r++, new Label("Ten *"), name);
        grid.addRow(r++, new Label("Yeu cau"), requirement);
        grid.addRow(r++, new Label("Module"), module);
        grid.addRow(r++, new Label("Uu tien"), priority);
        grid.addRow(r++, new Label("Loai"), type);
        grid.addRow(r++, new Label("Ky thuat"), technique);
        grid.addRow(r++, new Label("Dieu kien tien quyet"), precondition);
        grid.addRow(r++, new Label("Cac buoc *"), steps);
        grid.addRow(r++, new Label("Du lieu kiem thu"), testData);
        grid.addRow(r, new Label("Ket qua mong doi *"), expected);
        GridPane.setVgrow(steps, javafx.scene.layout.Priority.ALWAYS);
        dialog.getDialogPane().setContent(new VBox(8, grid, errors));
        dialog.getDialogPane().setPrefWidth(720);

        DialogSupport.blockOkWhenInvalid(dialog, errors, () -> TestCaseForm.validate(
                code.getText(), name.getText(), steps.getText(), expected.getText()));

        dialog.setResultConverter(bt -> bt != javafx.scene.control.ButtonType.OK ? null : new TestCaseDto(
                existing == null ? null : existing.id(),
                TestCaseForm.clean(code.getText()),
                TestCaseForm.clean(name.getText()),
                value(requirement), null,
                value(module),
                TestCaseForm.clean(precondition.getText()),
                TestCaseForm.clean(steps.getText()),
                TestCaseForm.clean(testData.getText()),
                TestCaseForm.clean(expected.getText()),
                existing == null ? null : existing.actualResult(),
                value(priority),
                existing == null ? null : existing.status(),
                value(type),
                value(technique),
                existing == null ? TestCaseOrigin.MANUAL : existing.origin(),
                existing == null ? ReviewStatus.APPROVED : existing.reviewStatus(),
                existing == null ? null : existing.assigneeId()));
        return dialog.showAndWait();
    }

    /**
     * Chon nguoi phu trach cho count Test Case. Ket qua: Optional.empty() = huy;
     * Optional.of(Choice(null, ...)) = bo phan cong.
     */
    static Optional<Choice<Long>> assign(int count, List<UserDto> members, Long currentAssigneeId) {
        Dialog<Choice<Long>> dialog = new Dialog<>();
        dialog.setTitle("Phan cong Test Case");
        dialog.setHeaderText("Phan cong " + count + " Test Case cho Tester");
        DialogSupport.okCancel(dialog, "Phan cong");

        List<Choice<Long>> choices = assigneeChoices(members);
        ComboBox<Choice<Long>> combo = combo(choices, currentAssigneeId);
        combo.setPrefWidth(380);
        VBox box = new VBox(8, new Label("Nguoi phu trach"), combo);
        box.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(box);
        dialog.setResultConverter(bt -> bt == javafx.scene.control.ButtonType.OK ? combo.getValue() : null);
        return dialog.showAndWait();
    }

    /** Thanh vien nhan duoc Test Case: dang hoat dong va khong phai Developer; muc dau = bo phan cong. */
    static List<Choice<Long>> assigneeChoices(List<UserDto> members) {
        List<UserDto> assignable = members.stream()
                .filter(u -> u.active() && u.role() != Role.DEVELOPER)
                .toList();
        return Choice.list("(Bo phan cong)", assignable, u -> u.fullName() + " (" + u.username() + ")").stream()
                .map(c -> new Choice<>(c.value() == null ? null : c.value().id(), c.label()))
                .toList();
    }
}
