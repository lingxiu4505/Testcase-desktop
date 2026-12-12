package com.tcm.backend.requirement.parser;

import com.tcm.backend.shared.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DocumentParserRegistry {

    private final List<DocumentParser> parsers;

    public ParsedDocument parse(String fileName, InputStream in) throws IOException {
        if (fileName == null) {
            throw BusinessException.badRequest("UNSUPPORTED_FILE", "Thiếu tên tệp");
        }
        DocumentParser parser = parsers.stream()
                .filter(p -> p.supports(fileName))
                .findFirst()
                .orElseThrow(() -> unsupported(fileName));
        String text;
        try {
            text = parser.extractText(in);
        } catch (IOException | RuntimeException e) {
            // POI/PDFBox nem RuntimeException (vd. NotOfficeXmlFileException) khi tep hong/sai dinh dang
            throw BusinessException.badRequest("IMPORT_FAILED",
                    "Tệp '" + fileName + "' bị hỏng hoặc không đúng định dạng");
        }
        String normalized = normalize(text);
        if (normalized.isEmpty()) {
            throw BusinessException.badRequest("IMPORT_EMPTY",
                    "Không trích xuất được văn bản từ '" + fileName + "' (tệp rỗng hoặc PDF dạng ảnh scan)");
        }
        return new ParsedDocument(fileName, parser.sourceType(), normalized);
    }

    /** Dong nhat xuong dong (\r\n -> \n), bo BOM va khoang trang thua o dau/cuoi. */
    static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String s = text.replace("\r\n", "\n").replace('\r', '\n');
        if (!s.isEmpty() && s.charAt(0) == '﻿') {
            s = s.substring(1);
        }
        return s.strip();
    }

    private static BusinessException unsupported(String fileName) {
        if (fileName.toLowerCase().endsWith(".doc")) {
            // .doc (Word 97-2003) can poi-scratchpad (HWPFDocument) - chua co trong dependency
            return BusinessException.badRequest("UNSUPPORTED_FILE",
                    "Chưa hỗ trợ Word 97-2003 (.doc). Hãy mở tệp bằng Word và lưu lại dạng .docx");
        }
        return BusinessException.badRequest("UNSUPPORTED_FILE", "Chỉ hỗ trợ .docx, .pdf, .txt");
    }
}
