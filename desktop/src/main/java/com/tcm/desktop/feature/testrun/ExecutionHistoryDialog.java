package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.dto.TestResultDto;
import com.tcm.desktop.feature.testcase.TestCaseTexts;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Lich su thuc thi cua 1 Test Case qua cac dot kiem thu (SRS 3.6 - luu lich su kiem thu). */
public final class ExecutionHistoryDialog {

    private ExecutionHistoryDialog() {
    }

    /**
     * @param runNames  id dot -> ten dot
     * @param userNames id nguoi dung -> ho ten
     */
    public static void show(TestCaseDto tc, List<TestResultDto> history, Map<Long, String> runNames,
                            Map<Long, String> userNames) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Lich su thuc thi");
        dialog.setHeaderText(TestCaseTexts.title(tc) + " - " + history.size() + " lan thuc thi");
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TableView<TestResultDto> table = new TableView<>();
        table.getColumns().add(column("Thoi gian", 140, r -> TestRunTexts.time(r.executedAt())));
        table.getColumns().add(column("Dot kiem thu", 180, r -> runNames.getOrDefault(r.testRunId(), "#" + r.testRunId())));
        table.getColumns().add(column("Trang thai", 80, r -> TestCaseTexts.status(r.status())));
        table.getColumns().add(column("Tester", 150, r -> r.testerId() == null ? ""
                : userNames.getOrDefault(r.testerId(), "#" + r.testerId())));
        table.getColumns().add(column("Ket qua thuc te", 260, r -> oneLine(r.actualResult())));
        table.getColumns().add(column("Anh", 50, r -> r.attachmentIds() == null || r.attachmentIds().isEmpty()
                ? "" : String.valueOf(r.attachmentIds().size())));
        table.getItems().setAll(history);
        table.setPlaceholder(new Label("Test Case chua duoc thuc thi lan nao"));

        TextArea detail = new TextArea();
        detail.setEditable(false);
        detail.setWrapText(true);
        Button evidence = new Button("Xem anh minh chung");
        evidence.setDisable(true);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, r) -> {
            detail.setText(r == null ? "" : "Ket qua thuc te:\n" + nvl(r.actualResult())
                    + (r.note() == null ? "" : "\n\nGhi chu:\n" + r.note()));
            evidence.setDisable(r == null || r.attachmentIds() == null || r.attachmentIds().isEmpty());
        });
        evidence.setOnAction(e -> {
            TestResultDto r = table.getSelectionModel().getSelectedItem();
            if (r != null) {
                EvidenceDialog.show(r.attachmentIds(), null, null);
            }
        });

        VBox bottom = new VBox(6, new HBox(8, new Label("Chi tiet"), evidence), detail);
        VBox.setVgrow(detail, Priority.ALWAYS);
        SplitPane split = new SplitPane(table, bottom);
        split.setOrientation(javafx.geometry.Orientation.VERTICAL);
        split.setDividerPositions(0.6);
        split.setPadding(new Insets(4));
        split.setPrefSize(900, 520);
        dialog.getDialogPane().setContent(split);
        if (!history.isEmpty()) {
            table.getSelectionModel().selectFirst();
        }
        dialog.showAndWait();
    }

    static <T> TableColumn<T, String> column(String header, double width, Function<T, String> value) {
        TableColumn<T, String> col = new TableColumn<>(header);
        col.setPrefWidth(width);
        col.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
        return col;
    }

    static String oneLine(String s) {
        return s == null ? "" : s.replace('\n', ' ').strip();
    }

    private static String nvl(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }
}
