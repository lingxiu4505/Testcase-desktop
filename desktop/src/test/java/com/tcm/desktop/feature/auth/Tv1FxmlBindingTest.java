package com.tcm.desktop.feature.auth;

import javafx.fxml.FXML;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Khong chay duoc giao dien JavaFX trong CI -> kiem tra tinh khop giua FXML va controller:
 * moi field @FXML co fx:id cung kieu, moi onAction="#x" co method x trong controller.
 */
class Tv1FxmlBindingTest {

    private static final String FXML_NS = "http://javafx.com/fxml";
    private static final List<String> PACKAGES = List.of(
            "javafx.scene.control.", "javafx.scene.layout.", "javafx.scene.chart.", "javafx.scene.image.");

    @ParameterizedTest
    @ValueSource(strings = {"/com/tcm/desktop/view/auth/login.fxml", "/com/tcm/desktop/view/auth/users.fxml",
            "/com/tcm/desktop/view/auth/profile.fxml", "/com/tcm/desktop/view/auth/change-password.fxml",
            "/com/tcm/desktop/view/requirement/requirements.fxml"})
    void fxmlKhopVoiController(String resource) throws Exception {
        Document doc;
        try (InputStream in = getClass().getResourceAsStream(resource)) {
            assertNotNull(in, "Khong tim thay " + resource);
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            doc = f.newDocumentBuilder().parse(in);
        }
        Element root = doc.getDocumentElement();
        String controllerName = root.getAttributeNS(FXML_NS, "controller");
        Class<?> controller = Class.forName(controllerName, false, getClass().getClassLoader());

        Map<String, String> idToTag = new HashMap<>();
        NodeList all = doc.getElementsByTagName("*");
        for (int i = 0; i < all.getLength(); i++) {
            Element e = (Element) all.item(i);
            String id = e.getAttributeNS(FXML_NS, "id");
            if (!id.isEmpty()) {
                idToTag.put(id, e.getLocalName());
            }
            String action = e.getAttribute("onAction");
            if (action.startsWith("#")) {
                assertTrue(hasHandler(controller, action.substring(1)),
                        resource + ": thieu method " + action.substring(1) + " trong " + controller.getSimpleName());
            }
        }

        for (Field field : controller.getDeclaredFields()) {
            if (!field.isAnnotationPresent(FXML.class)) {
                continue;
            }
            String tag = idToTag.get(field.getName());
            if (tag == null) {
                fail(resource + ": field @FXML '" + field.getName() + "' khong co fx:id tuong ung");
            }
            Class<?> tagClass = resolve(tag);
            assertTrue(field.getType().isAssignableFrom(tagClass),
                    resource + ": fx:id '" + field.getName() + "' la " + tag + " nhung field kieu "
                            + field.getType().getSimpleName());
        }
    }

    private static boolean hasHandler(Class<?> controller, String name) {
        for (Method m : controller.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() <= 1) {
                return true;
            }
        }
        return false;
    }

    private static Class<?> resolve(String tag) {
        for (String p : PACKAGES) {
            try {
                return Class.forName(p + tag, false, Tv1FxmlBindingTest.class.getClassLoader());
            } catch (ClassNotFoundException ignored) {
                // thu package tiep theo
            }
        }
        throw new AssertionError("Khong xac dinh duoc lop JavaFX cho the <" + tag + ">");
    }
}
