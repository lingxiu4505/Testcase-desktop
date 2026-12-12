package com.tcm.desktop.feature.bug;

import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Severity;
import com.tcm.desktop.util.Vi;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Hop thoai tao/sua loi, phan cong Developer, ghi chu khi chuyen trang thai (SRS 3.7). */
final class BugDialogs {

    /** Mot lua chon trong ComboBox (id null = khong chon). */
    record Choice(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private BugDialogs() {
    }

    /**
     * Tao (existing == null) hoac sua loi. testCases[0] nen la "(Khong gan Test Case)".
     * Khi sua, khong doi duoc Test Case lien ket.
     */
    static Optional<BugDto> edit(BugDto existing, List<Choice> testCases, String linkedTestCase) {
        Dialog<BugDto> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Báo lỗi mới" : "Sửa lỗi " + existing.code());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResizable(true);

        TextField title = new TextField(existing == null ? "" : existing.title());
        title.setPromptText(existing == null ? "Để trống nếu chọn Test Case (tự đặt theo Test Case)" : "");
        ChoiceBox<Severity> severity = new ChoiceBox<>();
        severity.getItems().setAll(Severity.values());
        severity.setConverter(Vi.labels());
        severity.setValue(existing == null ? Severity.MAJOR : existing.severity());
        ChoiceBox<com.tcm.common.enums.Priority> priority = new ChoiceBox<>();
        priority.getItems().setAll(com.tcm.common.enums.Priority.values());
        priority.setConverter(Vi.labels());
        priority.setValue(existing == null ? com.tcm.common.enums.Priority.MEDIUM : existing.priority());

        ComboBox<Choice> testCase = new ComboBox<>();
        testCase.getItems().setAll(testCases);
        testCase.setMaxWidth(Double.MAX_VALUE);
        if (!testCases.isEmpty()) {
            testCase.setValue(testCases.get(0));
        }
        Node testCaseNode = existing == null ? testCase
                : new Label(linkedTestCase == null ? "(Không gắn Test Case)" : linkedTestCase);

        TextArea description = area(existing == null ? "" : existing.description(), 4);
        TextArea steps = area(existing == null ? "" : existing.stepsToReproduce(), 8);
        if (existing == null) {
            steps.setPromptText("Để trống để tự lấy các bước từ Test Case đã chọn");
        }

        GridPane grid = form();
        grid.addRow(0, new Label("Tiêu đề" + (existing == null ? "" : " *")), title);
        grid.addRow(1, new Label("Test Case"), testCaseNode);
        grid.addRow(2, new Label("Severity"), severity);
        grid.addRow(3, new Label("Priority"), priority);
        grid.addRow(4, new Label("Mô tả"), description);
        grid.addRow(5, new Label("Bước tái hiện"), steps);
        GridPane.setVgrow(steps, Priority.ALWAYS);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().setPrefWidth(680);

        // Tieu de bat buoc, tru khi tao tu Test Case (backend tu dat tieu de)
        Node ok = dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.disableProperty().bind(Bindings.createBooleanBinding(
                () -> title.getText().isBlank()
                        && (existing != null || testCase.getValue() == null || testCase.getValue().id() == null),
                title.textProperty(), testCase.valueProperty()));

        dialog.setResultConverter(bt -> bt != ButtonType.OK ? null : new BugDto(
                existing == null ? null : existing.id(),
                existing == null ? null : existing.projectId(),
                existing == null ? null : existing.code(),
                blankToNull(title.getText()),
                blankToNull(description.getText()),
                blankToNull(steps.getText()),
                severity.getValue(),
                priority.getValue(),
                existing == null ? null : existing.status(),
                existing != null ? existing.testCaseId() : testCase.getValue() == null ? null : testCase.getValue().id(),
                existing == null ? null : existing.testResultId(),
                existing == null ? null : existing.reporterId(),
                existing == null ? null : existing.assigneeId(),
                existing == null ? List.of() : existing.attachmentIds()));
        return dialog.showAndWait();
    }

    /** Chon Developer xu ly loi. */
    static Optional<UserDto> chooseDeveloper(String bugCode, List<UserDto> developers, Long currentAssigneeId) {
        Dialog<UserDto> dialog = new Dialog<>();
        dialog.setTitle("Phân công xử lý lỗi " + bugCode);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        ComboBox<UserDto> combo = new ComboBox<>();
        combo.getItems().setAll(developers);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(UserDto u) {
                return u == null ? "" : u.fullName() + " (" + u.username() + ")";
            }

            @Override
            public UserDto fromString(String s) {
                return null;
            }
        });
        developers.stream().filter(u -> Objects.equals(u.id(), currentAssigneeId)).findFirst()
                .ifPresentOrElse(combo::setValue, () -> {
                    if (!developers.isEmpty()) {
                        combo.setValue(developers.get(0));
                    }
                });
        VBox box = new VBox(8, new Label("Developer (thành viên dự án):"), combo);
        box.setPadding(new Insets(12));
        box.setPrefWidth(380);
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(combo.valueProperty().isNull());
        dialog.setResultConverter(bt -> bt == ButtonType.OK ? combo.getValue() : null);
        return dialog.showAndWait();
    }

    /** Ghi chu khi chuyen trang thai. Optional rong = huy; chuoi rong = khong ghi chu. */
    static Optional<String> comment(String bugCode, BugStatus target) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(bugCode + ": " + BugLabels.action(target));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        TextArea text = area("", 4);
        text.setPromptText(target == BugStatus.REOPENED ? "Lý do mở lại (lỗi vẫn còn ở đâu?)" : "Ghi chú (tùy chọn)");
        VBox box = new VBox(8, new Label("Chuyển sang: " + BugLabels.status(target)), text);
        box.setPadding(new Insets(12));
        box.setPrefWidth(420);
        dialog.getDialogPane().setContent(box);
        dialog.setResultConverter(bt -> bt == ButtonType.OK ? text.getText().strip() : null);
        return dialog.showAndWait();
    }

    private static TextArea area(String value, int rows) {
        TextArea a = new TextArea(value == null ? "" : value);
        a.setWrapText(true);
        a.setPrefRowCount(rows);
        return a;
    }

    private static GridPane form() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(12));
        ColumnConstraints label = new ColumnConstraints();
        ColumnConstraints field = new ColumnConstraints();
        field.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(label, field);
        return grid;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
