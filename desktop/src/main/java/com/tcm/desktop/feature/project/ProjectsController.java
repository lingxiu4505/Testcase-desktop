package com.tcm.desktop.feature.project;

import com.tcm.common.dto.ProjectDto;
import com.tcm.desktop.api.ProjectApi;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.FxAsync;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

/** TV1 - Danh sach du an; chon 1 du an de lam viec. */
public class ProjectsController {

    @FXML private TableView<ProjectDto> table;
    @FXML private TableColumn<ProjectDto, String> codeCol;
    @FXML private TableColumn<ProjectDto, String> nameCol;
    @FXML private TableColumn<ProjectDto, String> statusCol;

    @FXML
    private void initialize() {
        // PropertyValueFactory doc duoc accessor cua record (code(), name()...) tu JavaFX 19+
        codeCol.setCellValueFactory(new PropertyValueFactory<>("code"));
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        table.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> Session.selectProject(selected));
        refresh();
    }

    @FXML
    private void refresh() {
        FxAsync.run(ProjectApi::list, projects -> table.getItems().setAll(projects));
    }

    // TODO(TV1): them/sua/xoa du an, quan ly thanh vien, module, phan cong
}
