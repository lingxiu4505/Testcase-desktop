package com.tcm.backend.requirement.parser;

import com.tcm.backend.shared.BusinessException;
import com.tcm.common.enums.RequirementSource;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Dung file mau nho trong src/test/resources/requirement. */
class DocumentParserRegistryTest {

    private final DocumentParserRegistry registry =
            new DocumentParserRegistry(List.of(new DocxParser(), new PdfParser(), new TxtParser()));

    @Test
    void extractsTextFromDocx() throws IOException {
        ParsedDocument doc = parseSample("sample.docx");

        assertThat(doc.source()).isEqualTo(RequirementSource.WORD);
        assertThat(doc.fileName()).isEqualTo("sample.docx");
        assertThat(doc.text()).contains("REQ-01 Dang nhap").contains("ten dang nhap va mat khau");
    }

    @Test
    void extractsTextFromPdf() throws IOException {
        ParsedDocument doc = parseSample("sample.pdf");

        assertThat(doc.source()).isEqualTo(RequirementSource.PDF);
        assertThat(doc.text()).contains("REQ-02 Dang xuat").contains("Dang xuat de thoat");
    }

    @Test
    void txtIsReadAsUtf8WithoutBomAndWithUnixNewlines() throws IOException {
        ParsedDocument doc = parseSample("sample.txt");

        assertThat(doc.source()).isEqualTo(RequirementSource.TXT);
        assertThat(doc.text()).isEqualTo("REQ-03 Tìm kiếm\nNgười dùng tìm sản phẩm theo tên.");
    }

    @Test
    void fileNameMatchingIsCaseInsensitive() throws IOException {
        try (InputStream in = sample("sample.docx")) {
            assertThat(registry.parse("YEU-CAU.DOCX", in).source()).isEqualTo(RequirementSource.WORD);
        }
    }

    @Test
    void brokenFileGivesFriendlyError() {
        assertThatThrownBy(() -> parseSample("broken.docx"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("bi hong")
                .extracting("code").isEqualTo("IMPORT_FAILED");
    }

    @Test
    void legacyDocExplainsHowToConvert() {
        assertThatThrownBy(() -> registry.parse("cu.doc", stream("x")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining(".docx")
                .extracting("code").isEqualTo("UNSUPPORTED_FILE");
    }

    @Test
    void unknownExtensionIsRejected() {
        assertThatThrownBy(() -> registry.parse("anh.png", stream("x")))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("UNSUPPORTED_FILE");
    }

    @Test
    void missingFileNameIsRejected() {
        assertThatThrownBy(() -> registry.parse(null, stream("x")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void blankDocumentIsRejected() {
        assertThatThrownBy(() -> registry.parse("rong.txt", stream("  \r\n  ")))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("IMPORT_EMPTY");
    }

    private ParsedDocument parseSample(String name) throws IOException {
        try (InputStream in = sample(name)) {
            return registry.parse(name, in);
        }
    }

    private static InputStream sample(String name) {
        InputStream in = DocumentParserRegistryTest.class.getResourceAsStream("/requirement/" + name);
        assertThat(in).as("thieu file mau " + name).isNotNull();
        return in;
    }

    private static InputStream stream(String s) {
        return new ByteArrayInputStream(s.getBytes());
    }
}
