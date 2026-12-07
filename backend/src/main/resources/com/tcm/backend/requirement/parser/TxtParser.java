package com.tcm.backend.requirement.parser;

import com.tcm.common.enums.RequirementSource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Component
public class TxtParser implements DocumentParser {

    @Override
    public boolean supports(String fileName) {
        String f = fileName.toLowerCase();
        return f.endsWith(".txt") || f.endsWith(".md");
    }

    @Override
    public RequirementSource sourceType() {
        return RequirementSource.TXT;
    }

    @Override
    public String extractText(InputStream in) throws IOException {
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
}
