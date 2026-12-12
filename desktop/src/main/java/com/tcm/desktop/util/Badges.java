package com.tcm.desktop.util;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.Map;
import java.util.Set;

/**
 * Hien trang thai/uu tien/muc do trong bang thanh "nhan mau" (badge).
 * Tu ap dung cho cac cot co tieu de trong {@link #HEADERS} ma chua co cellFactory rieng,
 * nen cac man hinh khong can sua code.
 */
public final class Badges {

    /** Tieu de cot (khong phan biet hoa thuong) duoc hien dang badge. */
    static final Set<String> HEADERS = Set.of(
            "trạng thái", "ưu tiên", "mức độ", "mức độ nghiêm trọng", "kết quả", "vai trò", "loại", "nguồn");

    /** Nhan -> sac thai mau (success, danger, warning, info, neutral, accent). */
    private static final Map<String, String> TONES = Map.ofEntries(
            // Ket qua thuc thi
            Map.entry("pass", "success"), Map.entry("fail", "danger"),
            Map.entry("blocked", "warning"), Map.entry("not run", "neutral"),
            // Uu tien
            Map.entry("thấp", "neutral"), Map.entry("trung bình", "info"),
            Map.entry("cao", "warning"), Map.entry("khẩn cấp", "danger"),
            // Muc do nghiem trong
            Map.entry("rất nhẹ", "neutral"), Map.entry("nhẹ", "info"), Map.entry("nghiêm trọng", "warning"),
            Map.entry("rất nghiêm trọng", "danger"), Map.entry("chặn hoạt động", "danger"),
            // Trang thai du an / dot / nhiem vu
            Map.entry("tạm dừng", "warning"),
            Map.entry("hoàn thành", "success"), Map.entry("lưu trữ", "neutral"),
            Map.entry("kế hoạch", "neutral"), Map.entry("đang thực hiện", "info"),
            Map.entry("chưa làm", "neutral"), Map.entry("đang làm", "info"), Map.entry("đã xong", "success"),
            // Vong doi Bug
            Map.entry("mới", "info"), Map.entry("đã phân công", "accent"), Map.entry("đang xử lý", "warning"),
            Map.entry("đã sửa", "accent"), Map.entry("kiểm thử lại", "info"),
            Map.entry("đã đóng", "success"), Map.entry("mở lại", "danger"),
            // Khac
            Map.entry("hợp lệ", "success"), Map.entry("không hợp lệ", "danger"),
            Map.entry("chờ duyệt", "warning"), Map.entry("đã duyệt", "success"), Map.entry("từ chối", "danger"),
            Map.entry("ai", "accent"), Map.entry("hoạt động", "success"), Map.entry("đã khóa", "danger"),
            Map.entry("quản trị viên", "danger"), Map.entry("quản lý dự án", "accent"),
            Map.entry("tester", "info"), Map.entry("developer", "neutral"));

    private Badges() {
    }

    /** Sac thai mau cho mot nhan; null neu nhan khong thuoc danh sach. */
    public static String toneOf(String text) {
        return text == null ? null : TONES.get(text.strip().toLowerCase());
    }

    /** Tao Label dang badge cho mot nhan. */
    public static Label of(String text) {
        Label l = new Label(text);
        l.getStyleClass().addAll("badge", "badge-" + (toneOf(text) == null ? "neutral" : toneOf(text)));
        l.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        return l;
    }

    /**
     * Duyet cay giao dien: ap dung badge cho cac cot phu hop trong moi TableView,
     * va giu nut khong bi co lai thanh "..." khi thieu cho.
     */
    public static void decorate(Node root) {
        if (root instanceof javafx.scene.control.Button button) {
            button.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        }
        // Nhan ngan dung truoc o loc trong hang ngang (vd. "Trạng thái") khong bi co thanh "..."
        if (root instanceof Label label && !label.isWrapText()
                && label.getParent() instanceof javafx.scene.layout.HBox) {
            label.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        }
        if (root instanceof TableView<?> table) {
            table.getColumns().forEach(Badges::decorateColumn);
        }
        if (root instanceof Parent p) {
            p.getChildrenUnmodifiable().forEach(Badges::decorate);
        }
        if (root instanceof javafx.scene.control.TabPane tabs) {
            tabs.getTabs().forEach(t -> {
                if (t.getContent() != null) {
                    decorate(t.getContent());
                }
            });
        }
        if (root instanceof javafx.scene.control.SplitPane split) {
            split.getItems().forEach(Badges::decorate);
        }
        if (root instanceof javafx.scene.control.ScrollPane scroll && scroll.getContent() != null) {
            decorate(scroll.getContent());
        }
        if (root instanceof javafx.scene.control.TitledPane titled && titled.getContent() != null) {
            decorate(titled.getContent());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void decorateColumn(TableColumn<?, ?> column) {
        column.getColumns().forEach(Badges::decorateColumn);
        String header = column.getText() == null ? "" : column.getText().strip().toLowerCase();
        if (!HEADERS.contains(header) || column.getCellFactory() != TableColumn.DEFAULT_CELL_FACTORY) {
            return;
        }
        ((TableColumn) column).setCellFactory(col -> new TableCell<Object, Object>() {
            @Override
            protected void updateItem(Object item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null || String.valueOf(item).isBlank()) {
                    setGraphic(null);
                    return;
                }
                String text = item instanceof Enum<?> ? Vi.label(item) : String.valueOf(item);
                setGraphic(toneOf(text) == null ? new Label(text) : of(text));
            }
        });
    }
}
