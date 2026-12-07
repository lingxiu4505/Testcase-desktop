package com.tcm.desktop.feature.requirement;

import com.tcm.desktop.feature.requirement.RequirementSplitter.Mode;
import com.tcm.desktop.feature.requirement.RequirementSplitter.Piece;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequirementSplitterTest {

    private static final String SRS = """
            Tai lieu yeu cau he thong ban hang

            REQ-01: Dang nhap
            Nguoi dung nhap ten dang nhap va mat khau.
            Mat khau tu 8 den 20 ky tu.
            REQ-02 Dang xuat
            Nguoi dung bam Dang xuat.
            """;

    @Test
    void wholeTextBecomesOneRequirementTitledByFirstLine() {
        List<Piece> pieces = RequirementSplitter.split(SRS, Mode.WHOLE);

        assertEquals(1, pieces.size());
        assertEquals("Tai lieu yeu cau he thong ban hang", pieces.get(0).title());
        assertEquals(SRS.strip(), pieces.get(0).content());
        assertNull(pieces.get(0).code());
    }

    @Test
    void splitsByHeadingAndExtractsCode() {
        List<Piece> pieces = RequirementSplitter.split(SRS, Mode.HEADING);

        assertEquals(3, pieces.size());
        assertEquals("Tai lieu yeu cau he thong ban hang", pieces.get(0).title());
        assertEquals(new Piece("REQ-01", "Dang nhap",
                "REQ-01: Dang nhap\nNguoi dung nhap ten dang nhap va mat khau.\nMat khau tu 8 den 20 ky tu."),
                pieces.get(1));
        assertEquals("REQ-02", pieces.get(2).code());
        assertEquals("Dang xuat", pieces.get(2).title());
    }

    @Test
    void numberedHeadingsSplitButAreNotUsedAsCode() {
        String text = "1. Dang nhap\nchi tiet 1\n2.3) Tim kiem\nchi tiet 2";

        List<Piece> pieces = RequirementSplitter.split(text, Mode.HEADING);

        assertEquals(2, pieces.size());
        assertNull(pieces.get(0).code());
        assertEquals("Dang nhap", pieces.get(0).title());
        assertEquals("Tim kiem", pieces.get(1).title());
        assertTrue(pieces.get(1).content().contains("chi tiet 2"));
    }

    @Test
    void splitsByBlankLinesAndNormalizesWindowsNewlines() {
        String text = "FR1 Them san pham\r\nchi tiet\r\n\r\n  \r\nFR2 Xoa san pham\r\n";

        List<Piece> pieces = RequirementSplitter.split(text, Mode.PARAGRAPH);

        assertEquals(2, pieces.size());
        assertEquals("FR1", pieces.get(0).code());
        assertEquals("FR1 Them san pham\nchi tiet", pieces.get(0).content());
        assertEquals("Xoa san pham", pieces.get(1).title());
    }

    @Test
    void ordinaryLinesAreNotTreatedAsHeadings() {
        String text = "Mat khau 8-20 ky tu\n20 ky tu la toi da\nHe thong khoa sau 5 lan";

        assertEquals(1, RequirementSplitter.split(text, Mode.HEADING).size());
    }

    @Test
    void longTitleIsTruncated() {
        String text = "x".repeat(400);

        Piece piece = RequirementSplitter.split(text, Mode.WHOLE).get(0);

        assertEquals(RequirementSplitter.MAX_TITLE_LENGTH, piece.title().length());
        assertTrue(piece.title().endsWith("..."));
        assertEquals(text, piece.content());
    }

    @Test
    void blankTextGivesNoRequirement() {
        assertTrue(RequirementSplitter.split("  \n ", Mode.HEADING).isEmpty());
        assertTrue(RequirementSplitter.split(null, Mode.WHOLE).isEmpty());
    }
}
