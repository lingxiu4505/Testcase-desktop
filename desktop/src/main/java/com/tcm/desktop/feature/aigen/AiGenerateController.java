package com.tcm.desktop.feature.aigen;

import com.tcm.common.dto.AiGenerateRequest;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.RequirementDto;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.TestTechnique;
import com.tcm.desktop.api.AiApi;
import com.tcm.desktop.api.RequirementApi;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import com.tcm.desktop.util.Vi;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.util.StringConverter;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * TV2 - Man hinh trong tam: chon yeu cau + ky thuat -> AI sinh ban nhap -> Tester sua/tu choi/duyet -> luu.
 * NFR08: ban nhap chi duoc luu khi Tester bam "Duyet".
 */
public class AiGenerateController {

    private static final int DEFAULT_MAX_CASES = 15;
    private static final int MAX_CASES_LIMIT = 50;

    @FXML private ComboBox<RequirementDto> requirementCombo;
    @FXML private TextArea requirementPreview;
    @FXML private CheckBox epCheck;
    @FXML private CheckBox bvaCheck;
    @FXML private CheckBox dtCheck;
    @FXML private CheckBox stCheck;
    @FXML private CheckBox invalidCheck;
    @FXML private Spinner<Integer> maxCasesSpinner;
    @FXML private TextArea feedbackArea;
    @FXML private Button generateButton;
    @FXML private Button editButton;
    @FXML private Button rejectButton;
    @FXML private Button approveButton;
    @FXML private ProgressIndicator busyIndicator;
    @FXML private Label statusLabel;
    @FXML private TableView<TestCaseDto> draftTable;
    @FXML private TableColumn<TestCaseDto, String> nameCol;
    @FXML private TableColumn<TestCaseDto, String> techniqueCol;
    @FXML private TableColumn<TestCaseDto, String> typeCol;
    @FXML private TableColumn<TestCaseDto, String> priorityCol;
    @FXML private TableColumn<TestCaseDto, String> expectedCol;

    @FXML
    private void initialize() {
        nameCol.setCellValueFactory(c -> text(c.getValue().name()));
        techniqueCol.setCellValueFactory(c -> text(
                Vi.label(c.getValue().technique())));
        typeCol.setCellValueFactory(c -> text(c.getValue().type()));
        priorityCol.setCellValueFactory(c -> text(c.getValue().priority()));
        expectedCol.setCellValueFactory(c -> text(c.getValue().expectedResult()));
        draftTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        draftTable.setRowFactory(tv -> {
            TableRow<TestCaseDto> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    editDraft(row.getIndex());
                }
            });
            return row;
        });

        requirementCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(RequirementDto r) {
                return r == null ? "" : r.code() + " - " + r.title();
            }

            @Override
            public RequirementDto fromString(String s) {
                return null;
            }
        });
        requirementCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(RequirementDto r, boolean empty) {
                super.updateItem(r, empty);
                setText(empty || r == null ? null
                        : r.code() + " - " + r.title() + "  (" + r.linkedTestCaseCount() + " TC)");
            }
        });
        requirementCombo.valueProperty().addListener((obs, o, r) ->
                requirementPreview.setText(r == null ? "" : r.content()));

        maxCasesSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, MAX_CASES_LIMIT, DEFAULT_MAX_CASES));

        var noSelection = draftTable.getSelectionModel().selectedItemProperty().isNull();
        editButton.disableProperty().bind(noSelection.or(busyIndicator.visibleProperty()));
        rejectButton.disableProperty().bind(noSelection.or(busyIndicator.visibleProperty()));
        approveButton.disableProperty().bind(noSelection.or(busyIndicator.visibleProperty()));
        generateButton.disableProperty().bind(busyIndicator.visibleProperty());

        loadRequirements();
    }

    @FXML
    private void loadRequirements() {
        ProjectDto project = Session.currentProject();
        if (project == null) {
            statusLabel.setText("Hãy chọn dự án ở màn hình Dự án");
            return;
        }
        Long selectedId = requirementCombo.getValue() == null ? null : requirementCombo.getValue().id();
        FxAsync.run(() -> RequirementApi.list(project.id(), null), list -> {
            requirementCombo.getItems().setAll(list);
            list.stream().filter(r -> r.id().equals(selectedId)).findFirst().ifPresent(requirementCombo::setValue);
            if (list.isEmpty()) {
                statusLabel.setText("Dự án chưa có yêu cầu - thêm ở màn hình Yêu cầu");
            }
        });
    }

    @FXML
    private void onGenerate() {
        ProjectDto project = Session.currentProject();
        if (project == null) {
            Alerts.error("Hãy chọn dự án trước");
            return;
        }
        RequirementDto requirement = requirementCombo.getValue();
        if (requirement == null) {
            Alerts.error("Chọn yêu cầu cần sinh Test Case");
            return;
        }
        Set<TestTechnique> techniques = selectedTechniques();
        if (techniques.isEmpty()) {
            Alerts.error("Chọn ít nhất một kỹ thuật kiểm thử");
            return;
        }
        if (!draftTable.getItems().isEmpty()
                && !Alerts.confirm("Các bản nháp chưa duyệt hiện tại sẽ bị thay bằng kết quả mới. Tiếp tục?")) {
            return;
        }
        AiGenerateRequest req = new AiGenerateRequest(
                requirement.id(),
                techniques,
                invalidCheck.isSelected(),
                maxCasesSpinner.getValue(),
                feedbackArea.getText() == null || feedbackArea.getText().isBlank() ? null : feedbackArea.getText().strip());
        runBusy("Đang chờ AI sinh Test Case cho " + requirement.code() + "...",
                () -> AiApi.generate(project.id(), req),
                res -> {
                    draftTable.getItems().setAll(res.drafts());
                    statusLabel.setText(res.drafts().size() + " bản nháp từ " + res.provider() + " (" + res.model()
                            + ") - hãy xem lại, sửa, từ chối hoặc duyệt");
                });
    }

    @FXML
    private void onEditDraft() {
        int index = draftTable.getSelectionModel().getSelectedIndex();
        if (index >= 0) {
            editDraft(index);
        }
    }

    /** Tu choi: loai ban nhap khoi danh sach, khong luu. */
    @FXML
    private void onRejectSelected() {
        List<TestCaseDto> selected = List.copyOf(draftTable.getSelectionModel().getSelectedItems());
        if (selected.isEmpty()) {
            return;
        }
        draftTable.getItems().removeAll(selected);
        statusLabel.setText("Đã từ chối " + selected.size() + " bản nháp");
    }

    /** NFR08: chi luu cac dong Tester da chon (duyet). */
    @FXML
    private void onApproveSelected() {
        ProjectDto project = Session.currentProject();
        List<TestCaseDto> selected = List.copyOf(draftTable.getSelectionModel().getSelectedItems());
        if (project == null || selected.isEmpty()) {
            Alerts.error("Chọn ít nhất một Test Case để duyệt");
            return;
        }
        runBusy("Đang lưu " + selected.size() + " Test Case...",
                () -> AiApi.approve(project.id(), selected),
                saved -> {
                    draftTable.getItems().removeAll(selected);
                    // backend tu giao cac Test Case vua duyet cho nguoi duyet (nguoi sinh)
                    String message = "Đã lưu " + saved.size() + " Test Case vào dự án và giao cho bạn phụ trách";
                    statusLabel.setText(message);
                    loadRequirements();   // cap nhat so Test Case lien ket
                    Alerts.info(message);
                });
    }

    private void editDraft(int index) {
        TestCaseDto current = draftTable.getItems().get(index);
        DraftDialog.edit(current).ifPresent(updated -> {
            draftTable.getItems().set(index, updated);
            draftTable.getSelectionModel().clearAndSelect(index);
        });
    }

    /** Goi API kem trang thai "dang xu ly"; tat trang thai ca khi thanh cong lan khi loi. */
    private <T> void runBusy(String message, Supplier<T> work, java.util.function.Consumer<T> onSuccess) {
        setBusy(true, message);
        FxAsync.run(() -> {
            try {
                return work.get();
            } finally {
                Platform.runLater(() -> setBusy(false, ""));
            }
        }, onSuccess);
    }

    private void setBusy(boolean busy, String message) {
        busyIndicator.setVisible(busy);
        busyIndicator.setManaged(busy);
        statusLabel.setText(message);
    }

    private Set<TestTechnique> selectedTechniques() {
        Set<TestTechnique> s = EnumSet.noneOf(TestTechnique.class);
        if (epCheck.isSelected()) s.add(TestTechnique.EQUIVALENCE_PARTITIONING);
        if (bvaCheck.isSelected()) s.add(TestTechnique.BOUNDARY_VALUE_ANALYSIS);
        if (dtCheck.isSelected()) s.add(TestTechnique.DECISION_TABLE);
        if (stCheck.isSelected()) s.add(TestTechnique.STATE_TRANSITION);
        return s;
    }

    private static ReadOnlyStringWrapper text(Object value) {
        return new ReadOnlyStringWrapper(Vi.label(value));
    }
}
