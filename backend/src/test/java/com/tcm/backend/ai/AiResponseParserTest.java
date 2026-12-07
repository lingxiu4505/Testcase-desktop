package com.tcm.backend.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.TestCaseType;
import com.tcm.common.enums.TestTechnique;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiResponseParserTest {

    private final AiResponseParser parser = new AiResponseParser(new ObjectMapper());

    @Test
    void parsesFencedJsonArrayIntoPendingDrafts() {
        String raw = """
                ```json
                [{"name":"Mat khau 7 ky tu","technique":"BOUNDARY_VALUE_ANALYSIS","type":"INVALID",
                  "steps":["Mo form","Nhap 7 ky tu"],"expectedResult":"Bao loi","priority":"HIGH"}]
                ```""";

        List<TestCaseDto> drafts = parser.parse(raw, 1L, "REQ-01");

        assertThat(drafts).hasSize(1);
        TestCaseDto tc = drafts.get(0);
        assertThat(tc.technique()).isEqualTo(TestTechnique.BOUNDARY_VALUE_ANALYSIS);
        assertThat(tc.type()).isEqualTo(TestCaseType.INVALID);
        assertThat(tc.reviewStatus()).isEqualTo(ReviewStatus.PENDING);
        assertThat(tc.steps()).isEqualTo("1. Mo form\n2. Nhap 7 ky tu");
    }

    @Test
    void rejectsNonJson() {
        assertThatThrownBy(() -> parser.parse("xin loi, toi khong the", 1L, "REQ-01"))
                .isInstanceOf(AiException.class);
    }
}
