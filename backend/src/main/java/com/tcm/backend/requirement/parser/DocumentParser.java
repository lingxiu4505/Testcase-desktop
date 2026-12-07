package com.tcm.backend.requirement.parser;

import com.tcm.common.enums.RequirementSource;

import java.io.IOException;
import java.io.InputStream;

/** Trich xuat van ban tu tai lieu yeu cau. Them dinh dang moi = them 1 @Component. */
public interface DocumentParser {

    boolean supports(String fileName);

    RequirementSource sourceType();

    String extractText(InputStream in) throws IOException;
}
