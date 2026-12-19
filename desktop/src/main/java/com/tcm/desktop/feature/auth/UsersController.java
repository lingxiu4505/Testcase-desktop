package com.tcm.desktop.feature.auth;

import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.Role;
import com.tcm.desktop.api.UserApi;
import com.tcm.desktop.session.Session;
import com.tcm.desktop.util.Alerts;
import com.tcm.desktop.util.FxAsync;
import com.tcm.desktop.util.Vi;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.Locale;
import java.util.Objects;

/** TV1 - Quan ly tai khoan: cap tai khoan, dat lai mat khau, phan quyen, khoa/mo khoa (SRS 3.1). Chi Admin. */
public class UsersController {

    @FXML private TextField searchField;
    @FXML private TableView<UserDto> table;
    @FXML private TableColumn<UserDto, String> usernameCol;
    @FXML private TableColumn<UserDto, String> fullNameCol;
    @FXML private TableColumn<UserDto, String> emailCol;
    @FXML private TableColumn<UserDto, String> roleCol;
    @FXML private TableColumn<UserDto, String> activeCol;
    @FXML private ComboBox<Role> roleCombo;
    @FXML private Button changeRoleButton;
    @FXML private Button toggleActiveButton;
    @FXML private Button resetPasswordButton;

    private final ObservableList<UserDto> users = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        usernameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().username()));
        fullNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().fullName()));
        emailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().email()));
        roleCol.setCellValueFactory(c -> new SimpleStringProperty(Vi.label(c.getValue().role())));
        activeCol.setCellValueFactory(c -> new SimpleStringProperty(statusText(c.getValue())));

        FilteredList<UserDto> filtered = new FilteredList<>(users);
        searchField.textProperty().addListener((obs, old, text) -> filtered.setPredicate(u -> matches(u, text)));
        table.setItems(filtered);

        Vi.fill(roleCombo, Role.class);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> onSelect(selected));
        onSelect(null);
        refresh();
    }

    @FXML
    private void refresh() {
        Long selectedId = selectedId();
        FxAsync.run(UserApi::list, list -> {
            users.setAll(list);
            reselect(selectedId);
        });
    }

    /** Admin cap tai khoan (khong con tu dang ky): he thong sinh mat khau tam, hien 1 lan. */
    @FXML
    private void createUser() {
        AccountDialogs.createUser().ifPresent(req -> FxAsync.run(() -> UserApi.create(req), res -> {
            users.add(res.user());
            reselect(res.user().id());
            AccountDialogs.showTemporaryPassword("Đã tạo tài khoản", res);
        }));
    }

    @FXML
    private void resetPassword() {
        UserDto user = table.getSelectionModel().getSelectedItem();
        if (user == null) {
            return;
        }
        if (!Alerts.confirm("Đặt lại mật khẩu cho '" + user.username() + "'? Mật khẩu hiện tại sẽ không dùng được "
                + "nữa; người dùng phải đăng nhập bằng mật khẩu tạm và đổi mật khẩu.")) {
            return;
        }
        FxAsync.run(() -> UserApi.resetPassword(user.id()), res -> {
            replace(res.user());
            AccountDialogs.showTemporaryPassword("Đã đặt lại mật khẩu", res);
        });
    }

    @FXML
    private void changeRole() {
        UserDto user = table.getSelectionModel().getSelectedItem();
        Role role = roleCombo.getValue();
        if (user == null || role == null || role == user.role()) {
            return;
        }
        if (!Alerts.confirm("Đổi vai trò của '" + user.username() + "' từ " + user.role() + " sang " + role + "?")) {
            return;
        }
        FxAsync.run(() -> UserApi.changeRole(user.id(), role), this::replace);
    }

    @FXML
    private void toggleActive() {
        UserDto user = table.getSelectionModel().getSelectedItem();
        if (user == null) {
            return;
        }
        boolean lock = user.active();
        String question = lock
                ? "Khóa tài khoản '" + user.username() + "'? Người dùng sẽ không đăng nhập được."
                : "Mở khóa tài khoản '" + user.username() + "'?";
        if (!Alerts.confirm(question)) {
            return;
        }
        FxAsync.run(() -> UserApi.setActive(user.id(), !lock), this::replace);
    }

    private void onSelect(UserDto user) {
        boolean none = user == null;
        // khong cho tu khoa / tu doi vai tro (backend cung chan)
        boolean isMe = !none && Session.user() != null && Objects.equals(user.id(), Session.user().id());
        roleCombo.setDisable(none || isMe);
        changeRoleButton.setDisable(none || isMe);
        toggleActiveButton.setDisable(none || isMe);
        resetPasswordButton.setDisable(none || isMe);   // tu doi mat khau o man hinh Thong tin ca nhan
        roleCombo.setValue(none ? null : user.role());
        toggleActiveButton.setText(!none && !user.active() ? "Mở khóa tài khoản" : "Khóa tài khoản");
    }

    private void replace(UserDto updated) {
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).id().equals(updated.id())) {
                users.set(i, updated);
                break;
            }
        }
        reselect(updated.id());
    }

    private void reselect(Long id) {
        if (id == null) {
            return;
        }
        table.getItems().stream().filter(u -> u.id().equals(id)).findFirst()
                .ifPresent(u -> table.getSelectionModel().select(u));
    }

    private Long selectedId() {
        UserDto u = table.getSelectionModel().getSelectedItem();
        return u == null ? null : u.id();
    }

    static String statusText(UserDto u) {
        if (!u.active()) {
            return "Đã khóa";
        }
        return u.mustChangePassword() ? "Chờ đổi mật khẩu" : "Hoạt động";
    }

    private static boolean matches(UserDto u, String text) {
        if (text == null || text.isBlank()) {
            return true;
        }
        String q = text.trim().toLowerCase(Locale.ROOT);
        return contains(u.username(), q) || contains(u.fullName(), q) || contains(u.email(), q);
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }
}
