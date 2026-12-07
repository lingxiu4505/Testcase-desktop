package com.tcm.backend.testcase;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Bo dem ma Test Case cua 1 du an (V30). Chi tang, khong lui khi xoa Test Case. */
@Getter
@Setter
@Entity
@Table(name = "test_case_sequences")
public class TestCaseSequence {

    @Id
    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "next_value", nullable = false)
    private long nextValue;
}
