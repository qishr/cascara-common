package io.github.qishr.cascara.common.color;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class Ansi256Tests {
    @Test
    void test_lookupByName() {
        assertEquals(Ansi256Color.HONEYDEW_2, Ansi256Color.fromString("Honeydew 2"));
        assertEquals(Ansi256Color.PLUM_3, Ansi256Color.fromString("Plum 3"));
    }
}
