package com.tcm.desktop.feature.requirement;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tach van ban trich xuat tu tai lieu thanh cac yeu cau de nguoi dung xem lai truoc khi luu.
 * Logic thuan (khong JavaFX) de unit test duoc.
 */
public final class RequirementSplitter {

    public static final int MAX_TITLE_LENGTH = 255;
    public static final int MAX_CODE_LENGTH = 30;

    /** Cach tach. */
    public enum Mode {
        WHOLE("Toan bo la 1 yeu cau"),
        PARAGRAPH("Moi doan (cach nhau dong trong) la 1 yeu cau"),
        HEADING("Tach theo dong bat dau bang ma yeu cau / so muc (REQ-01, FR1, 1., 2.3)...");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Mot yeu cau sau khi tach. code co the null (backend tu sinh). */
    public record Piece(String code, String title, String content) {
    }

    /**
     * Dong tieu de yeu cau: "REQ-01 ...", "FR1: ...", "UC_02 - ...", "1. ...", "2.3) ...".
     * Nhom code chi bat ma dang chu + so; so muc (1., 2.3)) khong dung lam ma.
     */
    private static final Pattern HEADING = Pattern.compile(
            "^\\s*(?:(?<code>[A-Za-z]{2,10}[-_]?\\d+(?:\\.\\d+)*)\\s*[:.)\\-\\u2013]?\\s+"
                    + "|\\d+(?:\\.\\d+)*[.)]\\s+)(?<title>\\S.*)$");
    private static final Pattern BLANK_LINES = Pattern.compile("\\n\\s*\\n");

    private RequirementSplitter() {
    }

    public static List<Piece> split(String text, Mode mode) {
        String normalized = text == null ? "" : text.replace("\r\n", "\n").replace('\r', '\n').strip();
        if (normalized.isEmpty()) {
            return List.of();
        }
        return switch (mode) {
            case WHOLE -> List.of(toPiece(normalized));
            case PARAGRAPH -> splitParagraphs(normalized);
            case HEADING -> splitHeadings(normalized);
        };
    }

    private static List<Piece> splitParagraphs(String text) {
        List<Piece> pieces = new ArrayList<>();
        for (String block : BLANK_LINES.split(text)) {
            if (!block.isBlank()) {
                pieces.add(toPiece(block.strip()));
            }
        }
        return pieces;
    }

    private static List<Piece> splitHeadings(String text) {
        List<String> blocks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : text.split("\n")) {
            if (HEADING.matcher(line).matches() && !current.toString().isBlank()) {
                blocks.add(current.toString());
                current.setLength(0);
            }
            current.append(line).append('\n');
        }
        if (!current.toString().isBlank()) {
            blocks.add(current.toString());
        }
        return blocks.stream().map(b -> toPiece(b.strip())).toList();
    }

    /** Dong dau = tieu de (bo ma neu co); noi dung = ca khoi de khong mat thong tin. */
    static Piece toPiece(String block) {
        String firstLine = block.lines().filter(l -> !l.isBlank()).findFirst().orElse("").strip();
        String code = null;
        String title = firstLine;
        Matcher m = HEADING.matcher(firstLine);
        if (m.matches()) {
            title = m.group("title").strip();
            String c = m.group("code");
            if (c != null && c.length() <= MAX_CODE_LENGTH) {
                code = c;
            }
        }
        return new Piece(code, truncate(title, MAX_TITLE_LENGTH), block);
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
