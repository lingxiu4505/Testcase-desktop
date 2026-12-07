package com.tcm.desktop.feature.project;

import com.tcm.common.dto.ModuleDto;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModuleTreeTest {

    private static ModuleDto m(long id, Long parentId, String name) {
        return new ModuleDto(id, 1L, parentId, name, null);
    }

    private final List<ModuleDto> modules = List.of(
            m(1, null, "Tai khoan"),
            m(2, 1L, "Dang nhap"),
            m(3, 1L, "Dang ky"),
            m(4, 2L, "Quen mat khau"),
            m(5, null, "Gio hang"),
            m(6, 99L, "Mo coi"));   // cha khong ton tai -> thanh module goc

    @Test
    void dungCay_sapXepTheoTen() {
        ModuleTree tree = new ModuleTree(modules);
        assertEquals(List.of("Gio hang", "Mo coi", "Tai khoan"), tree.roots().stream().map(ModuleDto::name).toList());
        assertEquals(List.of("Dang ky", "Dang nhap"), tree.children(1L).stream().map(ModuleDto::name).toList());
        assertEquals(List.of(), tree.children(5L));
    }

    @Test
    void conChau_dungDeChongVongLap() {
        ModuleTree tree = new ModuleTree(modules);
        assertEquals(Set.of(1L, 2L, 3L, 4L), tree.selfAndDescendants(1L));
        assertEquals(Set.of(4L), tree.selfAndDescendants(4L));
    }

    @Test
    void flatten_thutuDuyetVaThutLe() {
        List<String> labels = new ModuleTree(modules).flatten().stream().map(ModuleTree.Entry::label).toList();
        assertEquals(List.of("Gio hang", "Mo coi", "Tai khoan", "    Dang ky", "    Dang nhap", "        Quen mat khau"),
                labels);
    }
}
