package com.tcm.common.dto;

public record ModuleDto(Long id, Long projectId, Long parentId, String name, String description) {
}
