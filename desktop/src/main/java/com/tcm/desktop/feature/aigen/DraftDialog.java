package com.tcm.desktop.feature.aigen;

import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.TestCaseType;
import com.tcm.common.enums.TestStatus;
import com.tcm.common.enums.TestTechnique;
import com.tcm.desktop.util.Vi;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;

import java.util.Optional;

/** Hop thoai chi tiet ban nhap Test Case: du cac truong SRS 3.4, Tester sua truoc khi duyet. */
final class DraftDialog {

    private DraftDialog() {
    }

    static Optional<TestCaseDto> edit(TestCaseDto d) {
        Dialog<TestCaseDto> dialog = new Dialog<>();
        dialog.setTitle("Chi tiết bản nháp Test Case");
        dialog.setHeaderText("Bản nháp do AI sinh - chỉ được lưu vào dự án sau khi duyệt");
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField code = new TextField(nz(d.code()));
        code.setPromptText("Để trống để hệ thống tự sinh khi lưu (TC-0001...)");
        TextField name = new TextField(nz(d.name()));
        TextField requirement = readOnly(d.requirementCode() != null ? d.requirementCode()
                : d.requirementId() == null ? "" : String.valueOf(d.requirementId()));
        TextArea precondition = area(d.precondition(), 2);
        TextArea steps = area(d.steps(), 6);
        TextArea testData = area(d.testData(), 2);
        TextArea expected = area(d.expectedResult(), 3);
        TextField actual = readOnly(d.actualResult() == null ? "(chưa thực thi)" : d.actualResult());
        ComboBox<Priority> priority = combo(Priority.values(), d.priority() == null ? Priority.MEDIUM : d.priority());
        TextField status = readOnly(Vi.label(d.status() == null ? TestStatus.NOT_RUN : d.status()));
        ComboBox<TestCaseType> type = combo(TestCaseType.values(), d.type());
        ComboBox<TestTechnique> technique = combo(TestTechnique.values(), d.technique());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(6);
        grid.setPadding(new Insets(10));
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        grid.getColumnConstraints().addAll(new ColumnConstraints(), fields);
        int row = 0;
        grid.addRow(row++, new Label("Test Case ID"), code);
        grid.addRow(row++, new Label("Tên Test Case *"), name);
        grid.addRow(row++, new Label("Requirement ID"), requirement);
        grid.addRow(row++, new Label("Precondition"), precondition);
        grid.addRow(row++, new Label("Các bước kiểm thử *"), steps);
        grid.addRow(row++, new Label("Test Data"), testData);
        grid.addRow(row++, new Label("Kết quả mong đợi *"), expected);
        grid.addRow(row++, new Label("Actual Result"), actual);
        grid.addRow(row++, new Label("Priority"), priority);
        grid.addRow(row++, new Label("Status"), status);
        grid.addRow(row++, new Label("Loại (hợp lệ)"), type);
        grid.addRow(row, new Label("Kỹ thuật"), technique);
        GridPane.setVgrow(steps, javafx.scene.layout.Priority.ALWAYS);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().setPrefWidth(680);

        Node ok = dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.disableProperty().bind(Bindings.createBooleanBinding(
                () -> name.getText().isBlank() || steps.getText().isBlank() || expected.getText().isBlank(),
                name.textProperty(), steps.textProperty(), expected.textProperty()));

        dialog.setResultConverter(bt -> bt != ButtonType.OK ? null : new TestCaseDto(
                d.id(),
                blankToNull(code.getText()),
                name.getText().strip(),
                d.requirementId(),
                d.requirementCode(),
                d.moduleId(),
                blankToNull(precondition.getText()),
                steps.getText().strip(),
                blankToNull(testData.getText()),
                expected.getText().strip(),
                d.actualResult(),
                priority.getValue(),
                d.status(),
                type.getValue(),
                technique.getValue(),
                d.origin(),
                d.reviewStatus(),
                d.assigneeId()));
        return dialog.showAndWait();
    }

    private static TextArea area(String text, int rows) {
        TextArea a = new TextArea(nz(text));
        a.setWrapText(true);
        a.setPrefRowCount(rows);
        return a;
    }

    private static TextField readOnly(String text) {
        TextField f = new TextField(text);
        f.setEditable(false);
        f.setFocusTraversable(false);
        return f;
    }

    private static <E> ComboBox<E> combo(E[] values, E selected) {
        ComboBox<E> c = new ComboBox<>();
        c.getItems().setAll(values);
        c.setConverter(Vi.labels());
        c.setValue(selected);
        return c;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
