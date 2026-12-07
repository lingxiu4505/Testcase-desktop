package com.tcm.desktop.feature.requirement;

import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.RequirementDto;
import com.tcm.desktop.api.RequirementApi;
import com.tcm.desktop.feature.requirement.ModuleLabels.Option;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** TV2 - Quan ly yeu cau, import Word/PDF/TXT (SRS 3.3) */
public class RequirementsController {

    @FXML private Label titleLabel;
    @FXML private ComboBox<Option> moduleFilter;
    @FXML private TextField searchField;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private TableView<RequirementDto> table;
    @FXML private TableColumn<RequirementDto, String> codeCol;
    @FXML private TableColumn<RequirementDto, String> titleCol;
    @FXML private TableColumn<RequirementDto, String> moduleCol;
    @FXML private TableColumn<RequirementDto, String> sourceCol;
    @FXML private TableColumn<RequirementDto, Integer> linkedCol;
    @FXML private TextArea contentArea;
    @FXML private Label statusLabel;

    private final ObservableList<RequirementDto> items = FXCollections.observableArrayList();
    private final FilteredList<RequirementDto> filtered = new FilteredList<>(items);
    private Map<Long, String> moduleNames = Map.of();
    /** Lua chon module de gan khi them/sua (muc dau = khong gan). */
    private List<Option> assignOptions = List.of(new Option(null, "(Khong gan module)"));
    private boolean updatingFilter;

    @FXML
    private void initialize() {
        codeCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().code()));
        titleCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().title()));
        moduleCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().moduleId() == null ? "" : moduleNames.getOrDefault(c.getValue().moduleId(), "")));
        sourceCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().source() == null ? "" : c.getValue().source().name()));
        linkedCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().linkedTestCaseCount()));
        table.setItems(filtered);

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, r) ->
                contentArea.setText(r == null ? "" : r.content()));
        editButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        deleteButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        table.setRowFactory(tv -> {
            TableRow<RequirementDto> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    onEdit();
                }
            });
            return row;
        });

        searchField.textProperty().addListener((obs, o, text) -> applySearch(text));
        moduleFilter.getItems().setAll(new Option(null, "(Tat ca module)"));
        moduleFilter.getSelectionModel().selectFirst();
        moduleFilter.valueProperty().addListener((obs, o, n) -> {
            if (!updatingFilter) {
                refresh();
            }
        });

        ProjectDto project = Session.currentProject();
        if (project == null) {
            titleLabel.setText("Yeu cau phan mem - hay chon du an o man hinh Du an");
            statusLabel.setText("Chua chon du an");
            return;
        }
        titleLabel.setText("Yeu cau phan mem - " + project.name());
        loadModules();
        refresh();
    }

    @FXML
    private void refresh() {
        Long projectId = projectId();
        if (projectId == null) {
            return;
        }
        Long moduleId = selectedFilterModule();
        statusLabel.setText("Dang tai...");
        FxAsync.run(() -> RequirementApi.list(projectId, moduleId), list -> {
            Long selectedId = selectedId();
            items.setAll(list);
            statusLabel.setText(list.size() + " yeu cau");
            reselect(selectedId);
        });
    }

    @FXML
    private void onAdd() {
        Long projectId = requireProject();
        if (projectId == null) {
            return;
        }
        RequirementDialogs.edit(null, assignOptions, selectedFilterModule()).ifPresent(dto ->
                FxAsync.run(() -> RequirementApi.create(projectId, dto), saved -> {
                    refresh();
                    statusLabel.setText("Da them yeu cau " + saved.code());
                }));
    }

    @FXML
    private void onEdit() {
        Long projectId = requireProject();
        RequirementDto selected = table.getSelectionModel().getSelectedItem();
        if (projectId == null || selected == null) {
            return;
        }
        RequirementDialogs.edit(selected, assignOptions, null).ifPresent(dto ->
                FxAsync.run(() -> RequirementApi.update(projectId, selected.id(), dto), saved -> {
                    refresh();
                    statusLabel.setText("Da cap nhat yeu cau " + saved.code());
                }));
    }

    @FXML
    private void onDelete() {
        Long projectId = requireProject();
        RequirementDto selected = table.getSelectionModel().getSelectedItem();
        if (projectId == null || selected == null) {
            return;
        }
        String warn = selected.linkedTestCaseCount() > 0
                ? "\n" + selected.linkedTestCaseCount() + " Test Case dang lien ket se bi go lien ket (khong bi xoa)."
                : "";
        if (!Alerts.confirm("Xoa yeu cau " + selected.code() + " - " + selected.title() + "?" + warn)) {
            return;
        }
        FxAsync.run(() -> {
            RequirementApi.delete(projectId, selected.id());
            return selected;
        }, deleted -> {
            items.remove(deleted);
            statusLabel.setText("Da xoa yeu cau " + deleted.code());
        });
    }

    /** Import: chon tep -> backend trich xuat text -> xem truoc, tach -> luu. */
    @FXML
    private void onImport() {
        Long projectId = requireProject();
        if (projectId == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chon tai lieu yeu cau");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Tai lieu (*.docx, *.pdf, *.txt)", "*.docx", "*.pdf", "*.txt", "*.md"),
                new FileChooser.ExtensionFilter("Word (*.docx)", "*.docx"),
                new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"),
                new FileChooser.ExtensionFilter("Van ban (*.txt)", "*.txt", "*.md"));
        File file = chooser.showOpenDialog(table.getScene().getWindow());
        if (file == null) {
            return;
        }
        statusLabel.setText("Dang trich xuat " + file.getName() + "...");
        FxAsync.run(() -> RequirementApi.extract(projectId, file.toPath()), doc -> {
            statusLabel.setText("");
            RequirementDialogs.importPreview(doc, assignOptions, selectedFilterModule()).ifPresent(request ->
                    FxAsync.run(() -> RequirementApi.importAll(projectId, request), saved -> {
                        refresh();
                        Alerts.info("Da luu " + saved.size() + " yeu cau tu " + doc.fileName());
                    }));
        });
    }

    private void loadModules() {
        Long projectId = projectId();
        FxAsync.run(() -> RequirementApi.modules(projectId), this::applyModules);
    }

    private void applyModules(List<ModuleDto> modules) {
        moduleNames = ModuleLabels.of(modules);
        assignOptions = ModuleLabels.options(modules, "(Khong gan module)");
        Long current = selectedFilterModule();
        updatingFilter = true;
        try {
            List<Option> filterOptions = ModuleLabels.options(modules, "(Tat ca module)");
            moduleFilter.getItems().setAll(filterOptions);
            moduleFilter.setValue(ModuleLabels.find(filterOptions, current));
        } finally {
            updatingFilter = false;
        }
        table.refresh();
    }

    private void applySearch(String text) {
        String q = text == null ? "" : text.strip().toLowerCase(Locale.ROOT);
        filtered.setPredicate(q.isEmpty() ? null : r ->
                (r.code() != null && r.code().toLowerCase(Locale.ROOT).contains(q))
                        || (r.title() != null && r.title().toLowerCase(Locale.ROOT).contains(q)));
    }

    private void reselect(Long id) {
        if (id == null) {
            return;
        }
        filtered.stream().filter(r -> id.equals(r.id())).findFirst()
                .ifPresent(r -> table.getSelectionModel().select(r));
    }

    private Long selectedId() {
        RequirementDto r = table.getSelectionModel().getSelectedItem();
        return r == null ? null : r.id();
    }

    private Long selectedFilterModule() {
        Option o = moduleFilter.getValue();
        return o == null ? null : o.id();
    }

    private Long requireProject() {
        Long id = projectId();
        if (id == null) {
            Alerts.error("Hay chon du an truoc (man hinh Du an)");
        }
        return id;
    }

    private static Long projectId() {
        ProjectDto p = Session.currentProject();
        return p == null ? null : p.id();
    }
}
