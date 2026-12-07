package com.tcm.desktop.feature.aigen;

import com.tcm.common.dto.AiGenerateRequest;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.TestTechnique;
import com.tcm.desktop.api.AiApi;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * TV2 - Man hinh trong tam: chon yeu cau + ky thuat -> AI sinh ban nhap -> Tester duyet/sinh lai -> luu.
 */
public class AiGenerateController {

    @FXML private TextField requirementIdField;   // TODO(TV2): thay bang ComboBox yeu cau cua du an
    @FXML private CheckBox epCheck;
    @FXML private CheckBox bvaCheck;
    @FXML private CheckBox dtCheck;
    @FXML private CheckBox stCheck;
    @FXML private CheckBox invalidCheck;
    @FXML private TextArea feedbackArea;
    @FXML private TableView<TestCaseDto> draftTable;
    @FXML private TableColumn<TestCaseDto, String> nameCol;
    @FXML private TableColumn<TestCaseDto, String> techniqueCol;
    @FXML private TableColumn<TestCaseDto, String> typeCol;
    @FXML private TableColumn<TestCaseDto, String> expectedCol;

    @FXML
    private void initialize() {
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        techniqueCol.setCellValueFactory(new PropertyValueFactory<>("technique"));
        typeCol.setCellValueFactory(new PropertyValueFactory<>("type"));
        expectedCol.setCellValueFactory(new PropertyValueFactory<>("expectedResult"));
        draftTable.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.MULTIPLE);
    }

    @FXML
    private void onGenerate() {
        if (Session.currentProject() == null) {
            Alerts.error("Hay chon du an truoc");
            return;
        }
        AiGenerateRequest req = new AiGenerateRequest(
                Long.parseLong(requirementIdField.getText().trim()),
                selectedTechniques(),
                invalidCheck.isSelected(),
                null,
                feedbackArea.getText());
        FxAsync.run(() -> AiApi.generate(Session.currentProject().id(), req),
                res -> draftTable.getItems().setAll(res.drafts()));
    }

    /** NFR08: chi luu cac dong Tester da chon (duyet). */
    @FXML
    private void onApproveSelected() {
        List<TestCaseDto> selected = List.copyOf(draftTable.getSelectionModel().getSelectedItems());
        if (selected.isEmpty()) {
            Alerts.error("Chon it nhat mot Test Case de duyet");
            return;
        }
        FxAsync.run(() -> AiApi.approve(Session.currentProject().id(), selected), saved -> {
            draftTable.getItems().removeAll(selected);
            Alerts.info("Da luu " + saved.size() + " Test Case vao du an");
        });
    }

    // TODO(TV2): cho phep sua truc tiep ban nhap (editable cells / dialog chi tiet)

    private Set<TestTechnique> selectedTechniques() {
        Set<TestTechnique> s = EnumSet.noneOf(TestTechnique.class);
        if (epCheck.isSelected()) s.add(TestTechnique.EQUIVALENCE_PARTITIONING);
        if (bvaCheck.isSelected()) s.add(TestTechnique.BOUNDARY_VALUE_ANALYSIS);
        if (dtCheck.isSelected()) s.add(TestTechnique.DECISION_TABLE);
        if (stCheck.isSelected()) s.add(TestTechnique.STATE_TRANSITION);
        return s;
    }
}
