package com.tcm.desktop.feature.testcase;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Muc chon trong ComboBox: gia tri (null = "Tat ca" / "Khong chon") + nhan hien thi. */
public record Choice<T>(T value, String label) {

    @Override
    public String toString() {
        return label;
    }

    /** Muc dau la (null, noneLabel), sau do la tung gia tri voi nhan tu labeler. */
    public static <T> List<Choice<T>> list(String noneLabel, Collection<T> values, Function<T, String> labeler) {
        List<Choice<T>> choices = new ArrayList<>();
        if (noneLabel != null) {
            choices.add(new Choice<>(null, noneLabel));
        }
        values.forEach(v -> choices.add(new Choice<>(v, labeler.apply(v))));
        return choices;
    }

    /** Tim muc co gia tri value; khong thay thi tra ve muc dau (hoac null neu danh sach rong). */
    public static <T> Choice<T> find(List<Choice<T>> choices, T value) {
        return choices.stream().filter(c -> Objects.equals(c.value(), value)).findFirst()
                .orElse(choices.isEmpty() ? null : choices.get(0));
    }
}
