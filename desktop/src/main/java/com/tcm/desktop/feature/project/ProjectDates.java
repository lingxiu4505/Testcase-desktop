package com.tcm.desktop.feature.project;

import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Ngay tren man hinh Du an: dd/MM/yyyy (vd. 19/12/2026), giong man Test Run / Bug. */
public final class ProjectDates {

    static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private ProjectDates() {
    }

    public static String format(LocalDate d) {
        return d == null ? "" : FORMAT.format(d);
    }

    /** Nhap tay trong o chon ngay; rong hoac sai dinh dang -> null (giu trong). */
    public static LocalDate parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.strip(), FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Converter cho DatePicker de o nhap hien dd/MM/yyyy bat ke ngon ngu cua Windows. */
    public static StringConverter<LocalDate> converter() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate d) {
                return format(d);
            }

            @Override
            public LocalDate fromString(String s) {
                return parse(s);
            }
        };
    }
}
