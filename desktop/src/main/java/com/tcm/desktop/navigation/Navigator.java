package com.tcm.desktop.navigation;

import com.tcm.desktop.util.Badges;
import com.tcm.desktop.util.Theme;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

public final class Navigator {

    private static Stage stage;
    private static BorderPane mainLayout;
    private static final ObjectProperty<View> CURRENT = new SimpleObjectProperty<>();

    private Navigator() {
    }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    /** Man hinh dang hien - sidebar lang nghe de to sang muc tuong ung. */
    public static ReadOnlyObjectProperty<View> currentViewProperty() {
        return CURRENT;
    }

    public static void goTo(View view) {
        if (view.inMainContent() && mainLayout == null) {
            goTo(View.MAIN);
        }
        Parent root = load(view);
        Badges.decorate(root);
        if (view.inMainContent()) {
            // main.fxml: sidebar ben trai, khung "content" (thanh tren cung + noi dung) o giua
            BorderPane content = (BorderPane) mainLayout.lookup("#content");
            (content == null ? mainLayout : content).setCenter(root);
            CURRENT.set(view);
            return;
        }
        mainLayout = view == View.MAIN ? (BorderPane) root : null;
        CURRENT.set(view);
        double w = stage.getScene() == null ? 0 : stage.getWidth();
        double h = stage.getScene() == null ? 0 : stage.getHeight();
        Scene scene = new Scene(root);
        Theme.apply(scene);
        stage.setScene(scene);
        if (w > 0) {
            // Giu kich thuoc cua so khi doi tu man hinh dang nhap sang man hinh chinh
            stage.setWidth(w);
            stage.setHeight(h);
        }
    }

    private static Parent load(View view) {
        try {
            return FXMLLoader.load(Objects.requireNonNull(Navigator.class.getResource(view.fxml()),
                    "Không tìm thấy " + view.fxml()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
