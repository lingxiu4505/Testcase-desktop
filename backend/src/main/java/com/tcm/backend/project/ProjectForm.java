package com.tcm.backend.project;

import com.tcm.common.dto.ProjectDto;
import com.tcm.common.enums.ProjectStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Body tao/sua du an co rang buoc @Valid. Cung cau truc JSON voi ProjectDto (common) - common
 * khong phu thuoc jakarta.validation nen rang buoc dat o backend.
 */
public record ProjectForm(
        @NotBlank(message = "Ma du an khong duoc de trong")
        @Size(max = 20, message = "Ma du an toi da 20 ky tu")
        @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "Ma du an chi gom chu, so, '-' hoac '_'")
        String code,

        @NotBlank(message = "Ten du an khong duoc de trong")
        @Size(max = 200, message = "Ten du an toi da 200 ky tu")
        String name,

        String description,
        ProjectStatus status,
        LocalDate startDate,
        LocalDate endDate
) {

    @AssertTrue(message = "Ngay ket thuc phai bang hoac sau ngay bat dau")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }

    public ProjectDto toDto() {
        return new ProjectDto(null, code.trim(), name.trim(), description, status, startDate, endDate);
    }
}
