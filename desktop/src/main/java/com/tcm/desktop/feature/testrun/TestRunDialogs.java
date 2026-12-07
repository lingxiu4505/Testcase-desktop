package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.dto.TestRunDto;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestStatus;
import com.tcm.desktop.feature.testcase.TestCaseTexts;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static com.tcm.desktop.feature.testcase.DialogSupport.blankToNull;
import static com.tcm.desktop.feature.testcase.DialogSupport.blockOkWhenInvalid;
import static com.tcm.desktop.feature.testcase.DialogSupport.errorLabel;
import static com.tcm.desktop.feature.testcase.DialogSupport.form;
import static com.tcm.desktop.feature.testcase.DialogSupport.okCancel;

/** Hop thoai cua man hinh thuc thi: tao dot, nhap ket qua, tao Bug tu ket qua Fail. */
final class TestRunDialogs {

    private TestRunDialogs() {
    }

    // ------------------------------------------------------------------ Tao dot

    /** Tao dot kiem thu: ten, mo ta, ngay, chon Test Case (loc theo tu khoa, giu lua chon khi loc). */
    static Optional<TestRunDto> createRun(List<TestCaseDto> cases) {
        Dialog<TestRunDto> dialog = new Dialog<>();
        dialog.setTitle("Tao dot kiem thu");
        dialog.setResizable(true);
        okCancel(dialog, "Tao dot");

        TextField name = new TextField();
        name.setPromptText("Vd. Sprint 3 - Regression");
        TextArea description = new TextArea();
        description.setPrefRowCount(2);
        description.setWrapText(true);
        DatePicker start = new DatePicker();
        DatePicker end = new DatePicker();

        ObservableList<Pick> picks = FXCollections.observableArrayList(cases.stream().map(Pick::new).toList());
        FilteredList<Pick> shown = new FilteredList<>(picks);
        TextField search = new TextField();
        search.setPromptText("Loc theo ma / ten");
        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().setAll("(Moi trang thai)", "Not Run", "Pass", "Fail", "Blocked");
        statusFilter.getSelectionModel().selectFirst();
        Runnable refilter = () -> shown.setPredicate(p -> TestCaseTexts.matches(p.tc, search.getText())
                && (statusFilter.getSelectionModel().getSelectedIndex() <= 0
                || TestCaseTexts.status(p.tc.status()).equals(statusFilter.getValue())));
        search.textProperty().addListener((o, a, b) -> refilter.run());
        statusFilter.valueProperty().addListener((o, a, b) -> refilter.run());

        TableView<Pick> table = new TableView<>(shown);
        table.setEditable(true);
        TableColumn<Pick, Boolean> check = new TableColumn<>("Chon");
        check.setCellValueFactory(c -> c.getValue().selected);
        check.setCellFactory(CheckBoxTableCell.forTableColumn(check));
        check.setEditable(true);
        check.setPrefWidth(50);
        table.getColumns().add(check);
        table.getColumns().add(ExecutionHistoryDialog.column("Ma", 90, (Pick p) -> p.tc.code()));
        table.getColumns().add(ExecutionHistoryDialog.column("Ten", 330, (Pick p) -> p.tc.name()));
        table.getColumns().add(ExecutionHistoryDialog.column("Uu tien", 90, (Pick p) -> TestCaseTexts.priority(p.tc.priority())));
        table.getColumns().add(ExecutionHistoryDialog.column("Trang thai", 80, (Pick p) -> TestCaseTexts.status(p.tc.status())));
        table.setPlaceholder(new Label("Du an chua co Test Case"));
        table.setPrefHeight(320);

        Button all = new Button("Chon tat ca (dang hien)");
        all.setOnAction(e -> shown.forEach(p -> p.selected.set(true)));
        Button none = new Button("Bo chon tat ca");
        none.setOnAction(e -> picks.forEach(p -> p.selected.set(false)));
        Label count = new Label();
        Runnable recount = () -> count.setText("Da chon " + picks.stream().filter(p -> p.selected.get()).count()
                + "/" + picks.size() + " Test Case");
        picks.forEach(p -> p.selected.addListener((o, a, b) -> recount.run()));
        recount.run();

        GridPane grid = form();
        grid.addRow(0, new Label("Ten dot *"), name);
        grid.addRow(1, new Label("Mo ta"), description);
        grid.addRow(2, new Label("Ngay bat dau"), start);
        grid.addRow(3, new Label("Ngay ket thuc"), end);
        HBox tools = new HBox(8, search, statusFilter, all, none, count);
        tools.setAlignment(Pos.CENTER_LEFT);
        Label errors = errorLabel();
        VBox root = new VBox(8, grid, new Label("Test Case trong dot"), tools, table, errors);
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setPrefSize(860, 640);
        dialog.getDialogPane().setContent(root);

        blockOkWhenInvalid(dialog, errors, () -> RunForm.validate(name.getText(), start.getValue(), end.getValue(),
                (int) picks.stream().filter(p -> p.selected.get()).count()));
        dialog.setResultConverter(bt -> bt != ButtonType.OK ? null : new TestRunDto(null, null,
                name.getText().strip(),
                description.getText() == null || description.getText().isBlank() ? null : description.getText().strip(),
                null, start.getValue(), end.getValue(),
                picks.stream().filter(p -> p.selected.get()).map(p -> p.tc.id()).toList()));
        return dialog.showAndWait();
    }

    /** Dong chon Test Case (giu trang thai chon khi loc). */
    private static final class Pick {
        final TestCaseDto tc;
        final BooleanProperty selected = new SimpleBooleanProperty(false);

        Pick(TestCaseDto tc) {
            this.tc = tc;
        }
    }

    // ------------------------------------------------------------------ Thuc thi

    /** Nhap ket qua thuc thi 1 Test Case: trang thai, ket qua thuc te, ghi chu, anh minh chung. */
    static Optional<ExecutionInput> execute(TestCaseDto tc, TestResultDto current) {
        Dialog<ExecutionInput> dialog = new Dialog<>();
        dialog.setTitle("Thuc thi Test Case");
        dialog.setHeaderText(TestCaseTexts.title(tc)
                + (current != null && current.executedAt() != null
                ? "\nDa thuc thi luc " + TestRunTexts.time(current.executedAt()) + " (" + TestCaseTexts.status(current.status())
                + ") - luu se tao lan thuc thi moi, giu lich su cu" : ""));
        dialog.setResizable(true);
        okCancel(dialog, "Luu ket qua");

        TextArea info = new TextArea(TestCaseTexts.details(tc, null, null, null));
        info.setEditable(false);
        info.setWrapText(true);
        info.setPrefRowCount(9);

        ToggleGroup group = new ToggleGroup();
        HBox statuses = new HBox(14);
        for (TestStatus s : List.of(TestStatus.PASS, TestStatus.FAIL, TestStatus.BLOCKED, TestStatus.NOT_RUN)) {
            RadioButton rb = new RadioButton(TestCaseTexts.status(s));
            rb.setUserData(s);
            rb.setToggleGroup(group);
            statuses.getChildren().add(rb);
        }
        TextArea actual = new TextArea();
        actual.setPromptText("Mo ta ket qua thuc te quan sat duoc (bat buoc khi Fail)");
        actual.setWrapText(true);
        actual.setPrefRowCount(4);
        TextArea note = new TextArea();
        note.setWrapText(true);
        note.setPrefRowCount(2);

        ListView<Path> evidence = new ListView<>();
        evidence.setPrefHeight(90);
        evidence.setPlaceholder(new Label("Chua chon anh minh chung"));
        Button addImage = new Button("Them anh...");
        addImage.setOnAction(e -> evidence.getItems().addAll(
                EvidenceDialog.chooseImages(dialog.getDialogPane().getScene().getWindow()).stream()
                        .filter(p -> !evidence.getItems().contains(p)).toList()));
        Button removeImage = new Button("Bo anh");
        removeImage.disableProperty().bind(evidence.getSelectionModel().selectedItemProperty().isNull());
        removeImage.setOnAction(e -> evidence.getItems().remove(evidence.getSelectionModel().getSelectedItem()));

        GridPane grid = form();
        grid.addRow(0, new Label("Trang thai *"), statuses);
        grid.addRow(1, new Label("Ket qua thuc te"), actual);
        grid.addRow(2, new Label("Ghi chu"), note);
        grid.addRow(3, new Label("Anh minh chung"), new VBox(6, new HBox(8, addImage, removeImage), evidence));
        Label errors = errorLabel();
        VBox root = new VBox(8, info, grid, errors);
        VBox.setVgrow(info, Priority.ALWAYS);
        root.setPrefWidth(760);
        dialog.getDialogPane().setContent(root);

        Supplier<TestStatus> status = () -> group.getSelectedToggle() == null ? null
                : (TestStatus) group.getSelectedToggle().getUserData();
        blockOkWhenInvalid(dialog, errors, () -> ExecutionInput.validate(status.get(), actual.getText(),
                evidence.getItems(), sizes(evidence.getItems())));
        dialog.setResultConverter(bt -> bt != ButtonType.OK ? null : new ExecutionInput(status.get(),
                blankToNull(actual.getText()), blankToNull(note.getText()), List.copyOf(evidence.getItems())));
        return dialog.showAndWait();
    }

    private static List<Long> sizes(List<Path> files) {
        List<Long> sizes = new ArrayList<>();
        for (Path p : files) {
            try {
                sizes.add(Files.size(p));
            } catch (IOException e) {
                sizes.add(null);
            }
        }
        return sizes;
    }

    // ------------------------------------------------------------------ Bug

    /** Form Bug dien san tu ket qua Fail; nguoi dung chinh sua truoc khi gui. */
    static Optional<BugDto> bug(BugDto draft, String testCaseTitle) {
        Dialog<BugDto> dialog = new Dialog<>();
        dialog.setTitle("Tao Bug tu ket qua Fail");
        dialog.setHeaderText("Bug cho " + testCaseTitle);
        dialog.setResizable(true);
        okCancel(dialog, "Tao Bug");

        TextField title = new TextField(draft.title());
        TextArea description = new TextArea(draft.description());
        description.setWrapText(true);
        description.setPrefRowCount(7);
        TextArea steps = new TextArea(draft.stepsToReproduce());
        steps.setWrapText(true);
        steps.setPrefRowCount(6);
        ComboBox<Severity> severity = new ComboBox<>();
        severity.getItems().setAll(Severity.values());
        severity.setValue(draft.severity());
        ComboBox<com.tcm.common.enums.Priority> priority = new ComboBox<>();
        priority.getItems().setAll(Arrays.asList(com.tcm.common.enums.Priority.values()));
        priority.setValue(draft.priority());

        GridPane grid = form();
        grid.addRow(0, new Label("Tieu de *"), title);
        grid.addRow(1, new Label("Severity"), severity);
        grid.addRow(2, new Label("Priority"), priority);
        grid.addRow(3, new Label("Mo ta"), description);
        grid.addRow(4, new Label("Buoc tai hien"), steps);
        Label errors = errorLabel();
        VBox root = new VBox(8, grid, errors);
        root.setPrefWidth(720);
        dialog.getDialogPane().setContent(root);

        blockOkWhenInvalid(dialog, errors, () -> {
            List<String> problems = new ArrayList<>();
            if (title.getText() == null || title.getText().isBlank()) {
                problems.add("Nhap tieu de Bug");
            } else if (title.getText().strip().length() > BugDraft.MAX_TITLE_LENGTH) {
                problems.add("Tieu de toi da " + BugDraft.MAX_TITLE_LENGTH + " ky tu");
            }
            if (severity.getValue() == null || priority.getValue() == null) {
                problems.add("Chon Severity va Priority");
            }
            return problems;
        });
        dialog.setResultConverter(bt -> bt != ButtonType.OK ? null : new BugDto(null, draft.projectId(), null,
                title.getText().strip(), blankToNull(description.getText()), blankToNull(steps.getText()),
                severity.getValue(), priority.getValue(), null, draft.testCaseId(), draft.testResultId(),
                null, null, List.of()));
        return dialog.showAndWait();
    }
}
