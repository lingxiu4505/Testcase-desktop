package com.tcm.desktop.feature.requirement;

import com.tcm.common.dto.ModuleDto;
import com.tcm.desktop.feature.requirement.ModuleLabels.Option;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ModuleLabelsTest {

    private final List<ModuleDto> modules = List.of(
            new ModuleDto(2L, 1L, 1L, "Dang nhap", null),
            new ModuleDto(1L, 1L, null, "Tai khoan", null),
            new ModuleDto(3L, 1L, null, "Bao cao", null));

    @Test
    void buildsParentPathsSortedByName() {
        Map<Long, String> labels = ModuleLabels.of(modules);

        assertEquals(List.of(3L, 1L, 2L), List.copyOf(labels.keySet()));
        assertEquals("Tai khoan / Dang nhap", labels.get(2L));
    }

    @Test
    void optionsStartWithNoneEntry() {
        List<Option> options = ModuleLabels.options(modules, "(Tat ca)");

        assertEquals(4, options.size());
        assertNull(options.get(0).id());
        assertEquals("(Tat ca)", options.get(0).toString());
        assertEquals(2L, ModuleLabels.find(options, 2L).id());
        assertNull(ModuleLabels.find(options, 99L).id());
    }

    @Test
    void survivesCyclicParents() {
        List<ModuleDto> cyclic = List.of(new ModuleDto(1L, 1L, 2L, "A", null), new ModuleDto(2L, 1L, 1L, "B", null));

        assertEquals("B / A", ModuleLabels.of(cyclic).get(1L));
    }
}
