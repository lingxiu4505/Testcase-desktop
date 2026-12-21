package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.AttachmentDto;
import com.tcm.common.enums.Role;
import com.tcm.desktop.api.ApiException;
import com.tcm.desktop.api.TestRunApi;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Xem / them minh chung (anh, video) cua 1 ket qua thuc thi (SRS 3.6 - dinh kem minh chung). */
public final class EvidenceDialog {

    private EvidenceDialog() {
    }

    /**
     * @param attachments minh chung hien co
     * @param resultId    ket qua de them minh chung; null = chi xem
     * @param lockReason  ly do khong duoc them (hien tooltip tren nut bi khoa); null + resultId null = chi xem
     *                    (an nut Them va Xoa, vd. hop thoai Lich su thuc thi)
     * @param deleteLock  ly do khoa nut Xoa cho ca danh sach (vd. dot da hoan thanh); null = theo quyen
     * @param onChanged   goi khi dong hop thoai neu da them / xoa minh chung (vd. tai lai bang ket qua); co the null
     */
    public static void show(List<AttachmentDto> attachments, Long resultId, String lockReason, String deleteLock,
                            Runnable onChanged) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Minh chứng");
        dialog.setHeaderText(attachments.isEmpty() ? EvidenceFiles.EMPTY_TEXT
                : "Minh chứng: " + EvidenceFiles.summary(attachments));
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        ListView<AttachmentDto> list = new ListView<>();
        Label status = new Label();
        EvidenceViewer.install(list, status::setText);
        list.getItems().setAll(attachments);
        list.setPrefWidth(260);

        StackPane preview = new StackPane(new Label(attachments.isEmpty() ? "" : "Chọn một minh chứng để xem"));
        preview.setPrefSize(640, 520);
        list.getSelectionModel().selectedItemProperty().addListener((obs, o, a) -> showItem(a, list, preview, status));

        HBox body = new HBox(8, list, preview);
        HBox.setHgrow(preview, Priority.ALWAYS);
        VBox root = new VBox(8, body, status);
        VBox.setVgrow(body, Priority.ALWAYS);
        root.setPadding(new Insets(6));

        HBox bar = new HBox(8);
        bar.setAlignment(Pos.CENTER_LEFT);
        boolean[] changed = {false};
        dialog.setOnHidden(e -> {
            if (changed[0] && onChanged != null) {
                onChanged.run();   // da xoa minh chung -> tai lai bang ket qua
            }
        });
        if (resultId != null || lockReason != null) {
            Button add = new Button("Thêm minh chứng...");
            StackPane addHolder = new StackPane(add);
            bar.getChildren().add(addHolder);
            EvidenceViewer.lock(add, addHolder, resultId == null ? lockReason : null);
            add.setOnAction(e -> {
                List<Path> files = EvidenceViewer.choose(dialog.getDialogPane().getScene().getWindow());
                if (files.isEmpty()) {
                    return;
                }
                List<String> errors = EvidenceViewer.validate(files);
                if (!errors.isEmpty()) {
                    Alerts.error(String.join("\n", errors));
                    return;
                }
                add.setDisable(true);
                status.setText("Đang tải lên " + files.size() + " tệp...");
                FxAsync.run(() -> upload(resultId, files), result -> {
                    if (result.error() != null) {
                        // tep da tai len van giu; bao tep loi, cho thu lai
                        add.setDisable(false);
                        status.setText("");
                        Alerts.error((result.uploaded() == 0 ? "" : "Đã thêm " + result.uploaded()
                                + " minh chứng. ") + result.error());
                        if (result.uploaded() == 0) {
                            return;
                        }
                    } else {
                        Alerts.info("Đã thêm " + result.uploaded() + " minh chứng");
                    }
                    changed[0] = true;
                    dialog.close();   // setOnHidden goi onChanged
                });
            });
        }
        if (resultId != null || lockReason != null) {
            // man Test Run (khong phai hop thoai Lich su thuc thi - chi xem)
            addDeleteButton(dialog, bar, list, status, deleteLock, changed);
        }
        root.getChildren().add(0, bar);
        dialog.getDialogPane().setContent(root);
        if (!attachments.isEmpty()) {
            list.getSelectionModel().selectFirst();
        }
        dialog.showAndWait();
    }

    /** Nut "Xóa minh chứng": hoi xac nhan, khoa theo quyen / dot da hoan thanh / dang xoa. */
    private static void addDeleteButton(Dialog<Void> dialog, HBox bar, ListView<AttachmentDto> list, Label status,
                                        String deleteLock, boolean[] changed) {
        Button delete = new Button("Xóa minh chứng");
        StackPane holder = new StackPane(delete);
        bar.getChildren().add(holder);
        boolean[] deleting = {false};
        Runnable lock = () -> EvidenceViewer.lock(delete, holder, deleting[0] ? "Đang xóa minh chứng..."
                : EvidenceFiles.deleteLockReason(list.getSelectionModel().getSelectedItem(), currentUserId(),
                currentRole(), deleteLock));
        list.getSelectionModel().selectedItemProperty().addListener((obs, o, a) -> lock.run());
        lock.run();
        delete.setOnAction(e -> {
            AttachmentDto a = list.getSelectionModel().getSelectedItem();
            if (a == null || !Alerts.confirm(EvidenceFiles.deleteConfirm(a))) {
                return;
            }
            deleting[0] = true;
            changed[0] = true;   // dong hop thoai giua chung van tai lai bang ket qua
            lock.run();
            status.setText("Đang xóa " + EvidenceFiles.label(a) + "...");
            FxAsync.run(() -> {
                try {
                    TestRunApi.deleteAttachment(a.id());
                    return (String) null;
                } catch (ApiException ex) {
                    return ex.getMessage();
                }
            }, error -> {
                deleting[0] = false;
                if (error == null) {
                    list.getItems().remove(a);
                    dialog.setHeaderText(list.getItems().isEmpty() ? EvidenceFiles.EMPTY_TEXT
                            : "Minh chứng: " + EvidenceFiles.summary(list.getItems()));
                    status.setText("Đã xóa minh chứng " + EvidenceFiles.label(a));
                } else {
                    status.setText("");
                    Alerts.error(error);
                }
                lock.run();
            });
        });
    }

    private static Long currentUserId() {
        return Session.user() == null ? null : Session.user().id();
    }

    private static Role currentRole() {
        return Session.user() == null ? null : Session.user().role();
    }

    private record Uploaded(int uploaded, String error) {
    }

    /** Tai len lan luot; dung o tep loi dau tien (cac tep truoc do da luu). Chay ngoai UI thread. */
    private static Uploaded upload(long resultId, List<Path> files) {
        int done = 0;
        for (Path f : files) {
            try {
                TestRunApi.uploadEvidence(resultId, f);
                done++;
            } catch (ApiException e) {
                return new Uploaded(done, "Không tải lên được '" + f.getFileName() + "': " + e.getMessage());
            }
        }
        return new Uploaded(done, null);
    }

    /**
     * Anh: tai ve va xem ngay trong hop thoai. Video: hien nut mo (bam vao video trong danh sach cung mo) -
     * khong tu tai khi chi di chuyen lua chon.
     */
    private static void showItem(AttachmentDto a, ListView<AttachmentDto> list, StackPane preview, Label status) {
        if (a == null) {
            preview.getChildren().setAll(new Label(""));
            return;
        }
        if (EvidenceFiles.kindOf(a) == EvidenceFiles.Kind.VIDEO) {
            Button open = new Button("Mở video");
            open.getStyleClass().add("primary");
            open.setOnAction(e -> EvidenceViewer.openVideo(a, status::setText));
            VBox box = new VBox(8, new Label("Video " + EvidenceFiles.label(a)), open,
                    new Label("Video được tải về tệp tạm và mở bằng trình phát mặc định của máy."));
            box.setAlignment(Pos.CENTER);
            preview.getChildren().setAll(box);
            return;
        }
        preview.getChildren().setAll(new Label("Đang tải..."));
        FxAsync.run(() -> TestRunApi.downloadAttachment(a.id()), bytes -> {
            if (Objects.equals(list.getSelectionModel().getSelectedItem(), a)) {
                preview.getChildren().setAll(imagePage(bytes, a));
            }
        });
    }

    private static Node imagePage(byte[] bytes, AttachmentDto a) {
        Image image = new Image(new ByteArrayInputStream(bytes));
        if (image.isError()) {
            // vd. WEBP: JavaFX khong hien thi duoc
            return new Label("Không hiển thị được ảnh " + EvidenceFiles.label(a) + " (định dạng không hỗ trợ xem trước)");
        }
        ImageView view = new ImageView(image);
        view.setPreserveRatio(true);
        view.setFitWidth(Math.min(image.getWidth(), 620));
        ScrollPane scroll = new ScrollPane(view);
        scroll.setFitToWidth(true);
        return scroll;
    }
}
