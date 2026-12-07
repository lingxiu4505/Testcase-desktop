package com.tcm.desktop.feature.project;

import com.tcm.common.dto.ModuleDto;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Dung cay module tu danh sach phang (parentId). Khong phu thuoc JavaFX -> unit test duoc. */
public final class ModuleTree {

    private final Map<Long, List<ModuleDto>> childrenByParent = new LinkedHashMap<>();
    private final List<ModuleDto> roots = new ArrayList<>();

    public ModuleTree(List<ModuleDto> modules) {
        Set<Long> ids = new HashSet<>();
        modules.forEach(m -> ids.add(m.id()));
        List<ModuleDto> sorted = new ArrayList<>(modules);
        sorted.sort(Comparator.comparing(ModuleDto::name, String.CASE_INSENSITIVE_ORDER));
        for (ModuleDto m : sorted) {
            // cha khong nam trong danh sach -> coi nhu module goc de khong bi mat
            if (m.parentId() == null || !ids.contains(m.parentId())) {
                roots.add(m);
            } else {
                childrenByParent.computeIfAbsent(m.parentId(), k -> new ArrayList<>()).add(m);
            }
        }
    }

    public List<ModuleDto> roots() {
        return roots;
    }

    public List<ModuleDto> children(Long parentId) {
        return childrenByParent.getOrDefault(parentId, List.of());
    }

    /** id cua module va toan bo con chau - khong duoc chon lam module cha khi sua (tranh vong lap). */
    public Set<Long> selfAndDescendants(Long moduleId) {
        Set<Long> result = new HashSet<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(moduleId);
        while (!queue.isEmpty()) {
            Long id = queue.poll();
            if (result.add(id)) {
                children(id).forEach(c -> queue.add(c.id()));
            }
        }
        return result;
    }

    /** Danh sach theo thu tu duyet cay kem do sau (de hien thi "  > Con" trong ComboBox). */
    public List<Entry> flatten() {
        List<Entry> out = new ArrayList<>();
        roots.forEach(r -> walk(r, 0, out));
        return out;
    }

    private void walk(ModuleDto m, int depth, List<Entry> out) {
        out.add(new Entry(m, depth));
        children(m.id()).forEach(c -> walk(c, depth + 1, out));
    }

    public record Entry(ModuleDto module, int depth) {
        public String label() {
            return "    ".repeat(depth) + module.name();
        }
    }
}
