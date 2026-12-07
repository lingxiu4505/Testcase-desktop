package com.tcm.desktop.feature.testrun;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Khong chay duoc JavaFX trong CI -> kiem tra tinh FXML man hinh TV3: moi fx:id co field,
 * moi onAction="#x" co method trong controller (loi nay chi lo ra khi mo man hinh).
 */
class Tv3FxmlBindingTest {

    @ParameterizedTest
    @ValueSource(strings = {"/com/tcm/desktop/view/testcase/test-cases.fxml", "/com/tcm/desktop/view/testrun/test-runs.fxml"})
    void fxIdVaHandlerKhopController(String fxml) throws Exception {
        Element root;
        try (InputStream in = getClass().getResourceAsStream(fxml)) {
            assertNotNull(in, "Khong tim thay " + fxml);
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            root = f.newDocumentBuilder().parse(in).getDocumentElement();
        }
        String controllerName = root.getAttributeNS("http://javafx.com/fxml", "controller");
        Class<?> controller = Class.forName(controllerName, false, getClass().getClassLoader());

        List<String> ids = new ArrayList<>();
        List<String> handlers = new ArrayList<>();
        collect(root, ids, handlers);
        assertFalse(ids.isEmpty());
        for (String id : ids) {
            assertTrue(Arrays.stream(controller.getDeclaredFields()).anyMatch(fl -> fl.getName().equals(id)),
                    fxml + ": thieu field " + id + " trong " + controller.getSimpleName());
        }
        for (String h : handlers) {
            assertTrue(Arrays.stream(controller.getDeclaredMethods())
                            .anyMatch(m -> m.getName().equals(h) && m.getParameterCount() == 0),
                    fxml + ": thieu method " + h + "() trong " + controller.getSimpleName());
        }
    }

    private static void collect(Element e, List<String> ids, List<String> handlers) {
        String id = e.getAttributeNS("http://javafx.com/fxml", "id");
        if (!id.isEmpty()) {
            ids.add(id);
        }
        String action = e.getAttribute("onAction");
        if (action.startsWith("#")) {
            handlers.add(action.substring(1));
        }
        NodeList children = e.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (n instanceof Element child) {
                collect(child, ids, handlers);
            }
        }
    }
}
