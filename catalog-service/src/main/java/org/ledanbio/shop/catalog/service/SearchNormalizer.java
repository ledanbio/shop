package org.ledanbio.shop.catalog.service;

import java.util.Locale;
import java.util.regex.Pattern;

public final class SearchNormalizer {

    private static final Pattern MULTI_SPACE_PATTERN = Pattern.compile("\\s+");

    private SearchNormalizer() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim().toLowerCase(Locale.ROOT);
        return MULTI_SPACE_PATTERN.matcher(trimmed).replaceAll(" ");
    }

    public static String escapeLike(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}