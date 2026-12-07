package com.tcm.desktop.feature.requirement;

import com.tcm.common.dto.RequirementDto;
import com.tcm.common.dto.RequirementImportRequest;
import com.tcm.desktop.api.RequirementApi.ExtractedDocument;
import com.tcm.desktop.feature.requirement.ModuleLabels.Option;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

/** Hop thoai them/sua yeu cau va xem truoc khi import tai lieu (SRS 3.3). */
final class RequirementDialogs {

    private RequirementDialogs() {
    }

    /** Them (existing == null) hoac sua yeu cau. moduleOptions[0] la "Khong gan module". */
    static Optional<RequirementDto> edit(RequirementDto existing, List<Option> moduleOptions, Long defaultModuleId) {
        Dialog<RequirementDto> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Them yeu cau" : "Sua yeu cau " + existing.code());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResizable(true);

        TextField code = new TextField(existing == null ? "" : existing.code());
        code.setPromptText("De trong de he thong tu sinh (REQ-001...)");
        TextField title = new TextField(existing == null ? "" : existing.title());
        ComboBox<Option> module = new ComboBox<>();
        module.getItems().setAll(moduleOptions);
        module.setValue(ModuleLabels.find(moduleOptions, existing == null ? defaultModuleId : existing.moduleId()));
        module.setMaxWidth(Double.MAX_VALUE);
        TextArea content = new TextArea(existing == null ? "" : existing.content());
        content.setWrapText(true);
        content.setPrefRowCount(12);

        GridPane grid = form();
        grid.addRow(0, new Label("Ma yeu cau"), code);
        grid.addRow(1, new Label("Tieu de *"), title);
        grid.addRow(2, new Label("Module"), module);
        grid.add(new Label("Noi dung *"), 0, 3);
        grid.add(content, 1, 3);
        GridPane.setVgrow(content, Priority.ALWAYS);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().setPrefWidth(640);

        Node ok = dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.disableProperty().bind(Bindings.createBooleanBinding(
                () -> title.getText().isBlank() || content.getText().isBlank(),
                title.textProperty(), content.textProperty()));

        dialog.setResultConverter(bt -> bt != ButtonType.OK ? null : new RequirementDto(
                existing == null ? null : existing.id(),
                existing == null ? null : existing.projectId(),
                module.getValue() == null ? null : module.getValue().id(),
                code.getText().isBlank() ? null : code.getText().strip(),
                title.getText().strip(),
                content.getText().strip(),
                existing == null ? null : existing.source(),
                existing == null ? 0 : existing.linkedTestCaseCount()));
        return dialog.showAndWait();
    }

    /**
     * Buoc xem truoc khi import: sua text trich xuat, chon cach tach, chinh tung yeu cau roi luu.
     * moduleOptions[0] la "Khong gan module".
     */
    static Optional<RequirementImportRequest> importPreview(ExtractedDocument doc, List<Option> moduleOptions,
                                                            Long defaultModuleId) {
        Dialog<RequirementImportRequest> dialog = new Dialog<>();
        dialog.setTitle("Import yeu cau tu " + doc.fileName());
        dialog.setResizable(true);
        ButtonType save = new ButtonType("Luu cac yeu cau", ButtonType.OK.getButtonData());
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        TextArea source = new TextArea(doc.text());
        source.setWrapText(true);

        ChoiceBox<RequirementSplitter.Mode> mode = new ChoiceBox<>();
        mode.getItems().setAll(RequirementSplitter.Mode.values());
        mode.setValue(RequirementSplitter.Mode.HEADING);
        ComboBox<Option> module = new ComboBox<>();
        module.getItems().setAll(moduleOptions);
        module.setValue(ModuleLabels.find(moduleOptions, defaultModuleId));

        TableView<Row> table = new TableView<>();
        table.setEditable(true);
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        TableColumn<Row, String> codeCol = editableColumn("Ma (trong = tu sinh)", 130, r -> r.code);
        TableColumn<Row, String> titleCol = editableColumn("Tieu de", 330, r -> r.title);
        table.getColumns().add(codeCol);
        table.getColumns().add(titleCol);
        table.setPlaceholder(new Label("Khong tach duoc yeu cau nao - thu cach tach khac"));

        // Noi dung cua dong dang chon: sua truc tiep
        TextArea pieceContent = new TextArea();
        pieceContent.setWrapText(true);
        pieceContent.setPrefRowCount(6);
        pieceContent.setPromptText("Chon 1 dong de xem/sua noi dung");
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (old != null) {
                pieceContent.textProperty().unbindBidirectional(old.content);
            }
            if (row != null) {
                pieceContent.textProperty().bindBidirectional(row.content);
            } else {
                pieceContent.clear();
            }
        });

        Runnable resplit = () -> {
            table.getItems().setAll(RequirementSplitter.split(source.getText(), mode.getValue()).stream()
                    .map(Row::new).toList());
            if (!table.getItems().isEmpty()) {
                table.getSelectionModel().select(0);
            }
        };
        mode.valueProperty().addListener((obs, o, n) -> resplit.run());
        Button splitButton = new Button("Tach lai");
        splitButton.setOnAction(e -> resplit.run());
        Button removeButton = new Button("Bo dong da chon");
        removeButton.setOnAction(e -> table.getItems().removeAll(List.copyOf(table.getSelectionModel().getSelectedItems())));
        removeButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        resplit.run();

        VBox left = new VBox(6, new Label("Van ban trich xuat (" + doc.source() + ") - co the sua truoc khi tach"), source);
        VBox.setVgrow(source, Priority.ALWAYS);
        Label count = new Label();
        count.textProperty().bind(Bindings.size(table.getItems()).asString("%d yeu cau"));
        VBox right = new VBox(6, new HBox(8, count, removeButton), table, new Label("Noi dung yeu cau"), pieceContent);
        VBox.setVgrow(table, Priority.ALWAYS);
        SplitPane split = new SplitPane(left, right);
        split.setOrientation(Orientation.HORIZONTAL);
        split.setDividerPositions(0.42);
        VBox.setVgrow(split, Priority.ALWAYS);

        HBox options = new HBox(8, new Label("Cach tach"), mode, splitButton, new Label("Gan module"), module);
        options.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox root = new VBox(10, options, split);
        root.setPadding(new Insets(10));
        root.setPrefSize(1050, 620);
        dialog.getDialogPane().setContent(root);

        Node ok = dialog.getDialogPane().lookupButton(save);
        ok.disableProperty().bind(Bindings.isEmpty(table.getItems()));

        dialog.setResultConverter(bt -> {
            if (bt != save) {
                return null;
            }
            Long moduleId = module.getValue() == null ? null : module.getValue().id();
            List<RequirementDto> items = table.getItems().stream()
                    .filter(r -> !r.title.get().isBlank() || !r.content.get().isBlank())
                    .map(r -> r.toDto(moduleId))
                    .toList();
            return new RequirementImportRequest(doc.source(), doc.fileName(), items);
        });
        return dialog.showAndWait();
    }

    private static TableColumn<Row, String> editableColumn(String header, double width,
                                                           java.util.function.Function<Row, StringProperty> prop) {
        TableColumn<Row, String> col = new TableColumn<>(header);
        col.setPrefWidth(width);
        col.setCellValueFactory(c -> prop.apply(c.getValue()));
        col.setCellFactory(TextFieldTableCell.forTableColumn());
        col.setOnEditCommit(e -> prop.apply(e.getRowValue()).set(e.getNewValue() == null ? "" : e.getNewValue()));
        return col;
    }

    private static GridPane form() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        ColumnConstraints labels = new ColumnConstraints();
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, fields);
        return grid;
    }

    /** Dong trong bang xem truoc (co the sua). */
    private static final class Row {
        final StringProperty code;
        final StringProperty title;
        final StringProperty content;

        Row(RequirementSplitter.Piece piece) {
            code = new SimpleStringProperty(piece.code() == null ? "" : piece.code());
            title = new SimpleStringProperty(piece.title());
            content = new SimpleStringProperty(piece.content());
        }

        RequirementDto toDto(Long moduleId) {
            String c = code.get().strip();
            String t = title.get().strip();
            String body = content.get().strip();
            // Backend bat buoc tieu de va noi dung: bu cho nhau neu thieu 1 ben
            if (t.isEmpty()) {
                t = RequirementSplitter.toPiece(body).title();
            }
            if (body.isEmpty()) {
                body = t;
            }
            return new RequirementDto(null, null, moduleId, c.isEmpty() ? null : c, t, body, null, 0);
        }
    }
}
