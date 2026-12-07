package com.tcm.backend.bug;

/**
 * Tu dong soan "cac buoc tai hien loi" tu Test Case bi Fail (SRS 3.7).
 * Ham thuan, khong phu thuoc JPA de de unit test.
 */
final class BugSteps {

    private BugSteps() {
    }

    /**
     * @param precondition   dieu kien tien quyet cua Test Case (co the null)
     * @param steps          cac buoc cua Test Case
     * @param testData       du lieu test (co the null)
     * @param expectedResult ket qua mong doi
     * @param actualResult   ket qua thuc te khi thuc thi (co the null)
     * @return van ban buoc tai hien; null neu Test Case khong co buoc nao
     */
    static String compose(String precondition, String steps, String testData,
                          String expectedResult, String actualResult) {
        if (isBlank(steps)) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        section(sb, "Dieu kien tien quyet", precondition);
        section(sb, "Cac buoc thuc hien", steps);
        section(sb, "Du lieu kiem thu", testData);
        section(sb, "Ket qua mong doi", expectedResult);
        section(sb, "Ket qua thuc te", actualResult);
        return sb.toString().stripTrailing();
    }

    private static void section(StringBuilder sb, String title, String value) {
        if (isBlank(value)) {
            return;
        }
        sb.append(title).append(":\n").append(value.strip()).append("\n\n");
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
