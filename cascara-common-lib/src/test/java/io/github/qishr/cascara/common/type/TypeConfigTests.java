package io.github.qishr.cascara.common.type;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

public class TypeConfigTests {
    @Test
    void test_resolveJreClass() {
        TypeConfig config = TypeConfig.get();

        assertEquals("java.util.ArrayList", config.getMapping("java.util.List"));
    }

    @Test
    void test_immutable() {
        TypeConfig config = TypeConfig.get();
        assertThrows(UnsupportedOperationException.class, () -> config.getMappings().put("interface", "class"));
    }

    @Test
    void test_mutable() {
        TypeConfig config = TypeConfig.get().mutableCopy();
        assertDoesNotThrow(() -> config.getMappings().put("interface", "class"));
    }
}
