package com.mickdev.magicalchalk.chalk;

import java.util.List;
import java.util.function.Consumer;

/** Client binds the import GUI opener; common code invokes it from network payloads. */
public final class ChalkImportUiBridge {

    private static Consumer<List<ImportStructureEntry>> opener = entries -> {};

    private ChalkImportUiBridge() {
    }

    public static void bind(Consumer<List<ImportStructureEntry>> clientOpener) {
        opener = clientOpener == null ? entries -> {} : clientOpener;
    }

    public static void open(List<ImportStructureEntry> entries) {
        opener.accept(entries == null ? List.of() : entries);
    }
}
