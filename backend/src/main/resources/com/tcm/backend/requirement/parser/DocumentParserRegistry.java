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
            throw BusinessException.badRequest("UNSUPPORTED_FILE", "Thieu ten tep");
        }
        DocumentParser parser = parsers.stream()
                .filter(p -> p.supports(fileName))
                .findFirst()
                .orElseThrow(() -> BusinessException.badRequest("UNSUPPORTED_FILE",
                        "Chi ho tro .docx, .pdf, .txt"));
        return new ParsedDocument(fileName, parser.sourceType(), parser.extractText(in));
    }
}
