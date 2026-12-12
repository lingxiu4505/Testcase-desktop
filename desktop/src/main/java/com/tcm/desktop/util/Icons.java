package com.tcm.desktop.util;

import javafx.scene.control.Label;
import javafx.scene.control.Labeled;

/**
 * Bieu tuong tu font "Segoe MDL2 Assets" co san tren Windows 10/11 (NFR01) - khong can thu vien ngoai.
 * Ma ky tu da duoc kiem tra co trong segmdl2.ttf.
 */
public final class Icons {

    public static final String FOLDER = "";
    public static final String DOCUMENT = "";
    public static final String LIGHTNING = "";
    public static final String CHECKLIST = "";
    public static final String PLAY = "";
    public static final String BUG = "";
    public static final String CHART = "";
    public static final String PEOPLE = "";
    public static final String CONTACT = "";
    public static final String SIGN_OUT = "";
    public static final String LOCK = "";

    private Icons() {
    }

    public static Label of(String glyph) {
        Label l = new Label(glyph);
        l.getStyleClass().add("icon");
        return l;
    }

    /** Dat bieu tuong ben trai chu cua nut/nhan. */
    public static void set(Labeled target, String glyph) {
        target.setGraphic(of(glyph));
        target.setGraphicTextGap(10);
    }
}
