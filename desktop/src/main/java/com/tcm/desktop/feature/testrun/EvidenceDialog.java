package com.tcm.desktop.feature.testrun;

import com.tcm.desktop.api.TestRunApi;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Xem / them anh minh chung cua 1 ket qua thuc thi (SRS 3.6 - dinh kem hinh anh minh chung). */
public final class EvidenceDialog {

    private EvidenceDialog() {
    }

    /**
     * @param resultId  ket qua de them anh; null = chi xem
     * @param onChanged goi sau khi them anh thanh cong (vd. tai lai bang ket qua); co the null
     */
    public static void show(List<Long> attachmentIds, Long resultId, Runnable onChanged) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Ảnh minh chứng");
        dialog.setHeaderText(attachmentIds.isEmpty() ? "Chưa có ảnh minh chứng" : attachmentIds.size() + " ảnh minh chứng");
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        StackPane holder = new StackPane(new Label(attachmentIds.isEmpty() ? "" : "Đang tải ảnh..."));
        holder.setPrefSize(820, 560);
        VBox root = new VBox(8, holder);
        VBox.setVgrow(holder, Priority.ALWAYS);
        root.setPadding(new Insets(6));
        if (resultId != null) {
            Button add = new Button("Thêm ảnh...");
            add.setOnAction(e -> {
                List<Path> files = chooseImages(dialog.getDialogPane().getScene().getWindow());
                if (files.isEmpty()) {
                    return;
                }
                add.setDisable(true);
                FxAsync.run(() -> {
                    files.forEach(f -> TestRunApi.uploadEvidence(resultId, f));
                    return files.size();
                }, n -> {
                    Alerts.info("Đã thêm " + n + " ảnh minh chứng");
                    dialog.close();
                    if (onChanged != null) {
                        onChanged.run();
                    }
                });
            });
            HBox bar = new HBox(8, add);
            bar.setAlignment(Pos.CENTER_LEFT);
            root.getChildren().add(0, bar);
        }
        dialog.getDialogPane().setContent(root);

        if (!attachmentIds.isEmpty()) {
            FxAsync.run(() -> {
                List<byte[]> images = new ArrayList<>();
                attachmentIds.forEach(id -> images.add(TestRunApi.downloadAttachment(id)));
                return images;
            }, images -> {
                Pagination pages = new Pagination(images.size(), 0);
                pages.setPageFactory(i -> page(images.get(i), attachmentIds.get(i)));
                holder.getChildren().setAll(pages);
            });
        }
        dialog.showAndWait();
    }

    /** Chon nhieu anh tu may (PNG/JPEG/GIF/WEBP). */
    static List<Path> chooseImages(Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn ảnh minh chứng");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Ảnh (*.png, *.jpg, *.jpeg, *.gif, *.webp)", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp"));
        List<File> files = chooser.showOpenMultipleDialog(owner);
        return files == null ? List.of() : files.stream().map(File::toPath).toList();
    }

    private static javafx.scene.Node page(byte[] bytes, Long id) {
        Image image = new Image(new ByteArrayInputStream(bytes));
        if (image.isError()) {
            // vd. WEBP: JavaFX khong hien thi duoc
            return new Label("Không hiển thị được ảnh #" + id + " (định dạng không hỗ trợ xem trước)");
        }
        ImageView view = new ImageView(image);
        view.setPreserveRatio(true);
        view.setFitWidth(Math.min(image.getWidth(), 800));
        ScrollPane scroll = new ScrollPane(view);
        scroll.setFitToWidth(true);
        return scroll;
    }
}
