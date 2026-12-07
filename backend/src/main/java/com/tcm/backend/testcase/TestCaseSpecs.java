package com.tcm.backend.testcase;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Dung Specification cho tim kiem/loc Test Case (JpaSpecificationExecutor). */
final class TestCaseSpecs {

    private TestCaseSpecs() {
    }

    /**
     * @param moduleIds module can loc (da gom module con); null = khong loc theo module
     */
    static Specification<TestCase> of(Long projectId, TestCaseFilter f, Collection<Long> moduleIds) {
        return (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            where.add(cb.equal(root.get("project").get("id"), projectId));
            String keyword = f.keyword() == null ? "" : f.keyword().strip().toLowerCase(Locale.ROOT);
            if (!keyword.isEmpty()) {
                String like = "%" + escape(keyword) + "%";
                where.add(cb.or(
                        cb.like(cb.lower(root.get("code")), like, '\\'),
                        cb.like(cb.lower(root.get("name")), like, '\\')));
            }
            if (moduleIds != null) {
                where.add(root.get("module").get("id").in(moduleIds));
            }
            if (f.requirementId() != null) {
                where.add(cb.equal(root.get("requirement").get("id"), f.requirementId()));
            }
            if (f.priority() != null) {
                where.add(cb.equal(root.get("priority"), f.priority()));
            }
            if (f.status() != null) {
                where.add(cb.equal(root.get("status"), f.status()));
            }
            if (Boolean.TRUE.equals(f.unassigned())) {
                where.add(cb.isNull(root.get("assignee")));
            } else if (f.assigneeId() != null) {
                where.add(cb.equal(root.get("assignee").get("id"), f.assigneeId()));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }

    /** Escape ky tu dac biet cua LIKE de tim dung chuoi nguoi dung nhap (vd. "50%", "TC_01"). */
    static String escape(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
