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
        @NotBlank(message = "Mã dự án không được để trống")
        @Size(max = 20, message = "Mã dự án tối đa 20 ký tự")
        @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "Mã dự án chỉ gồm chữ, số, '-' hoặc '_'")
        String code,

        @NotBlank(message = "Tên dự án không được để trống")
        @Size(max = 200, message = "Tên dự án tối đa 200 ký tự")
        String name,

        String description,
        ProjectStatus status,
        LocalDate startDate,
        LocalDate endDate
) {

    @AssertTrue(message = "Ngày kết thúc phải bằng hoặc sau ngày bắt đầu")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }

    public ProjectDto toDto() {
        return new ProjectDto(null, code.trim(), name.trim(), description, status, startDate, endDate);
    }
}
