package org.ledanbio.shop.catalog.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SearchNormalizerTest {

    @Test
    void normalizesWhitespaceAndCaseUsingRootLocale() {
        assertEquals("laptop pro", SearchNormalizer.normalize("  LAPTOP   PRO  "));
    }

    @Test
    void escapesLikeWildcardsAndEscapeCharacter() {
        assertEquals("100\\%\\_\\\\", SearchNormalizer.escapeLike("100%_\\"));
    }

    @Test
    void nullAndBlankValuesBecomeEmpty() {
        assertEquals("", SearchNormalizer.normalize(null));
        assertEquals("", SearchNormalizer.normalize("   "));
    }
}
