package com.tcm.desktop.feature.requirement;

import com.tcm.common.dto.ModuleDto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Ten hien thi cua module dang duong dan "Cha / Con" (module co the long nhau). */
public final class ModuleLabels {

    /** Lua chon trong ComboBox; id == null la muc "Tat ca" / "Khong gan module". */
    public record Option(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private ModuleLabels() {
    }

    /** Danh sach lua chon: muc dau (id null) + tung module theo duong dan. */
    public static List<Option> options(List<ModuleDto> modules, String noneLabel) {
        List<Option> options = new ArrayList<>();
        options.add(new Option(null, noneLabel));
        of(modules).forEach((id, label) -> options.add(new Option(id, label)));
        return options;
    }

    /** Tim lua chon theo id (null -> muc dau). */
    public static Option find(List<Option> options, Long id) {
        return options.stream().filter(o -> Objects.equals(o.id(), id)).findFirst()
                .orElse(options.get(0));
    }

    /** id -> "Cha / Con", giu thu tu sap xep theo ten duong dan. */
    public static Map<Long, String> of(List<ModuleDto> modules) {
        Map<Long, ModuleDto> byId = new HashMap<>();
        modules.forEach(m -> byId.put(m.id(), m));
        Map<Long, String> labels = new LinkedHashMap<>();
        modules.stream()
                .map(m -> Map.entry(m.id(), path(m, byId)))
                .sorted(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER))
                .forEach(e -> labels.put(e.getKey(), e.getValue()));
        return labels;
    }

    private static String path(ModuleDto m, Map<Long, ModuleDto> byId) {
        StringBuilder sb = new StringBuilder(m.name());
        Set<Long> seen = new HashSet<>();
        seen.add(m.id());
        ModuleDto parent = m.parentId() == null ? null : byId.get(m.parentId());
        // seen: chong vong lap neu du lieu cha-con bi loi
        while (parent != null && seen.add(parent.id())) {
            sb.insert(0, parent.name() + " / ");
            parent = parent.parentId() == null ? null : byId.get(parent.parentId());
        }
        return sb.toString();
    }
}
