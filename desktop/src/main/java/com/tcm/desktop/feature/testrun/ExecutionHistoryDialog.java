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
        dialog.setTitle("Lịch sử thực thi");
        dialog.setHeaderText(TestCaseTexts.title(tc) + " - " + history.size() + " lần thực thi");
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TableView<TestResultDto> table = new TableView<>();
        table.getColumns().add(column("Thời gian", 140, r -> TestRunTexts.time(r.executedAt())));
        table.getColumns().add(column("Đợt kiểm thử", 180, r -> runNames.getOrDefault(r.testRunId(), "#" + r.testRunId())));
        table.getColumns().add(column("Trạng thái", 80, r -> TestCaseTexts.status(r.status())));
        table.getColumns().add(column("Tester", 150, r -> r.testerId() == null ? ""
                : userNames.getOrDefault(r.testerId(), "#" + r.testerId())));
        table.getColumns().add(column("Kết quả thực tế", 260, r -> oneLine(r.actualResult())));
        table.getColumns().add(column("Minh chứng", 80, r -> r.attachmentIds() == null || r.attachmentIds().isEmpty()
                ? "" : String.valueOf(r.attachmentIds().size())));
        table.getItems().setAll(history);
        table.setPlaceholder(new Label("Test Case chưa được thực thi lần nào"));

        TextArea detail = new TextArea();
        detail.setEditable(false);
        detail.setWrapText(true);
        Button evidence = new Button("Xem minh chứng");
        evidence.setDisable(true);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, r) -> {
            detail.setText(r == null ? "" : "Kết quả thực tế:\n" + nvl(r.actualResult())
                    + (r.note() == null ? "" : "\n\nGhi chú:\n" + r.note()));
            evidence.setDisable(r == null || r.attachmentIds() == null || r.attachmentIds().isEmpty());
        });
        evidence.setOnAction(e -> {
            TestResultDto r = table.getSelectionModel().getSelectedItem();
            if (r != null) {
                EvidenceDialog.show(EvidenceFiles.of(r.attachments(), r.attachmentIds()), null, null, null, null);
            }
        });

        VBox bottom = new VBox(6, new HBox(8, new Label("Chi tiết"), evidence), detail);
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
