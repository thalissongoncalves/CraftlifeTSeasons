package com.craftlife.tseasons.season;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public enum Season {

    VERAO("Verao"),
    PRIMAVERA("Primavera"),
    OUTONO("Outono"),
    INVERNO("Inverno");

    private static final Map<String, Season> ALIASES = Map.ofEntries(
            Map.entry("verao", VERAO),
            Map.entry("summer", VERAO),
            Map.entry("primavera", PRIMAVERA),
            Map.entry("spring", PRIMAVERA),
            Map.entry("outono", OUTONO),
            Map.entry("autumn", OUTONO),
            Map.entry("fall", OUTONO),
            Map.entry("inverno", INVERNO),
            Map.entry("winter", INVERNO)
    );

    private final String displayName;

    Season(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static Optional<Season> fromString(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String normalized = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(ALIASES.get(normalized));
    }
}
