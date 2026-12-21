package com.tcm.desktop.feature.testrun;

import com.tcm.common.dto.AttachmentDto;
import com.tcm.desktop.api.ApiException;
import com.tcm.desktop.api.TestRunApi;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import com.tcm.desktop.util.Icons;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Phan giao dien dung chung cho minh chung anh / video (man hinh Bug va Test Run):
 * chon tep, o danh sach co bieu tuong, mo video bang trinh phat mac dinh, khoa nut kem ly do.
 */
public final class EvidenceViewer {

    /** Video dang tai / mo (chan bam lap). */
    private static final Set<Long> OPENING = ConcurrentHashMap.newKeySet();

    private EvidenceViewer() {
    }

    /** Chon nhieu tep minh chung (anh + video). */
    public static List<Path> choose(Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn minh chứng (ảnh hoặc video)");
        List<String> all = new ArrayList<>(EvidenceFiles.IMAGE_PATTERNS);
        all.addAll(EvidenceFiles.VIDEO_PATTERNS);
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Ảnh và video (" + String.join(", ", all) + ")", all),
                new FileChooser.ExtensionFilter("Ảnh (PNG, JPEG, GIF, WEBP)", EvidenceFiles.IMAGE_PATTERNS),
                new FileChooser.ExtensionFilter("Video (MP4, WEBM)", EvidenceFiles.VIDEO_PATTERNS));
        List<File> files = chooser.showOpenMultipleDialog(owner);
        return files == null ? List.of() : files.stream().map(File::toPath).toList();
    }

    /** Loi cua cac tep da chon (sai loai / qua dung luong); rong = hop le. */
    public static List<String> validate(List<Path> files) {
        List<String> errors = new ArrayList<>();
        for (Path p : files) {
            Long size;
            try {
                size = Files.size(p);
            } catch (IOException e) {
                size = null;
            }
            String error = EvidenceFiles.validate(p.getFileName().toString(), size);
            if (error != null) {
                errors.add(error);
            }
        }
        return errors;
    }

    /**
     * Gan danh sach minh chung: o co bieu tuong; bam chuot vao video (hoac Enter) -> tai ve va mo.
     * Chi chon bang phim mui ten thi KHONG mo video (tranh tai/mo hang loat).
     */
    public static void install(ListView<AttachmentDto> list, Consumer<String> status) {
        list.setPlaceholder(new Label(EvidenceFiles.EMPTY_TEXT));
        list.setCellFactory(lv -> {
            ListCell<AttachmentDto> cell = cell();
            cell.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && !cell.isEmpty() && isVideo(cell.getItem())) {
                    openVideo(cell.getItem(), status);
                }
            });
            return cell;
        });
        list.setOnKeyPressed(e -> {
            AttachmentDto a = list.getSelectionModel().getSelectedItem();
            if (e.getCode() == KeyCode.ENTER && isVideo(a)) {
                openVideo(a, status);
            }
        });
    }

    public static boolean isVideo(AttachmentDto a) {
        return a != null && EvidenceFiles.kindOf(a) == EvidenceFiles.Kind.VIDEO;
    }

    /** O danh sach minh chung: bieu tuong anh / video + ten + dung luong. */
    static ListCell<AttachmentDto> cell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(AttachmentDto a, boolean empty) {
                super.updateItem(a, empty);
                if (empty || a == null) {
                    setText(null);
                    setGraphic(null);
                    setTooltip(null);
                    return;
                }
                EvidenceFiles.Kind kind = EvidenceFiles.kindOf(a);
                setGraphic(Icons.of(EvidenceFiles.glyph(kind)));
                setText(EvidenceFiles.label(a));
                setTooltip(new Tooltip(kind == EvidenceFiles.Kind.VIDEO
                        ? "Video - bấm để mở bằng trình phát mặc định" : "Ảnh"));
            }
        };
    }

    /** O danh sach tep sap tai len (chua co id). */
    public static ListCell<Path> fileCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Path p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                EvidenceFiles.Kind kind = EvidenceFiles.kindOfName(p.getFileName().toString());
                setGraphic(Icons.of(EvidenceFiles.glyph(kind)));
                String size;
                try {
                    size = " (" + EvidenceFiles.formatSize(Files.size(p)) + ")";
                } catch (IOException e) {
                    size = "";
                }
                setText(p.getFileName() + size);
            }
        };
    }

    /**
     * Tai video ve tep tam roi mo bang ung dung mac dinh cua he dieu hanh.
     * Ca tai va mo deu chay ngoai UI thread (FxAsync); loi -> thong bao tieng Viet va xoa trang thai "Đang tải".
     * Moi lan mo deu tai lai qua server (server kiem tra quyen), khong dung lai tep cua phien/nguoi dung khac.
     *
     * @param status hien trang thai cho nguoi dung ("Đang tải...", "Đã mở..."); chay tren UI thread
     */
    public static void openVideo(AttachmentDto video, Consumer<String> status) {
        if (!OPENING.add(video.id())) {
            return;   // dang tai video nay - bo qua lan bam lap
        }
        status.accept("Đang tải video " + EvidenceFiles.label(video) + "...");
        FxAsync.run(() -> {
            try {
                downloadAndOpen(video);
                return (String) null;
            } catch (ApiException e) {
                return e.getMessage();
            } finally {
                OPENING.remove(video.id());
            }
        }, error -> {
            if (error == null) {
                status.accept("Đã mở video " + EvidenceFiles.label(video));
            } else {
                status.accept("");
                Alerts.error(error);
            }
        });
    }

    /** Chay ngoai UI thread. */
    private static void downloadAndOpen(AttachmentDto video) {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            throw new ApiException(0, "OPEN_NOT_SUPPORTED", "Máy này không hỗ trợ mở video bằng ứng dụng mặc định");
        }
        Path file = download(video);
        try {
            Desktop.getDesktop().open(file.toFile());
        } catch (IOException | RuntimeException e) {
            throw new ApiException(0, "OPEN_FAILED", "Không mở được video - hãy cài trình phát video hỗ trợ "
                    + EvidenceFiles.tempSuffix(video).substring(1).toUpperCase(Locale.ROOT) + ". Tệp đã tải về: " + file);
        }
    }

    private static Path download(AttachmentDto video) {
        Path temp;
        try {
            temp = Files.createTempFile("tcm-minh-chung-" + video.id() + "-", EvidenceFiles.tempSuffix(video));
        } catch (IOException e) {
            throw new ApiException(0, "TEMP_FILE_ERROR", "Không tạo được tệp tạm để tải video");
        }
        temp.toFile().deleteOnExit();
        try {
            TestRunApi.downloadAttachmentTo(video.id(), temp);
        } catch (RuntimeException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // tep tam se bi xoa khi thoat ung dung
            }
            throw e;
        }
        return temp;
    }

    /**
     * Khoa / mo nut. JavaFX khong hien tooltip tren nut bi khoa (khong nhan su kien chuot) nen tooltip
     * ly do dat tren {@code holder} - node boc ngoai nut.
     *
     * @param reason ly do khoa; null = mo nut
     */
    public static void lock(Button button, Node holder, String reason) {
        button.setDisable(reason != null);
        Tooltip old = (Tooltip) holder.getProperties().remove(Tooltip.class);
        if (old != null) {
            Tooltip.uninstall(holder, old);
        }
        if (reason != null) {
            Tooltip tip = new Tooltip(reason);
            Tooltip.install(holder, tip);
            holder.getProperties().put(Tooltip.class, tip);
        }
    }
}
