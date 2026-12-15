package com.errorbook;

import com.errorbook.repository.ErrorSpecifications;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UnitTests {

    @Test
    void likeWildcardsAreEscaped() {
        assertEquals("100\\%", ErrorSpecifications.escapeLike("100%"));
        assertEquals("a\\_b", ErrorSpecifications.escapeLike("a_b"));
        assertEquals("a\\\\b", ErrorSpecifications.escapeLike("a\\b"));
    }
}
